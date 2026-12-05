package com.alnoor.bookapp.domain

import com.alnoor.bookapp.domain.model.BookAudioLink
import com.alnoor.bookapp.domain.model.CloudTextBlock
import com.alnoor.bookapp.domain.model.VerifiedAudioWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterAudioTextSyncEngineTest {

    private fun sampleTexts(): List<CloudTextBlock> = listOf(
        CloudTextBlock(1L, 1219L, 1, "paragraph", "Bizim maarifimiz ve eğitim davamız üzerine ilk paragraf metni."),
        CloudTextBlock(2L, 1219L, 2, "paragraph", "İkinci paragraf burada yer alıyor ve biraz daha uzun bir metin içeriyor."),
        CloudTextBlock(3L, 1219L, 3, "paragraph", "Üçüncü paragraf ile bölümün akışı devam ediyor."),
    )

    private fun wordsBlock(id: Long, sectionId: Long, pos: Int, wordCount: Int): CloudTextBlock {
        val text = (1..wordCount).joinToString(" ") { "kelime$it" }
        return CloudTextBlock(id, sectionId, pos, "paragraph", text)
    }

    private fun sampleLink(
        recordingId: String = "rec-1",
        durationMs: Long = 1_539_014L,
        mediaCoverage: String = "complete_publisher_episode",
        localStartMs: Long? = null,
        localEndMs: Long? = null,
        timed: Boolean = false,
        bookLanguage: String = "tr",
        audioLanguage: String? = "tr",
    ) = BookAudioLink(
        editionId = 34L,
        bookSlug = "cag-ve-nesil-1",
        bookTitle = "Çağ ve Nesil",
        bookLanguage = bookLanguage,
        bookVolume = 1,
        chapterId = 1194L,
        chapterPosition = 2,
        chapterTitle = "Ümit",
        paragraphPosition = null,
        relationship = "audiobook_spoken_passage",
        linkedPassage = null,
        passageSourceUrl = null,
        recordingId = recordingId,
        recordingTitle = "1. Ümit, Susadığımız Soluklar, Nerdesin",
        audioLanguage = audioLanguage,
        speaker = null,
        recordingSourceUrl = null,
        mediaCoverage = mediaCoverage,
        audioDurationMs = durationMs,
        sourceStartMs = localStartMs,
        sourceEndMs = localEndMs,
        localStartMs = localStartMs,
        localEndMs = localEndMs,
        passageTimedToUploadedAudio = timed,
    )

    @Test
    fun anchorsChapterStartAtVerifiedPassageStartMs() {
        val link = sampleLink(
            recordingId = "pirlanta-dinle-cag-ve-nesil-1-09",
            durationMs = 1_022_769L,
            localStartMs = 276_543L,
            localEndMs = 306_210L,
            timed = true,
        )

        val timeline = ChapterAudioTextSyncEngine.buildTimeline(
            texts = sampleTexts(),
            audioLink = link,
            durationMs = 1_022_769L,
        )

        assertEquals(3, timeline.segments.size)
        assertEquals(0, timeline.verifiedAnchorIndex)
        assertEquals(276_543L, timeline.seekTimestampForParagraph(0))
        assertEquals(0, timeline.activeParagraphIndexAt(276_543L))
        assertTrue(timeline.segments.first().isVerifiedAnchor)
        assertEquals(2, timeline.activeParagraphIndexAt(1_000_000L))
    }

    @Test
    fun mapsFullChapterProportionallyForUntimedChapterRecording() {
        val timeline = ChapterAudioTextSyncEngine.buildTimeline(
            texts = sampleTexts(),
            audioLink = null,
            durationMs = 120_000L,
        )

        assertEquals(3, timeline.segments.size)
        assertEquals(0L, timeline.seekTimestampForParagraph(0))
        assertEquals(0, timeline.activeParagraphIndexAt(5_000L))
        val midStart = timeline.seekTimestampForParagraph(1)
        assertNotNull(midStart)
        assertTrue(midStart!! in 20_000L..60_000L)
        assertEquals(1, timeline.activeParagraphIndexAt(midStart + 1_000L))
        assertEquals(2, timeline.activeParagraphIndexAt(115_000L))
    }

    @Test
    fun anchorsParagraphsFromMultiWindowVerificationRecords() {
        val texts = listOf(
            CloudTextBlock(40191L, 2963L, 1, "paragraph", "First verified paragraph text."),
            CloudTextBlock(40192L, 2963L, 2, "paragraph", "Second verified paragraph text."),
            CloudTextBlock(40193L, 2963L, 3, "paragraph", "Third long verified paragraph spanning multiple windows."),
            CloudTextBlock(40194L, 2963L, 4, "paragraph", "Fourth verified paragraph text."),
        )
        val windows = listOf(
            VerifiedAudioWindow("soundcloud-gulenarabic-kzt2-04", "recording_window", 0L, 24_000L, "verified_parallel_passage", 40191L, 40191L),
            VerifiedAudioWindow("soundcloud-gulenarabic-kzt2-04", "recording_window", 24_000L, 48_000L, "verified_parallel_passage", 40192L, 40192L),
            VerifiedAudioWindow("soundcloud-gulenarabic-kzt2-04", "recording_window", 48_000L, 72_000L, "verified_parallel_passage", 40193L, 40193L),
            VerifiedAudioWindow("soundcloud-gulenarabic-kzt2-04", "recording_window", 72_000L, 144_000L, "verified_parallel_passage", 40193L, 40193L),
            VerifiedAudioWindow("soundcloud-gulenarabic-kzt2-04", "recording_window", 144_000L, 168_000L, "verified_parallel_passage", 40194L, 40194L),
        )

        val timeline = ChapterAudioTextSyncEngine.buildTimeline(
            texts = texts,
            audioLink = null,
            durationMs = 180_000L,
            verifiedWindows = windows,
        )

        assertTrue(timeline.isVerificationBacked)
        assertEquals(4, timeline.verifiedAnchorCount)
        assertEquals(0L, timeline.seekTimestampForParagraph(0))
        assertEquals(24_000L, timeline.seekTimestampForParagraph(1))
        assertEquals(48_000L, timeline.seekTimestampForParagraph(2))
        assertEquals(144_000L, timeline.seekTimestampForParagraph(3))
        assertEquals(2, timeline.activeParagraphIndexAt(100_000L))
        assertEquals(3, timeline.activeParagraphIndexAt(155_000L))
    }

    @Test
    fun interpolatesSubWindowWordTokenBoundariesAndSlicesMultiChapterEpisode() {
        // Simulates Çağ ve Nesil 1 Chapter 2 (Ümit) occupying 0:00..1:36 inside a 25:39 (1,539s) episode
        val texts = listOf(
            wordsBlock(29130L, 1194L, 1, 48), // 0..48
            wordsBlock(29131L, 1194L, 2, 46), // 48..94
            wordsBlock(29132L, 1194L, 3, 44), // 94..138
            wordsBlock(29133L, 1194L, 4, 30), // 138..168
        )
        val link = sampleLink(
            recordingId = "pirlanta-dinle-cag-ve-nesil-1-01",
            durationMs = 1_539_014L,
            mediaCoverage = "complete_publisher_episode",
            localStartMs = 60_000L, // mid-chapter verified quote
            localEndMs = 85_000L,
            timed = true,
        )
        val windows = listOf(
            VerifiedAudioWindow("pirlanta-dinle-cag-ve-nesil-1-01", "recording_window", 0L, 24_000L, "partial_text_match", 29130L, 29130L, 0, 24, 0.48),
            // Paragraph 2 starts roughly halfway through 24s..48s (20 words left in p1, 22 words read in p2 -> ~35s!)
            VerifiedAudioWindow("pirlanta-dinle-cag-ve-nesil-1-01", "recording_window", 24_000L, 48_000L, "partial_text_match", 29130L, 29131L, 28, 21, 0.60),
            VerifiedAudioWindow("pirlanta-dinle-cag-ve-nesil-1-01", "recording_window", 48_000L, 72_000L, "verified_passage", 29131L, 29132L, 24, 22, 0.78),
            VerifiedAudioWindow("pirlanta-dinle-cag-ve-nesil-1-01", "recording_window", 72_000L, 96_000L, "verified_passage", 29132L, 29133L, 24, 25, 0.75),
        )

        val timeline = ChapterAudioTextSyncEngine.buildTimeline(
            texts = texts,
            audioLink = link,
            durationMs = 1_539_014L,
            verifiedWindows = windows,
        )

        assertEquals(ChapterSyncMode.WORD_TOKEN_VERIFIED, timeline.syncMode)
        assertTrue(timeline.isSlicedEpisode)
        // Must start at chapter beginning (0ms), NOT mid-chapter local_start_ms (60,000ms)!
        assertEquals(0L, timeline.chapterStartMs)
        // Must NOT stretch across the remaining 24 minutes of Chapters 3 & 4!
        assertTrue("chapterEndMs should stay near ~100s, was ${timeline.chapterEndMs}", timeline.chapterEndMs in 96_000L..115_000L)

        // Paragraph 2 boundary must be interpolated inside 24s..48s (~35s), NOT delayed to 48s!
        val p2Start = timeline.seekTimestampForParagraph(1)!!
        assertTrue("Expected p2 start around ~35s, got $p2Start", p2Start in 32_000L..39_000L)
        assertEquals(1, timeline.activeParagraphIndexAt(42_000L))

        // Playing later chapters (e.g. 12 minutes into episode) must return null for Chapter 2!
        assertNull(timeline.activeParagraphIndexAt(720_000L))
    }

    @Test
    fun splitsMultiPartChapterRejectsOutliersAndRoutesParagraphTaps() {
        // Simulates Turuq al-Irshad Ch.3: 6 paragraphs split across Part 1 (0..2) and Part 2 (3..5),
        // with a noisy low-share backward outlier in Part 2.
        val texts = (0..5).map { i -> wordsBlock(18252L + i, 660L, i + 1, 45) }
        val part1 = sampleLink(
            recordingId = "turuq-02",
            durationMs = 76_000L,
            mediaCoverage = "complete_publisher_source_track",
            bookLanguage = "ar",
            audioLanguage = "ar",
        )
        val part2 = sampleLink(
            recordingId = "turuq-03",
            durationMs = 96_000L,
            mediaCoverage = "complete_publisher_source_track",
            bookLanguage = "ar",
            audioLanguage = "ar",
        )
        val windows = listOf(
            // Part 1 covers paragraphs 0..2
            VerifiedAudioWindow("turuq-02", "recording_window", 0L, 24_000L, "partial_text_match", 18252L, 18252L, 0, 44, 0.55),
            VerifiedAudioWindow("turuq-02", "recording_window", 24_000L, 48_000L, "verified_passage", 18253L, 18253L, 0, 44, 0.78),
            VerifiedAudioWindow("turuq-02", "recording_window", 48_000L, 72_000L, "verified_passage", 18254L, 18254L, 0, 42, 0.72),
            // Part 2 covers paragraphs 3..5 (with 24s intro + backward noise outlier at 48..72s!)
            VerifiedAudioWindow("turuq-03", "recording_window", 24_000L, 48_000L, "verified_passage", 18255L, 18255L, 0, 44, 0.74),
            VerifiedAudioWindow("turuq-03", "recording_window", 48_000L, 72_000L, "partial_text_match", 18252L, 18252L, 10, 20, 0.18), // OUTLIER!
            VerifiedAudioWindow("turuq-03", "recording_window", 72_000L, 96_000L, "verified_passage", 18256L, 18257L, 0, 44, 0.75),
        )

        val unified = ChapterAudioTextSyncEngine.buildUnifiedChapterMap(
            texts = texts,
            audioLinks = listOf(part2, part1), // intentionally reversed input order
            verifiedWindows = windows,
        )

        // Should order Part 1 before Part 2 automatically
        assertEquals("turuq-02", unified.links[0].recordingId)
        assertEquals("turuq-03", unified.links[1].recordingId)
        assertEquals("turuq-03", unified.nextPartLinkAfter("turuq-02")?.recordingId)
        assertNull(unified.nextPartLinkAfter("turuq-03"))

        val t1 = unified.timelineFor("turuq-02")!!
        val t2 = unified.timelineFor("turuq-03")!!

        // Part 1 should NOT claim paragraphs 4..5
        assertEquals(0, t1.coveredStartIndex)
        assertTrue("Part 1 coveredEndIndex should stay <= 3, was ${t1.coveredEndIndex}", t1.coveredEndIndex <= 3)
        assertNull(t1.seekTimestampForParagraph(5))

        // Part 2 should reject the backward outlier and start cleanly at paragraph 3 (index 3)
        assertEquals(3, t2.coveredStartIndex)
        assertEquals(5, t2.coveredEndIndex)
        assertNull(t2.seekTimestampForParagraph(0))

        // Tapping paragraph 5 while Part 1 is active must route directly to Part 2!
        val routed = unified.bestLinkForParagraph(5, preferredRecordingId = "turuq-02")
        assertNotNull(routed)
        assertEquals("turuq-03", routed!!.first.recordingId)
        assertTrue(routed.second in 72_000L..96_000L)
    }

    @Test
    fun respectsIntroSilenceForExcerptOnlyRecordings() {
        val texts = (0..5).map { i -> wordsBlock(15000L + i, 405L, i + 1, 10) }
        val link = sampleLink(
            recordingId = "alwan-405",
            durationMs = 75_814L,
            mediaCoverage = "publisher_reading_with_verified_excerpt",
            localStartMs = 37_000L,
            localEndMs = 57_000L,
            timed = true,
            bookLanguage = "ar",
            audioLanguage = "ar",
        )
        val windows = listOf(
            VerifiedAudioWindow("alwan-405", "timed_link", 37_000L, 57_000L, "verified_passage", 15001L, 15004L, 0, 9, 1.0),
        )

        val timeline = ChapterAudioTextSyncEngine.buildTimeline(
            texts = texts,
            audioLink = link,
            durationMs = 75_814L,
            verifiedWindows = windows,
        )

        assertFalse(timeline.isSlicedEpisode)
        assertEquals(37_000L, timeline.chapterStartMs)
        assertNull("Should not highlight text during 0..35s intro music", timeline.activeParagraphIndexAt(10_000L))
        assertEquals(1, timeline.activeParagraphIndexAt(38_000L))
        assertEquals(4, timeline.activeParagraphIndexAt(55_000L))
    }

    @Test
    fun countsArabicWordsWithoutSplittingDiacritics() {
        assertEquals(4, ChapterAudioTextSyncEngine.countWords("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"))
        assertEquals(3, ChapterAudioTextSyncEngine.countWords("الرِّياضَةُ، هوَ الصَّبْرُ."))
    }
}
