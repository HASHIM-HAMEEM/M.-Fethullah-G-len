package com.alnoor.bookapp.data

import com.alnoor.bookapp.domain.model.AudiobookPlaylist
import com.alnoor.bookapp.domain.model.AudiobookTrack
import com.alnoor.bookapp.domain.model.BookAudioLink
import com.alnoor.bookapp.domain.model.CloudCatalogPage
import com.alnoor.bookapp.domain.model.CloudEdition
import com.alnoor.bookapp.domain.model.CloudEditionAudioBundle
import com.alnoor.bookapp.domain.model.CloudEditionSectionsBundle
import com.alnoor.bookapp.domain.model.CloudSearchHit
import com.alnoor.bookapp.domain.model.CloudSection
import com.alnoor.bookapp.domain.model.CloudSectionTextsBundle
import com.alnoor.bookapp.domain.model.CloudTextBlock
import com.alnoor.bookapp.domain.model.ExternalAudioReference
import com.alnoor.bookapp.domain.model.SignedAudioGrant
import com.alnoor.bookapp.domain.model.VerifiedAudioWindow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON parser for `library-api` Edge Function payloads.
 * Zero reflection, R8-safe, and directly unit-testable on the JVM.
 */
object CloudLibraryJsonParser {

    fun parseCatalogPage(rawJson: String): CloudCatalogPage {
        val obj = JSONObject(rawJson)
        val itemsArr = obj.optJSONArray("items") ?: JSONArray()
        val items = buildList(itemsArr.length()) {
            for (i in 0 until itemsArr.length()) {
                add(parseEdition(itemsArr.getJSONObject(i)))
            }
        }
        val langCountsObj = obj.optJSONObject("languageCounts")
        val langCounts = buildMap {
            if (langCountsObj != null) {
                val keys = langCountsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, langCountsObj.optInt(key, 0))
                }
            }
        }
        return CloudCatalogPage(
            items = items,
            page = obj.optInt("page", 1),
            pageSize = obj.optInt("pageSize", 24),
            total = obj.optInt("total", items.size),
            hasMore = obj.optBoolean("hasMore", false),
            totalCatalogBooks = obj.optInt("totalCatalogBooks", obj.optInt("total", items.size)),
            audioBookCount = obj.optInt("audioBookCount", 0),
            languageCounts = langCounts,
        )
    }

    fun parseEdition(obj: JSONObject): CloudEdition = CloudEdition(
        editionId = obj.getLong("editionId"),
        bookSlug = obj.getString("bookSlug"),
        title = obj.getString("title"),
        alternateTitle = obj.optNullableString("alternateTitle"),
        authorName = obj.optString("authorName", "M. Fethullah Gülen"),
        language = obj.optString("language", "ar"),
        kind = obj.optString("kind", ""),
        volume = obj.optNullableInt("volume"),
        publicationMonth = obj.optNullableString("publicationMonth"),
        isbn = obj.optNullableString("isbn"),
        sourceUrl = obj.optNullableString("sourceUrl"),
        sectionCount = obj.optInt("sectionCount", 0),
        textCount = obj.optInt("textCount", 0),
        linkedAudioCount = obj.optInt("linkedAudioCount", 0),
        coverUrl = obj.optNullableString("coverUrl"),
    )

    fun parseEditionSections(rawJson: String): CloudEditionSectionsBundle {
        val obj = JSONObject(rawJson)
        val edition = parseEdition(obj.getJSONObject("edition"))
        val secArr = obj.optJSONArray("sections") ?: JSONArray()
        val sections = buildList(secArr.length()) {
            for (i in 0 until secArr.length()) {
                val s = secArr.getJSONObject(i)
                add(
                    CloudSection(
                        id = s.getLong("id"),
                        editionId = s.getLong("editionId"),
                        position = s.optInt("position", i + 1),
                        title = s.optNullableString("title"),
                        kind = s.optString("kind", "chapter"),
                        partTitle = s.optNullableString("partTitle"),
                        publicationMonth = s.optNullableString("publicationMonth"),
                        sourceUrl = s.optNullableString("sourceUrl"),
                        audioCount = s.optInt("audioCount", 0),
                        hasTimedPassage = s.optBoolean("hasTimedPassage", false),
                    )
                )
            }
        }
        return CloudEditionSectionsBundle(edition = edition, sections = sections)
    }

    fun parseSectionTexts(rawJson: String): CloudSectionTextsBundle {
        val obj = JSONObject(rawJson)
        val s = obj.getJSONObject("section")
        val section = CloudSection(
            id = s.getLong("id"),
            editionId = s.getLong("editionId"),
            position = s.optInt("position", 1),
            title = s.optNullableString("title"),
            kind = s.optString("kind", "chapter"),
            partTitle = s.optNullableString("partTitle"),
            publicationMonth = null,
            sourceUrl = s.optNullableString("sourceUrl"),
        )
        val txtArr = obj.optJSONArray("texts") ?: JSONArray()
        val texts = buildList(txtArr.length()) {
            for (i in 0 until txtArr.length()) {
                val t = txtArr.getJSONObject(i)
                add(
                    CloudTextBlock(
                        id = t.getLong("id"),
                        sectionId = t.getLong("sectionId"),
                        position = t.optInt("position", i + 1),
                        kind = t.optString("kind", "paragraph"),
                        text = t.optString("text", ""),
                    )
                )
            }
        }
        val links = parseAudioLinkList(obj.optJSONArray("audioLinks"))
        val externals = parseExternalLinkList(obj.optJSONArray("externalAudioLinks"))
        val verifiedArr = obj.optJSONArray("verifiedWindows")
        val verifiedWindows = if (verifiedArr == null) emptyList() else buildList(verifiedArr.length()) {
            for (i in 0 until verifiedArr.length()) {
                val w = verifiedArr.getJSONObject(i)
                add(
                    VerifiedAudioWindow(
                        recordingId = w.optString("recordingId", ""),
                        reviewKind = w.optString("reviewKind", "recording_window"),
                        audioStartMs = w.optLong("audioStartMs", 0L),
                        audioEndMs = w.optLong("audioEndMs", 0L),
                        status = w.optString("status", ""),
                        firstTextId = w.optNullableLong("firstTextId"),
                        lastTextId = w.optNullableLong("lastTextId"),
                        firstToken = w.optNullableInt("firstToken"),
                        lastToken = w.optNullableInt("lastToken"),
                        matchedTermShare = w.optNullableDouble("matchedTermShare"),
                    )
                )
            }
        }
        return CloudSectionTextsBundle(
            section = section.copy(
                audioCount = links.size,
                hasTimedPassage = links.any { it.passageTimedToUploadedAudio } || verifiedWindows.any { it.isHighConfidence },
            ),
            language = s.optString("language", "ar"),
            bookSlug = s.optString("bookSlug", ""),
            bookTitle = s.optString("bookTitle", ""),
            texts = texts,
            audioLinks = links,
            externalAudioLinks = externals,
            verifiedWindows = verifiedWindows,
        )
    }

    fun parseEditionAudio(rawJson: String): CloudEditionAudioBundle {
        val obj = JSONObject(rawJson)
        val playable = parseAudioLinkList(obj.optJSONArray("playableLinks"))
        val bookLevel = parseAudioLinkList(obj.optJSONArray("bookLevelLinks"))
        val chapterLinks = parseAudioLinkList(obj.optJSONArray("chapterLinks"))
        val external = parseExternalLinkList(obj.optJSONArray("externalReferences"))
        return CloudEditionAudioBundle(
            editionId = obj.getLong("editionId"),
            chapterId = obj.optNullableLong("chapterId"),
            playableLinks = playable,
            bookLevelLinks = bookLevel,
            chapterLinks = chapterLinks,
            externalReferences = external,
        )
    }

    fun parseAudioLinksIndex(rawJson: String): List<BookAudioLink> {
        val obj = JSONObject(rawJson)
        return parseAudioLinkList(obj.optJSONArray("links"))
    }

    fun parsePlaylists(rawJson: String): List<AudiobookPlaylist> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("playlists") ?: JSONArray()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val tracksArr = p.optJSONArray("tracks") ?: JSONArray()
                val tracks = buildList(tracksArr.length()) {
                    for (j in 0 until tracksArr.length()) {
                        val t = tracksArr.getJSONObject(j)
                        add(
                            AudiobookTrack(
                                recordingId = t.getString("recordingId"),
                                collectionId = t.getString("collectionId"),
                                title = t.optString("title", ""),
                                relatedWork = t.optNullableString("relatedWork"),
                                language = t.optNullableString("language"),
                                narrator = t.optNullableString("narrator"),
                                creditRole = t.optNullableString("creditRole"),
                                publisher = t.optNullableString("publisher"),
                                sourceVolume = t.optInt("sourceVolume", 1),
                                sourceTrack = t.optInt("sourceTrack", 0),
                                sourceArchiveItem = t.optNullableString("sourceArchiveItem"),
                                sourcePageUrl = t.optNullableString("sourcePageUrl"),
                                sourceMediaUrl = t.optNullableString("sourceMediaUrl"),
                                sourceFormat = t.optNullableString("sourceFormat"),
                                audioTransform = t.optNullableString("audioTransform"),
                                editionMatch = t.optNullableString("editionMatch"),
                                matchEvidence = t.optNullableString("matchEvidence"),
                                trackCoverage = t.optString("trackCoverage", ""),
                                reuseStatus = t.optNullableString("reuseStatus"),
                                reuseEvidence = t.optNullableString("reuseEvidence"),
                                durationMs = t.optLong("durationMs", 0L),
                            )
                        )
                    }
                }
                add(
                    AudiobookPlaylist(
                        collectionId = p.getString("collectionId"),
                        collectionTitle = p.optString("collectionTitle", ""),
                        collectionCoverage = p.optString("collectionCoverage", ""),
                        language = p.optNullableString("language"),
                        narrator = p.optNullableString("narrator"),
                        publisher = p.optNullableString("publisher"),
                        relatedWork = p.optNullableString("relatedWork"),
                        trackCount = p.optInt("trackCount", tracks.size),
                        totalDurationMs = p.optLong("totalDurationMs", 0L),
                        tracks = tracks,
                    )
                )
            }
        }
    }

    fun parseSearchResults(rawJson: String): List<CloudSearchHit> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("results") ?: JSONArray()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                add(
                    CloudSearchHit(
                        editionId = r.getLong("editionId"),
                        bookSlug = r.optString("bookSlug", ""),
                        bookTitle = r.optString("bookTitle", ""),
                        language = r.optString("language", "ar"),
                        sectionId = r.getLong("sectionId"),
                        sectionPosition = r.optInt("sectionPosition", 1),
                        sectionTitle = r.optNullableString("sectionTitle"),
                        textId = r.getLong("textId"),
                        textPosition = r.optInt("textPosition", 1),
                        text = r.optString("text", ""),
                    )
                )
            }
        }
    }

    fun parseSignedAudioGrant(rawJson: String): SignedAudioGrant {
        val obj = JSONObject(rawJson)
        return SignedAudioGrant(
            recordingId = obj.getString("recordingId"),
            title = obj.optString("title", ""),
            signedUrl = obj.getString("signedUrl"),
            expiresInSeconds = obj.optInt("expiresInSeconds", 900),
            expiresAtEpochMs = obj.optLong("expiresAtEpochMs", System.currentTimeMillis() + 900_000L),
            durationMs = obj.optNullableLong("durationMs"),
            mimeType = obj.optString("mimeType", "audio/ogg"),
            mediaCoverage = obj.optNullableString("mediaCoverage"),
        )
    }

    private fun parseAudioLinkList(arr: JSONArray?): List<BookAudioLink> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                add(
                    BookAudioLink(
                        editionId = a.getLong("editionId"),
                        bookSlug = a.optString("bookSlug", ""),
                        bookTitle = a.optString("bookTitle", ""),
                        bookLanguage = a.optString("bookLanguage", "ar"),
                        bookVolume = a.optNullableInt("bookVolume"),
                        chapterId = a.optNullableLong("chapterId"),
                        chapterPosition = a.optNullableInt("chapterPosition"),
                        chapterTitle = a.optNullableString("chapterTitle"),
                        paragraphPosition = a.optNullableInt("paragraphPosition"),
                        relationship = a.optString("relationship", ""),
                        linkedPassage = a.optNullableString("linkedPassage"),
                        passageSourceUrl = a.optNullableString("passageSourceUrl"),
                        recordingId = a.getString("recordingId"),
                        recordingTitle = a.optString("recordingTitle", ""),
                        audioLanguage = a.optNullableString("audioLanguage"),
                        speaker = a.optNullableString("speaker"),
                        recordingSourceUrl = a.optNullableString("recordingSourceUrl"),
                        mediaCoverage = a.optString("mediaCoverage", ""),
                        audioDurationMs = a.optNullableLong("audioDurationMs"),
                        sourceStartMs = a.optNullableLong("sourceStartMs"),
                        sourceEndMs = a.optNullableLong("sourceEndMs"),
                        localStartMs = a.optNullableLong("localStartMs"),
                        localEndMs = a.optNullableLong("localEndMs"),
                        passageTimedToUploadedAudio = a.optBoolean("passageTimedToUploadedAudio", false),
                    )
                )
            }
        }
    }

    private fun parseExternalLinkList(arr: JSONArray?): List<ExternalAudioReference> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                add(
                    ExternalAudioReference(
                        editionId = e.getLong("editionId"),
                        bookSlug = e.optString("bookSlug", ""),
                        bookTitle = e.optString("bookTitle", ""),
                        language = e.optString("language", "ar"),
                        chapterId = e.optNullableLong("chapterId"),
                        chapterPosition = e.optNullableInt("chapterPosition"),
                        chapterTitle = e.optNullableString("chapterTitle"),
                        recordingId = e.getString("recordingId"),
                        recordingTitle = e.optString("recordingTitle", ""),
                        publisher = e.optNullableString("publisher"),
                        recordingSourceUrl = e.optNullableString("recordingSourceUrl"),
                        mediaCoverage = e.optNullableString("mediaCoverage"),
                        reuseStatus = e.optNullableString("reuseStatus"),
                        relationship = e.optNullableString("relationship"),
                        note = e.optNullableString("note"),
                    )
                )
            }
        }
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key).takeIf { !it.isNaN() }
}
