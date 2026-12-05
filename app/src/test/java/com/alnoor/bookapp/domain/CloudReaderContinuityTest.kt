package com.alnoor.bookapp.domain

import com.alnoor.bookapp.domain.model.CLOUD_STATS_BOOK_ID_OFFSET
import com.alnoor.bookapp.domain.model.CloudReadingProgress
import com.alnoor.bookapp.domain.model.OfflineBookDownloadProgress
import com.alnoor.bookapp.domain.model.cloudEditionIdFromStatsBookId
import com.alnoor.bookapp.domain.model.cloudStatsBookId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudReaderContinuityTest {

    @Test
    fun cloudStatsBookId_neverCollidesWithLocalBookIds() {
        val localBookId = 12
        val cloudBookId = cloudStatsBookId(12L)
        assertTrue(cloudBookId >= CLOUD_STATS_BOOK_ID_OFFSET)
        assertNull(cloudEditionIdFromStatsBookId(localBookId))
        assertEquals(12L, cloudEditionIdFromStatsBookId(cloudBookId))
    }

    @Test
    fun cloudReadingProgress_computesOverallFractionFromPositionAndCompletions() {
        val midBook = CloudReadingProgress(
            editionId = 42L,
            editionTitle = "Çağ ve Nesil 1",
            editionLanguage = "tr",
            coverUrl = null,
            sectionId = 100L,
            sectionPosition = 5,
            sectionTitle = "Ümit",
            totalSections = 10,
            textPosition = 12,
            chapterProgressFraction = 0.5f,
            completedSectionIds = setOf(96L, 97L, 98L),
            updatedAt = 1_700_000_000_000L,
        )
        // Chapter 5 at 50% of 10 chapters -> (4 + 0.5) / 10 = 0.45
        assertEquals(0.45f, midBook.overallProgressFraction, 0.001f)

        val highCompleted = midBook.copy(
            sectionPosition = 1,
            chapterProgressFraction = 0.1f,
            completedSectionIds = setOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
        )
        // Even if revisiting chapter 1, completed 7/10 chapters preserves 70% overall progress
        assertEquals(0.70f, highCompleted.overallProgressFraction, 0.001f)
    }

    @Test
    fun offlineBookDownloadProgress_computesSafeFraction() {
        assertEquals(0f, OfflineBookDownloadProgress(editionId = 1L, downloadedChapters = 0, totalChapters = 0).fraction, 0.001f)
        assertEquals(0.5f, OfflineBookDownloadProgress(editionId = 1L, downloadedChapters = 21, totalChapters = 42).fraction, 0.001f)
        assertEquals(1f, OfflineBookDownloadProgress(editionId = 1L, downloadedChapters = 50, totalChapters = 42).fraction, 0.001f)
    }

    @Test
    fun readingAnalyticsEngine_preservesNamespacedCloudBookIds() {
        val cloudId = cloudStatsBookId(77L)
        val summary = ReadingAnalyticsEngine.computeSummary(
            secondsByDate = mapOf("2026-12-05" to 1200),
            secondsByBook = mapOf(cloudId to 900, 1 to 300),
            dailyGoalMinutes = 15,
        )
        assertEquals(1200, summary.totalSecondsAllTime)
        assertEquals(cloudId, summary.topBooksByTime.first().bookId)
        assertEquals(77L, cloudEditionIdFromStatsBookId(summary.topBooksByTime.first().bookId))
    }
}
