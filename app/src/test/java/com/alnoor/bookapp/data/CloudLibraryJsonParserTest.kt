package com.alnoor.bookapp.data

import com.alnoor.bookapp.audio.SignedUrlRefreshPolicy
import com.alnoor.bookapp.domain.model.SignedAudioGrant
import com.alnoor.bookapp.domain.model.isRtlLanguageCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudLibraryJsonParserTest {

    @Test
    fun parsesPaginatedBookCatalogWithCoverUrlAndLanguageFacets() {
        val raw = """
            {
              "items": [
                {
                  "editionId": 34,
                  "bookSlug": "cag-ve-nesil-1",
                  "title": "Çağ ve Nesil",
                  "alternateTitle": "Çağ ve Nesil",
                  "authorName": "M. Fethullah Gülen",
                  "language": "tr",
                  "kind": "turkish_web_edition",
                  "volume": 1,
                  "publicationMonth": null,
                  "isbn": null,
                  "sourceUrl": "https://example.com",
                  "sectionCount": 36,
                  "textCount": 754,
                  "linkedAudioCount": 1,
                  "coverUrl": "https://pclmhfwstwwfrouxwsne.supabase.co/storage/v1/object/public/gulen-covers/nabni_hadaratana.webp"
                }
              ],
              "page": 1,
              "pageSize": 24,
              "total": 84,
              "hasMore": true,
              "totalCatalogBooks": 84,
              "audioBookCount": 19,
              "languageCounts": {"tr": 50, "ar": 28, "en": 2}
            }
        """.trimIndent()

        val page = CloudLibraryJsonParser.parseCatalogPage(raw)
        assertEquals(1, page.page)
        assertEquals(84, page.totalCatalogBooks)
        assertEquals(19, page.audioBookCount)
        assertTrue(page.hasMore)
        assertEquals(50, page.languageCounts["tr"])

        val item = page.items.single()
        assertEquals(34L, item.editionId)
        assertEquals("cag-ve-nesil-1", item.bookSlug)
        assertEquals("Çağ ve Nesil", item.title)
        assertEquals(1, item.linkedAudioCount)
        assertFalse(item.isRtl)
        assertTrue(item.coverUrl!!.endsWith("/nabni_hadaratana.webp"))
    }

    @Test
    fun parsesTimedPassageAudioLinkAndExternalReferenceSeparately() {
        val raw = """
            {
              "section": {
                "id": 1219,
                "editionId": 34,
                "position": 27,
                "title": "Bizim Maarifimiz",
                "kind": "chapter",
                "partTitle": null,
                "sourceUrl": "https://github.com/example",
                "language": "tr",
                "bookSlug": "cag-ve-nesil-1",
                "bookTitle": "Çağ ve Nesil"
              },
              "texts": [
                {"id": 100, "sectionId": 1219, "position": 1, "kind": "paragraph", "text": "Maarif davamız üzerine."}
              ],
              "audioLinks": [
                {
                  "editionId": 34,
                  "bookSlug": "cag-ve-nesil-1",
                  "bookTitle": "Çağ ve Nesil",
                  "bookLanguage": "tr",
                  "bookVolume": 1,
                  "chapterId": 1219,
                  "chapterPosition": 27,
                  "chapterTitle": "Bizim Maarifimiz",
                  "paragraphPosition": null,
                  "relationship": "audiobook_spoken_passage",
                  "linkedPassage": null,
                  "passageSourceUrl": null,
                  "recordingId": "pirlanta-dinle-cag-ve-nesil-1-09",
                  "recordingTitle": "9. Bizim Maarifimiz - Çağ ve Nesil 1",
                  "speaker": null,
                  "recordingSourceUrl": "https://podcasters.spotify.com/example",
                  "mediaCoverage": "complete_publisher_episode",
                  "audioDurationMs": 1022769,
                  "sourceStartMs": 276543,
                  "sourceEndMs": 306210,
                  "localStartMs": 276543,
                  "localEndMs": 306210,
                  "passageTimedToUploadedAudio": true
                }
              ],
              "externalAudioLinks": [
                {
                  "editionId": 20,
                  "bookSlug": "turuq_al_irshad",
                  "bookTitle": "طرق الإرشاد",
                  "language": "ar",
                  "chapterId": 675,
                  "chapterPosition": 18,
                  "chapterTitle": "نظرة",
                  "recordingId": "youtube-D6uVIIzCToY",
                  "recordingTitle": "الكتاب المسموع",
                  "publisher": "Gulen Arabic",
                  "recordingSourceUrl": "https://youtu.be/D6uVIIzCToY",
                  "mediaCoverage": "publisher_labeled_chapter_part",
                  "reuseStatus": "link_only",
                  "relationship": "publisher_labeled_audiobook_chapter_part",
                  "note": "External reference only"
                }
              ]
            }
        """.trimIndent()

        val bundle = CloudLibraryJsonParser.parseSectionTexts(raw)
        assertEquals(1219L, bundle.section.id)
        assertEquals("Bizim Maarifimiz", bundle.section.title)
        assertEquals(1, bundle.texts.size)
        assertEquals("Maarif davamız üzerine.", bundle.texts.first().text)

        val audio = bundle.audioLinks.single()
        assertEquals("pirlanta-dinle-cag-ve-nesil-1-09", audio.recordingId)
        assertEquals(276543L, audio.localStartMs)
        assertEquals(306210L, audio.localEndMs)
        assertTrue(audio.passageTimedToUploadedAudio)
        assertFalse(audio.isBookLevelOnly)

        val ext = bundle.externalAudioLinks.single()
        assertEquals("youtube-D6uVIIzCToY", ext.recordingId)
        assertEquals("link_only", ext.reuseStatus)
    }

    @Test
    fun parsesAudiobookPlaylistsPreservingProvenanceFields() {
        val raw = """
            {
              "playlists": [
                {
                  "collectionId": "soundcloud-gulenarabic-turuq-al-irshad",
                  "collectionTitle": "طرق الإرشاد في الفكر والحياة",
                  "collectionCoverage": "publisher_numbered_chapter_readings",
                  "language": "ar",
                  "narrator": "Huzeyfe Dalmaz",
                  "publisher": "Gulen Arabic",
                  "relatedWork": "turuq_al_irshad",
                  "trackCount": 1,
                  "totalDurationMs": 320000,
                  "tracks": [
                    {
                      "recordingId": "soundcloud-gulenarabic-turuq-al-irshad-01",
                      "collectionId": "soundcloud-gulenarabic-turuq-al-irshad",
                      "title": "الحلقة ١",
                      "relatedWork": "turuq_al_irshad",
                      "language": "ar",
                      "narrator": "Huzeyfe Dalmaz",
                      "creditRole": "narrator",
                      "publisher": "Gulen Arabic",
                      "sourceVolume": 1,
                      "sourceTrack": 1,
                      "sourceArchiveItem": null,
                      "sourcePageUrl": "https://soundcloud.com/example",
                      "sourceMediaUrl": null,
                      "sourceFormat": "ogg",
                      "audioTransform": "opus",
                      "editionMatch": "matched",
                      "matchEvidence": "title match",
                      "trackCoverage": "complete_publisher_source_track",
                      "reuseStatus": "verified",
                      "reuseEvidence": "Official publisher upload",
                      "durationMs": 320000
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val playlists = CloudLibraryJsonParser.parsePlaylists(raw)
        assertEquals(1, playlists.size)
        val pl = playlists.single()
        assertEquals("publisher_numbered_chapter_readings", pl.collectionCoverage)
        assertEquals("Huzeyfe Dalmaz", pl.narrator)
        assertEquals("Gulen Arabic", pl.publisher)

        val track = pl.tracks.single()
        assertEquals(1, track.sourceVolume)
        assertEquals(1, track.sourceTrack)
        assertEquals("https://soundcloud.com/example", track.sourcePageUrl)
        assertEquals("Official publisher upload", track.reuseEvidence)
        assertNull(track.sourceArchiveItem)
    }

    @Test
    fun signedUrlRefreshPolicyAndLanguageDirectionsWorkAccurately() {
        val now = 1_700_000_000_000L
        val freshGrant = SignedAudioGrant(
            recordingId = "pirlanta-dinle-cag-ve-nesil-1-09",
            title = "9. Bizim Maarifimiz",
            signedUrl = "https://example.supabase.co/storage/v1/object/sign/bucket/a.ogg?token=abc",
            expiresInSeconds = 900,
            expiresAtEpochMs = now + 900_000L,
            durationMs = 1_022_769L,
            mimeType = "audio/ogg",
            mediaCoverage = "complete_publisher_episode",
        )
        assertFalse(freshGrant.needsRefresh(nowEpochMs = now))
        assertTrue(freshGrant.needsRefresh(nowEpochMs = now + 850_000L))

        assertTrue(SignedUrlRefreshPolicy.isRecoverableAuthHttpStatus(401))
        assertTrue(SignedUrlRefreshPolicy.isRecoverableAuthHttpStatus(403))
        assertTrue(SignedUrlRefreshPolicy.isRecoverableAuthHttpStatus(400))
        assertFalse(SignedUrlRefreshPolicy.isRecoverableAuthHttpStatus(404))

        assertTrue(isRtlLanguageCode("ar"))
        assertTrue(isRtlLanguageCode("ur"))
        assertFalse(isRtlLanguageCode("tr"))
        assertFalse(isRtlLanguageCode("en"))

        assertTrue(AppRecordingLibrary.isSupportedAudioName("track01.ogg"))
        assertTrue(AppRecordingLibrary.isSupportedAudioName("legacy.MP3"))
        assertTrue(AppRecordingLibrary.isSupportedAudioName("clip.wav"))
        assertFalse(AppRecordingLibrary.isSupportedAudioName("catalog.db"))
    }
}
