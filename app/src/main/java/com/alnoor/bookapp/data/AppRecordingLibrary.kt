package com.alnoor.bookapp.data

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.alnoor.bookapp.domain.model.LocalImportedRecording
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class OfflineRecordingLibraryState(
    val hasImportedCatalog: Boolean = false,
    val catalogFileName: String? = null,
    val audioFolderDisplayName: String? = null,
    val recordings: List<LocalImportedRecording> = emptyList(),
    val lastError: String? = null,
)

/**
 * Offline SQLite recording catalog import & local audio file playback API.
 * Preserves full offline import and local file playback alongside [CloudLibraryRepository].
 */
class AppRecordingLibrary(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val importDir = File(context.filesDir, "offline_recordings").apply { mkdirs() }
    private val importedCatalogFile = File(importDir, "imported_recordings.db")

    private val _state = MutableStateFlow(OfflineRecordingLibraryState())
    val state: StateFlow<OfflineRecordingLibraryState> = _state.asStateFlow()

    suspend fun reload() = withContext(Dispatchers.IO) {
        val folderUri = prefs.getString(KEY_AUDIO_FOLDER_URI, null)?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val folderName = prefs.getString(KEY_AUDIO_FOLDER_NAME, null)
        val catalogName = prefs.getString(KEY_CATALOG_NAME, null)

        if (!importedCatalogFile.exists() || importedCatalogFile.length() == 0L) {
            // Also check if user imported standalone local audio files directly into importDir/audio
            val standalone = scanLocalAudioFiles(folderUri)
            _state.value = OfflineRecordingLibraryState(
                hasImportedCatalog = false,
                catalogFileName = null,
                audioFolderDisplayName = folderName,
                recordings = standalone,
                lastError = null,
            )
            return@withContext
        }

        val parsed = runCatching {
            readRecordingsFromSqlite(importedCatalogFile, folderUri)
        }
        parsed.onSuccess { list ->
            _state.value = OfflineRecordingLibraryState(
                hasImportedCatalog = true,
                catalogFileName = catalogName ?: importedCatalogFile.name,
                audioFolderDisplayName = folderName,
                recordings = list,
                lastError = null,
            )
        }.onFailure { err ->
            _state.value = OfflineRecordingLibraryState(
                hasImportedCatalog = false,
                catalogFileName = catalogName,
                audioFolderDisplayName = folderName,
                recordings = emptyList(),
                lastError = err.message ?: "Failed to read imported SQLite recording database",
            )
        }
    }

    /**
     * Imports a user-selected SQLite database file (`.db` / `.sqlite`) containing `recordings`
     * (and optionally `recording_text_links`) into app-private storage.
     */
    suspend fun importSqliteCatalog(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val tempFile = File(importDir, "imported_recordings.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected SQLite file")

            // Validate SQLite integrity and table presence before replacing active catalog
            val testList = readRecordingsFromSqlite(tempFile, currentFolderUri())
            if (importedCatalogFile.exists()) importedCatalogFile.delete()
            check(tempFile.renameTo(importedCatalogFile)) { "Could not store imported SQLite file" }

            val displayName = DocumentFile.fromSingleUri(context, uri)?.name ?: uri.lastPathSegment ?: "recordings.db"
            prefs.edit().putString(KEY_CATALOG_NAME, displayName).apply()
            reload()
            testList.size
        }.onFailure { err ->
            _state.value = _state.value.copy(lastError = err.message ?: "Import failed")
        }
    }

    /**
     * Imports a single local audio file (`.ogg`, `.mp3`, `.wav`, `.m4a`) directly into offline storage
     * for immediate offline playback even without a full SQLite archive.
     */
    suspend fun importSingleAudioFile(uri: Uri): Result<LocalImportedRecording> = withContext(Dispatchers.IO) {
        runCatching {
            val audioDir = File(importDir, "audio").apply { mkdirs() }
            val originalName = DocumentFile.fromSingleUri(context, uri)?.name
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "recording_${System.currentTimeMillis()}.ogg"
            val safeName = originalName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val destFile = File(audioDir, safeName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected audio file")
            reload()
            LocalImportedRecording(
                recordingId = "local:${destFile.nameWithoutExtension}",
                title = destFile.nameWithoutExtension.replace('-', ' ').replace('_', ' '),
                bookSlug = null,
                sectionPosition = null,
                speaker = null,
                language = null,
                mediaCoverage = "local_imported_file",
                localAudioPath = destFile.absolutePath,
                resolvedUriString = Uri.fromFile(destFile).toString(),
                durationMs = 0L,
                localStartMs = null,
                localEndMs = null,
            )
        }
    }

    /**
     * Persists a SAF directory URI where local `.ogg`/`.mp3`/`.wav` recording files live.
     */
    suspend fun attachLocalAudioFolder(treeUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val doc = DocumentFile.fromTreeUri(context, treeUri)
            val name = doc?.name ?: treeUri.lastPathSegment ?: "Audio Folder"
            prefs.edit()
                .putString(KEY_AUDIO_FOLDER_URI, treeUri.toString())
                .putString(KEY_AUDIO_FOLDER_NAME, name)
                .apply()
            reload()
            _state.value.recordings.count { it.isPlayableLocally }
        }
    }

    suspend fun clearImportedCatalog() = withContext(Dispatchers.IO) {
        if (importedCatalogFile.exists()) importedCatalogFile.delete()
        prefs.edit().remove(KEY_CATALOG_NAME).apply()
        reload()
    }

    private fun currentFolderUri(): Uri? =
        prefs.getString(KEY_AUDIO_FOLDER_URI, null)?.let { runCatching { Uri.parse(it) }.getOrNull() }

    private fun scanLocalAudioFiles(folderUri: Uri?): List<LocalImportedRecording> {
        val results = mutableListOf<LocalImportedRecording>()
        val audioDir = File(importDir, "audio")
        if (audioDir.exists()) {
            audioDir.listFiles()
                ?.filter { it.isFile && isSupportedAudioName(it.name) }
                ?.sortedBy { it.name }
                ?.forEach { file ->
                    results += LocalImportedRecording(
                        recordingId = "local:${file.nameWithoutExtension}",
                        title = file.nameWithoutExtension.replace('-', ' ').replace('_', ' '),
                        bookSlug = null,
                        sectionPosition = null,
                        speaker = null,
                        language = null,
                        mediaCoverage = "local_imported_file",
                        localAudioPath = file.absolutePath,
                        resolvedUriString = Uri.fromFile(file).toString(),
                        durationMs = 0L,
                        localStartMs = null,
                        localEndMs = null,
                    )
                }
        }
        if (folderUri != null) {
            val tree = DocumentFile.fromTreeUri(context, folderUri)
            collectAudioDocs(tree, results)
        }
        return results
    }

    private fun collectAudioDocs(root: DocumentFile?, out: MutableList<LocalImportedRecording>, depth: Int = 0) {
        if (root == null || depth > 3 || out.size >= 250) return
        root.listFiles().forEach { child ->
            if (child.isDirectory) {
                collectAudioDocs(child, out, depth + 1)
            } else if (child.isFile && isSupportedAudioName(child.name.orEmpty())) {
                val fname = child.name.orEmpty()
                val base = fname.substringBeforeLast('.')
                out += LocalImportedRecording(
                    recordingId = "folder:$base",
                    title = base.replace('-', ' ').replace('_', ' '),
                    bookSlug = null,
                    sectionPosition = null,
                    speaker = null,
                    language = null,
                    mediaCoverage = "local_folder_file",
                    localAudioPath = fname,
                    resolvedUriString = child.uri.toString(),
                    durationMs = 0L,
                    localStartMs = null,
                    localEndMs = null,
                )
            }
        }
    }

    internal fun readRecordingsFromSqlite(dbFile: File, folderUri: Uri?): List<LocalImportedRecording> {
        val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        val fileIndex = buildLocalAudioIndex(folderUri)
        return db.use { sqlite ->
            val hasLinks = hasTable(sqlite, "recording_text_links")
            val query = if (hasLinks) {
                """
                SELECT
                    r.recording_id,
                    r.title,
                    l.book_slug,
                    l.section_position,
                    r.speaker,
                    r.language,
                    r.media_coverage,
                    r.local_audio_path,
                    COALESCE(r.local_duration_ms, r.reported_duration_ms, 0) AS duration_ms,
                    l.local_start_ms,
                    l.local_end_ms
                FROM recordings r
                LEFT JOIN recording_text_links l ON l.recording_id = r.recording_id
                WHERE r.local_audio_path IS NOT NULL AND length(trim(r.local_audio_path)) > 0
                ORDER BY l.book_slug ASC, l.section_position ASC, r.recording_id ASC
                """.trimIndent()
            } else {
                """
                SELECT
                    recording_id,
                    title,
                    NULL AS book_slug,
                    NULL AS section_position,
                    speaker,
                    language,
                    media_coverage,
                    local_audio_path,
                    COALESCE(local_duration_ms, reported_duration_ms, 0) AS duration_ms,
                    NULL AS local_start_ms,
                    NULL AS local_end_ms
                FROM recordings
                WHERE local_audio_path IS NOT NULL AND length(trim(local_audio_path)) > 0
                ORDER BY recording_id ASC
                """.trimIndent()
            }
            val list = mutableListOf<LocalImportedRecording>()
            sqlite.rawQuery(query, null).use { cursor ->
                while (cursor.moveToNext()) {
                    val rawPath = cursor.getString(7).orEmpty()
                    val resolved = resolveLocalAudioUri(rawPath, fileIndex)
                    list += LocalImportedRecording(
                        recordingId = cursor.getString(0).orEmpty(),
                        title = cursor.getString(1).orEmpty(),
                        bookSlug = cursor.takeIf { !it.isNull(2) }?.getString(2),
                        sectionPosition = cursor.takeIf { !it.isNull(3) }?.getInt(3),
                        speaker = cursor.takeIf { !it.isNull(4) }?.getString(4),
                        language = cursor.takeIf { !it.isNull(5) }?.getString(5),
                        mediaCoverage = cursor.takeIf { !it.isNull(6) }?.getString(6),
                        localAudioPath = rawPath,
                        resolvedUriString = resolved,
                        durationMs = cursor.getLong(8),
                        localStartMs = cursor.takeIf { !it.isNull(9) }?.getLong(9),
                        localEndMs = cursor.takeIf { !it.isNull(10) }?.getLong(10),
                    )
                }
            }
            list
        }
    }

    private fun hasTable(db: SQLiteDatabase, name: String): Boolean {
        db.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type='table' AND name=? LIMIT 1",
            arrayOf(name),
        ).use { c -> return c.moveToFirst() }
    }

    private fun buildLocalAudioIndex(folderUri: Uri?): Map<String, String> {
        val index = HashMap<String, String>()
        val localDir = File(importDir, "audio")
        if (localDir.exists()) {
            localDir.walkTopDown().filter { it.isFile }.forEach { f ->
                val uriStr = Uri.fromFile(f).toString()
                index[f.name.lowercase()] = uriStr
                index[f.absolutePath.lowercase()] = uriStr
            }
        }
        if (folderUri != null) {
            fun walkDoc(doc: DocumentFile?, depth: Int) {
                if (doc == null || depth > 4) return
                doc.listFiles().forEach { child ->
                    if (child.isDirectory) {
                        walkDoc(child, depth + 1)
                    } else if (child.isFile) {
                        val name = child.name?.lowercase() ?: return@forEach
                        index[name] = child.uri.toString()
                    }
                }
            }
            walkDoc(DocumentFile.fromTreeUri(context, folderUri), 0)
        }
        return index
    }

    private fun resolveLocalAudioUri(rawPath: String, fileIndex: Map<String, String>): String? {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty()) return null
        val directFile = File(trimmed)
        if (directFile.exists() && directFile.isFile) {
            return Uri.fromFile(directFile).toString()
        }
        val baseName = trimmed.substringAfterLast('/').substringAfterLast('\\').lowercase()
        return fileIndex[trimmed.lowercase()] ?: fileIndex[baseName]
    }

    companion object {
        private const val PREFS_NAME = "gulen_offline_recordings_v1"
        private const val KEY_CATALOG_NAME = "catalog_name"
        private const val KEY_AUDIO_FOLDER_URI = "audio_folder_uri"
        private const val KEY_AUDIO_FOLDER_NAME = "audio_folder_name"

        fun isSupportedAudioName(name: String): Boolean {
            val lower = name.lowercase()
            return lower.endsWith(".ogg") ||
                lower.endsWith(".opus") ||
                lower.endsWith(".mp3") ||
                lower.endsWith(".wav") ||
                lower.endsWith(".m4a")
        }
    }
}
