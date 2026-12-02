package com.alnoor.bookapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReadingAnalyticsEngineTest {

    @Test
    fun computeSummary_calculatesTodayProgressGoalReachedAndActiveStreak() {
        val secondsByDate = mapOf(
            "2026-04-08" to 900,  // 15m -> met
            "2026-04-09" to 1200, // 20m -> met
            "2026-04-10" to 950,  // 15m50s -> met (today)
        )
        val secondsByBook = mapOf(1 to 2100, 4 to 950)

        val summary = ReadingAnalyticsEngine.computeSummary(
            secondsByDate = secondsByDate,
            secondsByBook = secondsByBook,
            dailyGoalMinutes = 15,
            todayKey = "2026-04-10",
        )

        assertEquals(950, summary.todaySeconds)
        assertEquals(15, summary.dailyGoalMinutes)
        assertEquals(1.0f, summary.dailyGoalProgress, 0.0001f)
        assertTrue(summary.goalReachedToday)
        assertEquals(3, summary.currentStreakDays)
        assertEquals(3, summary.longestStreakDays)
        assertEquals(3050, summary.totalSecondsAllTime)
        assertEquals(3, summary.totalActiveDays)
        assertEquals(7, summary.last7Days.size)
        assertEquals("2026-04-04", summary.last7Days.first().dateKey)
        assertEquals("2026-04-10", summary.last7Days.last().dateKey)
        assertEquals(listOf(1, 4), summary.topBooksByTime.map { it.bookId })
    }

    @Test
    fun computeSummary_preservesStreakFromYesterdayWhenTodayNotFinishedYet() {
        val secondsByDate = mapOf(
            "2026-04-08" to 1000,
            "2026-04-09" to 900,
            "2026-04-10" to 300, // only 5m today, goal is 15m
        )

        val summary = ReadingAnalyticsEngine.computeSummary(
            secondsByDate = secondsByDate,
            secondsByBook = emptyMap(),
            dailyGoalMinutes = 15,
            todayKey = "2026-04-10",
        )

        assertFalse(summary.goalReachedToday)
        assertEquals(300f / 900f, summary.dailyGoalProgress, 0.001f)
        assertEquals(2, summary.currentStreakDays)
        assertEquals(2, summary.longestStreakDays)
    }

    @Test
    fun computeSummary_resetsCurrentStreakAcrossMissedDayAndTracksHistoricalLongest() {
        val secondsByDate = mapOf(
            // Earlier 4-day historical streak spanning a month boundary
            "2026-02-27" to 900,
            "2026-02-28" to 900,
            "2026-03-01" to 900,
            "2026-03-02" to 900,
            // Gap until 2 days ago (yesterday missed -> current streak = 0)
            "2026-04-08" to 1200,
        )

        val summary = ReadingAnalyticsEngine.computeSummary(
            secondsByDate = secondsByDate,
            secondsByBook = emptyMap(),
            dailyGoalMinutes = 15,
            todayKey = "2026-04-10",
        )

        assertEquals(0, summary.currentStreakDays)
        assertEquals(4, summary.longestStreakDays)
        assertEquals(5, summary.totalActiveDays)
    }

    @Test
    fun computeSummary_handlesYearBoundaryInLast7DaysAndEmptyHistory() {
        val summary = ReadingAnalyticsEngine.computeSummary(
            secondsByDate = mapOf("2025-12-31" to 600, "2026-01-01" to 900),
            secondsByBook = mapOf(2 to 1500),
            dailyGoalMinutes = 15,
            todayKey = "2026-01-02",
        )

        assertEquals(7, summary.last7Days.size)
        assertEquals("2025-12-27", summary.last7Days.first().dateKey)
        assertEquals("2026-01-02", summary.last7Days.last().dateKey)
        assertEquals(600, summary.last7Days[4].totalSeconds)
        assertEquals(900, summary.last7Days[5].totalSeconds)
        assertEquals(0, summary.last7Days[6].totalSeconds)
        assertEquals(1, summary.currentStreakDays)
    }

    @Test
    fun formatDuration_formatsSecondsMinutesAndHoursInEnAndAr() {
        assertEquals("0m", ReadingAnalyticsEngine.formatDuration(0, isEnglish = true))
        assertEquals("0 د", ReadingAnalyticsEngine.formatDuration(0, isEnglish = false))
        assertEquals("45s", ReadingAnalyticsEngine.formatDuration(45, isEnglish = true))
        assertEquals("45 ث", ReadingAnalyticsEngine.formatDuration(45, isEnglish = false))
        assertEquals("15m", ReadingAnalyticsEngine.formatDuration(900, isEnglish = true))
        assertEquals("15 د", ReadingAnalyticsEngine.formatDuration(900, isEnglish = false))
        assertEquals("1h", ReadingAnalyticsEngine.formatDuration(3600, isEnglish = true))
        assertEquals("1 س", ReadingAnalyticsEngine.formatDuration(3600, isEnglish = false))
        assertEquals("1h 25m", ReadingAnalyticsEngine.formatDuration(5100, isEnglish = true))
        assertEquals("1 س 25 د", ReadingAnalyticsEngine.formatDuration(5100, isEnglish = false))
    }

    @Test
    fun shortWeekday_returnsLocalizedLabelsForAllSevenDays() {
        assertEquals("Sun", ReadingAnalyticsEngine.shortWeekday(Calendar.SUNDAY, isEnglish = true))
        assertEquals("Fri", ReadingAnalyticsEngine.shortWeekday(Calendar.FRIDAY, isEnglish = true))
        assertEquals("جمع", ReadingAnalyticsEngine.shortWeekday(Calendar.FRIDAY, isEnglish = false))
        assertEquals("أحد", ReadingAnalyticsEngine.shortWeekday(Calendar.SUNDAY, isEnglish = false))
    }
}
