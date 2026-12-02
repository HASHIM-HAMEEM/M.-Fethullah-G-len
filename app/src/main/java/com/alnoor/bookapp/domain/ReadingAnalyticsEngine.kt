package com.alnoor.bookapp.domain

import com.alnoor.bookapp.domain.model.BookReadingTime
import com.alnoor.bookapp.domain.model.DailyReadingStat
import com.alnoor.bookapp.domain.model.ReadingAnalyticsSummary
import java.util.Calendar
import java.util.Locale

/**
 * Pure-Kotlin deterministic reading-time & daily-goal analytics calculator.
 * Compatible with Android minSdk 24 (uses Calendar instead of java.time).
 */
object ReadingAnalyticsEngine {

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return formatDateKey(cal)
    }

    fun formatDateKey(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun parseDateKey(dateKey: String): Calendar? {
        val parts = dateKey.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
        }
    }

    private fun shiftDays(baseKey: String, deltaDays: Int): Pair<String, Int> {
        val cal = parseDateKey(baseKey) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatDateKey(cal) to cal.get(Calendar.DAY_OF_WEEK)
    }

    fun computeSummary(
        secondsByDate: Map<String, Int>,
        secondsByBook: Map<Int, Int>,
        dailyGoalMinutes: Int,
        todayKey: String = todayDateKey(),
    ): ReadingAnalyticsSummary {
        val safeGoalMin = dailyGoalMinutes.coerceIn(5, 180)
        val goalSeconds = safeGoalMin * 60

        val todaySeconds = (secondsByDate[todayKey] ?: 0).coerceAtLeast(0)
        val progress = (todaySeconds.toFloat() / goalSeconds.toFloat()).coerceIn(0f, 1f)
        val goalReachedToday = todaySeconds >= goalSeconds

        // Last 7 contiguous calendar days ending at todayKey
        val last7 = (-6..0).map { offset ->
            val (key, dow) = shiftDays(todayKey, offset)
            DailyReadingStat(
                dateKey = key,
                dayOfWeek = dow,
                totalSeconds = (secondsByDate[key] ?: 0).coerceAtLeast(0),
            )
        }

        // Current streak: consecutive days meeting daily goal ending today, OR ending yesterday if today isn't done yet
        var currentStreak = 0
        var checkOffset = if (goalReachedToday) 0 else -1
        while (true) {
            val (key, _) = shiftDays(todayKey, checkOffset)
            val secs = secondsByDate[key] ?: 0
            if (secs >= goalSeconds) {
                currentStreak++
                checkOffset--
            } else {
                break
            }
        }

        // Longest historical streak across all dates meeting the daily goal
        val qualifyingDates = secondsByDate
            .filterValues { it >= goalSeconds }
            .keys
            .sorted()

        var longestStreak = 0
        var running = 0
        var prevKey: String? = null
        for (dateKey in qualifyingDates) {
            if (prevKey != null) {
                val (expectedNext, _) = shiftDays(prevKey, 1)
                running = if (expectedNext == dateKey) running + 1 else 1
            } else {
                running = 1
            }
            if (running > longestStreak) longestStreak = running
            prevKey = dateKey
        }
        if (currentStreak > longestStreak) longestStreak = currentStreak

        val totalAllTime = secondsByDate.values.sumOf { it.coerceAtLeast(0) }
        val activeDays = secondsByDate.values.count { it > 0 }
        val topBooks = secondsByBook
            .filterValues { it > 0 }
            .entries
            .sortedByDescending { it.value }
            .map { BookReadingTime(bookId = it.key, totalSeconds = it.value) }

        return ReadingAnalyticsSummary(
            todaySeconds = todaySeconds,
            dailyGoalMinutes = safeGoalMin,
            dailyGoalProgress = progress,
            goalReachedToday = goalReachedToday,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            totalSecondsAllTime = totalAllTime,
            totalActiveDays = activeDays,
            last7Days = last7,
            topBooksByTime = topBooks,
        )
    }

    fun formatDuration(totalSeconds: Int, isEnglish: Boolean): String {
        val safe = totalSeconds.coerceAtLeast(0)
        if (safe == 0) return if (isEnglish) "0m" else "0 د"
        if (safe < 60) return if (isEnglish) "${safe}s" else "$safe ث"
        val totalMinutes = safe / 60
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (isEnglish) {
            when {
                hours == 0 -> "${mins}m"
                mins == 0 -> "${hours}h"
                else -> "${hours}h ${mins}m"
            }
        } else {
            when {
                hours == 0 -> "$mins د"
                mins == 0 -> "$hours س"
                else -> "$hours س $mins د"
            }
        }
    }

    fun shortWeekday(dayOfWeek: Int, isEnglish: Boolean): String = if (isEnglish) {
        when (dayOfWeek) {
            Calendar.SUNDAY -> "Sun"
            Calendar.MONDAY -> "Mon"
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            Calendar.SATURDAY -> "Sat"
            else -> ""
        }
    } else {
        when (dayOfWeek) {
            Calendar.SUNDAY -> "أحد"
            Calendar.MONDAY -> "إثن"
            Calendar.TUESDAY -> "ثلا"
            Calendar.WEDNESDAY -> "أرب"
            Calendar.THURSDAY -> "خمي"
            Calendar.FRIDAY -> "جمع"
            Calendar.SATURDAY -> "سبت"
            else -> ""
        }
    }
}
