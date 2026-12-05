package com.alnoor.bookapp.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class LibraryMeta(
    val authorAr: String = "محمد فتح الله كولن",
    val authorEn: String = "M. Fethullah Gülen",
    val sourceSite: String = "https://gulenarabic.com",
    val totalBooks: Int = 0,
    val availableBooks: Int = 0,
    val totalWords: Int = 0,
)

@Immutable
data class BookCategory(
    val id: Int,
    val slug: String,
    val sortOrder: Int,
    val titleAr: String,
    val titleEn: String,
)

@Immutable
data class BookSummary(
    val id: Int,
    val slug: String,
    val categoryId: Int,
    val seriesSlug: String,
    val seriesTitleAr: String,
    val seriesTitleEn: String,
    val volumeNumber: Int,
    val sortOrder: Int,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val authorAr: String,
    val authorEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val isAvailable: Boolean,
    val totalParts: Int,
    val totalChapters: Int,
    val totalParagraphs: Int,
    val totalWords: Int,
    val totalReadingMinutes: Int,
)

@Immutable
data class Part(
    val id: Int,
    val bookId: Int,
    val sortOrder: Int,
    val label: String,
    val title: String,
)

@Immutable
data class Chapter(
    val id: Int,
    val bookId: Int,
    val partId: Int,
    val sortOrder: Int,
    val title: String,
    val wordCount: Int,
    val readingMinutes: Int,
    val paragraphCount: Int,
    val firstParagraphId: Int,
)

@Immutable
data class PartWithChapters(
    val part: Part,
    val chapters: List<Chapter>,
)

enum class BlockType(val dbValue: String) {
    BODY("body"),
    SUBHEADING("subheading"),
    QURAN("quran"),
    DIVIDER("divider"),
    SIGNATURE("signature");

    companion object {
        fun fromDb(value: String): BlockType =
            entries.firstOrNull { it.dbValue == value } ?: BODY
    }
}

@Immutable
data class Paragraph(
    val id: Int,
    val bookId: Int = 1,
    val chapterId: Int,
    val orderInChapter: Int,
    val blockType: BlockType,
    val text: String,
    val wordCount: Int,
)

@Immutable
data class SearchHit(
    val paragraphId: Int,
    val bookId: Int,
    val bookTitleAr: String,
    val chapterId: Int,
    val chapterTitle: String,
    val partLabel: String,
    val orderInChapter: Int,
    val text: String,
    val matchRanges: List<IntRange>,
)

enum class HighlightColor(val key: String, val labelAr: String) {
    GOLD("gold", "ذهبي"),
    SAGE("sage", "زمردي"),
    SKY("sky", "سماوي"),
    ROSE("rose", "وردي");

    companion object {
        fun fromKey(key: String): HighlightColor =
            entries.firstOrNull { it.key == key } ?: GOLD
    }
}

@Immutable
data class Highlight(
    val id: Long,
    val bookId: Int,
    val bookTitle: String,
    val paragraphId: Int,
    val chapterId: Int,
    val chapterTitle: String,
    val excerpt: String,
    val color: HighlightColor,
    val note: String,
    val createdAt: Long,
)

@Immutable
data class Bookmark(
    val id: Long,
    val bookId: Int,
    val bookTitle: String,
    val paragraphId: Int,
    val chapterId: Int,
    val chapterTitle: String,
    val excerpt: String,
    val createdAt: Long,
)

@Immutable
data class ReadingProgress(
    val bookId: Int = 1,
    val chapterId: Int = 1,
    val paragraphId: Int = 1,
    val paragraphOrder: Int = 0,
    val chapterProgressFraction: Float = 0f,
    val completedChapterIds: Set<Int> = emptySet(),
    val updatedAt: Long = 0L,
)

enum class ReaderTheme(val key: String, val labelAr: String) {
    SOFT_WHITE("soft_white", "أبيض هادئ"),
    FULL_DARK("full_dark", "داكن كامل");

    companion object {
        fun fromKey(key: String): ReaderTheme = when (key) {
            "full_dark", "dark", "amoled" -> FULL_DARK
            else -> SOFT_WHITE
        }
    }
}

enum class ReadingMode(val key: String, val labelAr: String) {
    SCROLL("scroll", "تمرير عمودي"),
    PAGED("paged", "تصفح صفحات");

    companion object {
        fun fromKey(key: String): ReadingMode =
            entries.firstOrNull { it.key == key } ?: SCROLL
    }
}

enum class ReaderFontStyle(val key: String, val labelAr: String) {
    NASKH("naskh", "نسخ"),
    MODERN("modern", "عصري"),
    AMIRI("amiri", "أميري");

    companion object {
        fun fromKey(key: String): ReaderFontStyle = when (key) {
            "modern", "sans" -> MODERN
            "amiri", "serif" -> AMIRI
            else -> NASKH
        }
    }
}

enum class ReaderTextAlign(val key: String, val labelAr: String) {
    START("start", "محاذاة يمين"),
    JUSTIFY("justify", "ضبط السطور");

    companion object {
        fun fromKey(key: String): ReaderTextAlign =
            entries.firstOrNull { it.key == key } ?: START
    }
}

enum class AppLanguage(val key: String, val label: String) {
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية");

    companion object {
        fun fromKey(key: String): AppLanguage =
            entries.firstOrNull { it.key == key } ?: ENGLISH
    }
}

@Immutable
data class ReaderSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val theme: ReaderTheme = ReaderTheme.SOFT_WHITE,
    val readingMode: ReadingMode = ReadingMode.SCROLL,
    val fontSizeSp: Float = 19f,
    val lineHeightMultiplier: Float = 1.85f,
    val fontStyle: ReaderFontStyle = ReaderFontStyle.NASKH,
    val textAlign: ReaderTextAlign = ReaderTextAlign.START,
    val keepScreenOn: Boolean = true,
    val dailyGoalMinutes: Int = 15,
    val audioSpeed: Float = 1.0f,
    val hasCompletedOnboarding: Boolean = false,
)

@Immutable
data class DailyReadingStat(
    val dateKey: String,        // yyyy-MM-dd
    val dayOfWeek: Int,         // Calendar.SUNDAY (1) .. Calendar.SATURDAY (7)
    val totalSeconds: Int,
)

@Immutable
data class BookReadingTime(
    val bookId: Int,
    val totalSeconds: Int,
)

@Immutable
data class ReadingAnalyticsSummary(
    val todaySeconds: Int = 0,
    val dailyGoalMinutes: Int = 15,
    val dailyGoalProgress: Float = 0f,
    val goalReachedToday: Boolean = false,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val totalSecondsAllTime: Int = 0,
    val totalActiveDays: Int = 0,
    val last7Days: List<DailyReadingStat> = emptyList(),
    val topBooksByTime: List<BookReadingTime> = emptyList(),
)
