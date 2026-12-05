package com.alnoor.bookapp.data

import android.util.LruCache
import com.alnoor.bookapp.BuildConfig
import com.alnoor.bookapp.domain.model.AudiobookPlaylist
import com.alnoor.bookapp.domain.model.BookAudioLink
import com.alnoor.bookapp.domain.model.CloudCatalogPage
import com.alnoor.bookapp.domain.model.CloudEditionAudioBundle
import com.alnoor.bookapp.domain.model.CloudEditionSectionsBundle
import com.alnoor.bookapp.domain.model.CloudSearchHit
import com.alnoor.bookapp.domain.model.CloudSectionTextsBundle
import com.alnoor.bookapp.domain.model.SignedAudioGrant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class CloudApiException(val statusCode: Int, message: String) : IOException(message)

/**
 * Passwordless, cache-first repository for the Supabase `library-api` Edge Function.
 *
 * - Zero user authentication required: uses ONLY the public project URL and publishable key.
 * - Keeps `gulen_library_03773673c659` private/unexposed and `gulen-audio-03773673c659` strictly private
 *   with short-lived signed URLs minted server-side by `recordingId`.
 * - Persists every fetched catalog page, table of contents, chapter text, audio link bundle, and
 *   playlist to [CloudDiskCache] on-device SQLite so repeat loads are instant and offline reading works
 *   transparently.
 */
class CloudLibraryRepository(
    private val httpClient: OkHttpClient,
    private val diskCache: CloudDiskCache,
    private val supabaseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/'),
    private val publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
) {
    private val apiBase = "$supabaseUrl/functions/v1/library-api"

    private val sectionsCache = object : LruCache<Long, CloudEditionSectionsBundle>(32) {}
    private val sectionTextsCache = object : LruCache<Long, CloudSectionTextsBundle>(64) {}
    private val editionAudioCache = object : LruCache<Long, CloudEditionAudioBundle>(32) {}
    private val signedUrlCache = object : LruCache<String, SignedAudioGrant>(32) {}

    @Volatile
    private var cachedPlaylists: List<AudiobookPlaylist>? = null

    fun peekCachedCatalog(
        page: Int = 1,
        pageSize: Int = 24,
        language: String = "",
        hasAudio: Boolean = false,
        query: String = "",
    ): CloudCatalogPage? {
        val key = catalogCacheKey(page, pageSize, language, hasAudio, query)
        val raw = diskCache.get(key)?.payload ?: return null
        return runCatching { CloudLibraryJsonParser.parseCatalogPage(raw) }.getOrNull()
    }

    fun getLastReadSectionId(editionId: Long): Long? =
        diskCache.get("last_read_section:$editionId")?.payload?.toLongOrNull()

    fun saveLastReadSectionId(editionId: Long, sectionId: Long) {
        diskCache.put("last_read_section:$editionId", sectionId.toString())
    }

    fun getOfflineDownloadedEditionIds(): Set<Long> =
        diskCache.getOfflineDownloadedEditionIds()

    fun isSectionCached(sectionId: Long): Boolean =
        diskCache.hasKey("section_texts_v2:$sectionId") || diskCache.hasKey("section_texts:$sectionId")

    /**
     * Intentionally downloads and persists every chapter (plus table of contents & audio metadata)
     * of [editionId] into on-device SQLite cache so the entire book works seamlessly offline.
     */
    suspend fun downloadEditionOffline(
        editionId: Long,
        onProgress: (downloaded: Int, total: Int) -> Unit,
    ): Int = withContext(Dispatchers.IO) {
        val sectionsBundle = getEditionSections(editionId, forceRefresh = false)
        runCatching { getEditionAudio(editionId, forceRefresh = false) }
        val sections = sectionsBundle.sections
        val total = sections.size
        if (total == 0) {
            diskCache.markEditionOfflineDownloaded(editionId)
            onProgress(0, 0)
            return@withContext 0
        }

        val doneCounter = AtomicInteger(0)
        onProgress(0, total)
        val semaphore = Semaphore(4)
        coroutineScope {
            sections.map { section ->
                async {
                    semaphore.withPermit {
                        getSectionTexts(section.id, forceRefresh = false)
                        val done = doneCounter.incrementAndGet()
                        onProgress(done, total)
                    }
                }
            }.awaitAll()
        }
        diskCache.markEditionOfflineDownloaded(editionId)
        total
    }

    suspend fun getCatalog(
        page: Int = 1,
        pageSize: Int = 24,
        language: String = "",
        hasAudio: Boolean = false,
        query: String = "",
        preferCache: Boolean = false,
    ): CloudCatalogPage = withContext(Dispatchers.IO) {
        val key = catalogCacheKey(page, pageSize, language, hasAudio, query)
        val cached = diskCache.get(key)
        if (preferCache && cached != null && !isStale(cached.updatedAtMs, CATALOG_TTL_MS)) {
            runCatching { CloudLibraryJsonParser.parseCatalogPage(cached.payload) }.getOrNull()?.let {
                return@withContext it
            }
        }

        val url = "$apiBase/catalog".toHttpUrl().newBuilder()
            .addQueryParameter("page", page.coerceAtLeast(1).toString())
            .addQueryParameter("pageSize", pageSize.coerceIn(1, 100).toString())
            .apply {
                if (language.isNotBlank()) addQueryParameter("language", language)
                if (hasAudio) addQueryParameter("hasAudio", "true")
                if (query.isNotBlank()) addQueryParameter("q", query.trim())
            }
            .build()

        runCatching {
            val raw = executeGet(url.toString())
            val parsed = CloudLibraryJsonParser.parseCatalogPage(raw)
            diskCache.put(key, raw)
            parsed
        }.getOrElse { netErr ->
            if (cached != null) {
                CloudLibraryJsonParser.parseCatalogPage(cached.payload)
            } else {
                throw netErr
            }
        }
    }

    suspend fun getEditionSections(
        editionId: Long,
        forceRefresh: Boolean = false,
    ): CloudEditionSectionsBundle = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            synchronized(sectionsCache) { sectionsCache.get(editionId) }?.let { return@withContext it }
        }
        val key = "edition_sections:$editionId"
        val cached = diskCache.get(key)
        if (!forceRefresh && cached != null && !isStale(cached.updatedAtMs, CONTENT_TTL_MS)) {
            runCatching { CloudLibraryJsonParser.parseEditionSections(cached.payload) }.getOrNull()?.let {
                synchronized(sectionsCache) { sectionsCache.put(editionId, it) }
                return@withContext it
            }
        }

        runCatching {
            val raw = executeGet("$apiBase/editions/$editionId/sections")
            val bundle = CloudLibraryJsonParser.parseEditionSections(raw)
            diskCache.put(key, raw)
            synchronized(sectionsCache) { sectionsCache.put(editionId, bundle) }
            bundle
        }.getOrElse { netErr ->
            if (cached != null) {
                val bundle = CloudLibraryJsonParser.parseEditionSections(cached.payload)
                synchronized(sectionsCache) { sectionsCache.put(editionId, bundle) }
                bundle
            } else {
                throw netErr
            }
        }
    }

    suspend fun getSectionTexts(
        sectionId: Long,
        forceRefresh: Boolean = false,
    ): CloudSectionTextsBundle = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            synchronized(sectionTextsCache) { sectionTextsCache.get(sectionId) }?.let { return@withContext it }
        }
        val key = "section_texts_v2:$sectionId"
        val legacyKey = "section_texts:$sectionId"
        val cached = diskCache.get(key)
        if (!forceRefresh && cached != null && !isStale(cached.updatedAtMs, CONTENT_TTL_MS)) {
            runCatching { CloudLibraryJsonParser.parseSectionTexts(cached.payload) }.getOrNull()?.let {
                synchronized(sectionTextsCache) { sectionTextsCache.put(sectionId, it) }
                return@withContext it
            }
        }

        runCatching {
            val raw = executeGet("$apiBase/sections/$sectionId/texts")
            val bundle = CloudLibraryJsonParser.parseSectionTexts(raw)
            diskCache.put(key, raw)
            synchronized(sectionTextsCache) { sectionTextsCache.put(sectionId, bundle) }
            bundle
        }.getOrElse { netErr ->
            val fallback = cached ?: diskCache.get(legacyKey)
            if (fallback != null) {
                val bundle = CloudLibraryJsonParser.parseSectionTexts(fallback.payload)
                synchronized(sectionTextsCache) { sectionTextsCache.put(sectionId, bundle) }
                bundle
            } else {
                throw netErr
            }
        }
    }

    suspend fun getEditionAudio(
        editionId: Long,
        chapterId: Long? = null,
        forceRefresh: Boolean = false,
    ): CloudEditionAudioBundle = withContext(Dispatchers.IO) {
        if (chapterId == null && !forceRefresh) {
            synchronized(editionAudioCache) { editionAudioCache.get(editionId) }?.let { return@withContext it }
        }
        val key = if (chapterId == null) "edition_audio_v2:$editionId" else "edition_audio_v2:$editionId:$chapterId"
        val legacyKey = if (chapterId == null) "edition_audio:$editionId" else "edition_audio:$editionId:$chapterId"
        val cached = diskCache.get(key)
        if (!forceRefresh && cached != null && !isStale(cached.updatedAtMs, CONTENT_TTL_MS)) {
            runCatching { CloudLibraryJsonParser.parseEditionAudio(cached.payload) }.getOrNull()?.let {
                if (chapterId == null) synchronized(editionAudioCache) { editionAudioCache.put(editionId, it) }
                return@withContext it
            }
        }

        val url = "$apiBase/editions/$editionId/audio".toHttpUrl().newBuilder()
            .apply {
                if (chapterId != null) addQueryParameter("chapterId", chapterId.toString())
            }
            .build()

        runCatching {
            val raw = executeGet(url.toString())
            val bundle = CloudLibraryJsonParser.parseEditionAudio(raw)
            diskCache.put(key, raw)
            if (chapterId == null) synchronized(editionAudioCache) { editionAudioCache.put(editionId, bundle) }
            bundle
        }.getOrElse { netErr ->
            val fallback = cached ?: diskCache.get(legacyKey)
            if (fallback != null) {
                CloudLibraryJsonParser.parseEditionAudio(fallback.payload)
            } else {
                throw netErr
            }
        }
    }

    suspend fun getPlaylists(forceRefresh: Boolean = false): List<AudiobookPlaylist> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            cachedPlaylists?.let { return@withContext it }
        }
        val key = "playlists:all"
        val cached = diskCache.get(key)
        if (!forceRefresh && cached != null && !isStale(cached.updatedAtMs, CATALOG_TTL_MS)) {
            runCatching { CloudLibraryJsonParser.parsePlaylists(cached.payload) }.getOrNull()?.let {
                cachedPlaylists = it
                return@withContext it
            }
        }

        runCatching {
            val raw = executeGet("$apiBase/playlists")
            val parsed = CloudLibraryJsonParser.parsePlaylists(raw)
            diskCache.put(key, raw)
            cachedPlaylists = parsed
            parsed
        }.getOrElse { netErr ->
            if (cached != null) {
                val parsed = CloudLibraryJsonParser.parsePlaylists(cached.payload)
                cachedPlaylists = parsed
                parsed
            } else {
                throw netErr
            }
        }
    }

    suspend fun getAudioLinksIndex(
        timedOnly: Boolean = false,
        limit: Int = 150,
        forceRefresh: Boolean = false,
    ): List<BookAudioLink> = withContext(Dispatchers.IO) {
        val key = "audio_links:timed=$timedOnly:limit=$limit"
        val cached = diskCache.get(key)
        if (!forceRefresh && cached != null && !isStale(cached.updatedAtMs, CATALOG_TTL_MS)) {
            runCatching { CloudLibraryJsonParser.parseAudioLinksIndex(cached.payload) }.getOrNull()?.let {
                return@withContext it
            }
        }

        val url = "$apiBase/audio-links".toHttpUrl().newBuilder()
            .addQueryParameter("timedOnly", timedOnly.toString())
            .addQueryParameter("limit", limit.coerceIn(1, 200).toString())
            .build()

        runCatching {
            val raw = executeGet(url.toString())
            val parsed = CloudLibraryJsonParser.parseAudioLinksIndex(raw)
            diskCache.put(key, raw)
            parsed
        }.getOrElse { netErr ->
            if (cached != null) CloudLibraryJsonParser.parseAudioLinksIndex(cached.payload) else throw netErr
        }
    }

    suspend fun searchCloud(
        query: String,
        editionId: Long? = null,
        limit: Int = 40,
    ): List<CloudSearchHit> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val url = "$apiBase/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", clean)
            .addQueryParameter("limit", limit.coerceIn(1, 80).toString())
            .apply {
                if (editionId != null) addQueryParameter("editionId", editionId.toString())
            }
            .build()
        val raw = executeGet(url.toString())
        CloudLibraryJsonParser.parseSearchResults(raw)
    }

    /**
     * Requests a short-lived signed HTTPS playback URL for [recordingId] from the private audio bucket.
     * Reuses a cached grant only while >60s remain unless [forceRefresh] is true.
     */
    suspend fun signAudio(
        recordingId: String,
        forceRefresh: Boolean = false,
    ): SignedAudioGrant = withContext(Dispatchers.IO) {
        val cleanId = recordingId.trim()
        if (!forceRefresh) {
            val cached = synchronized(signedUrlCache) { signedUrlCache.get(cleanId) }
            if (cached != null && !cached.needsRefresh()) {
                return@withContext cached
            }
        }
        val payload = JSONObject().put("recordingId", cleanId).toString()
        val raw = executePost("$apiBase/audio/sign", payload)
        val grant = CloudLibraryJsonParser.parseSignedAudioGrant(raw)
        synchronized(signedUrlCache) { signedUrlCache.put(cleanId, grant) }
        grant
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("apikey", publishableKey)
            .get()
            .build()
        httpClient.newCall(request).execute().use { resp ->
            return unwrapBody(resp.code, resp.body?.string().orEmpty())
        }
    }

    private fun executePost(url: String, jsonBody: String): String {
        val request = Request.Builder()
            .url(url)
            .header("apikey", publishableKey)
            .header("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        httpClient.newCall(request).execute().use { resp ->
            return unwrapBody(resp.code, resp.body?.string().orEmpty())
        }
    }

    private fun unwrapBody(code: Int, body: String): String {
        if (code in 200..299) return body
        val msg = runCatching {
            JSONObject(body).optString("error").ifBlank { JSONObject(body).optString("message") }
        }.getOrNull().orEmpty().ifBlank { "Server error ($code)" }
        throw CloudApiException(code, msg)
    }

    private fun catalogCacheKey(
        page: Int,
        pageSize: Int,
        language: String,
        hasAudio: Boolean,
        query: String,
    ): String = "catalog:p=$page:s=$pageSize:l=$language:a=$hasAudio:q=${query.trim().lowercase()}"

    private fun isStale(updatedAtMs: Long, ttlMs: Long): Boolean =
        System.currentTimeMillis() - updatedAtMs > ttlMs

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val CATALOG_TTL_MS = 6L * 60L * 60L * 1000L   // 6 hours
        private const val CONTENT_TTL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days (books are immutable)
    }
}
