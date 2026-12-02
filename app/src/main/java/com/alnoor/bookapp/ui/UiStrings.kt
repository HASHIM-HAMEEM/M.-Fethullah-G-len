package com.alnoor.bookapp.ui

import androidx.compose.runtime.Immutable
import com.alnoor.bookapp.domain.model.AppLanguage
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.ReaderFontStyle
import com.alnoor.bookapp.domain.model.ReaderTextAlign
import com.alnoor.bookapp.domain.model.ReaderTheme
import com.alnoor.bookapp.domain.model.ReadingMode

@Immutable
data class UiStrings(
    val isEnglish: Boolean,
    val libraryTitle: String,
    val authorDisplay: String,
    val continueReading: String,
    val startReading: String,
    val searchPlaceholder: String,
    val allBooks: String,
    val currentBookOnly: String,
    val libraryNav: String,
    val books: String,
    val chapters: String,
    val parts: String,
    val saved: String,
    val settings: String,
    val language: String,
    val bookmarks: String,
    val highlights: String,
    val all: String,
    val availableFilter: String,
    val availableOffline: String,
    val comingSoon: String,
    val comingSoonMessage: String,
    val openChapters: String,
    val noResults: String,
    val noBookmarks: String,
    val noHighlights: String,
    val previous: String,
    val nextChapter: String,
    val next: String,
    val bookmark: String,
    val bookmarked: String,
    val copy: String,
    val share: String,
    val highlight: String,
    val notePlaceholder: String,
    val save: String,
    val delete: String,
    val theme: String,
    val readingMode: String,
    val font: String,
    val fontSize: String,
    val lineSpacing: String,
    val alignment: String,
    val keepScreenOn: String,
    val keepScreenOnDesc: String,
    val previewLabel: String,
    val sectionGeneral: String,
    val sectionAppearance: String,
    val sectionReading: String,
    val sectionDisplay: String,
    val readingInsights: String,
    val dailyGoal: String,
    val todayLabel: String,
    val goalReached: String,
    val streakLabel: String,
    val totalTimeLabel: String,
    val chaptersDoneLabel: String,
    val last7DaysLabel: String,
    val timeByBookLabel: String,
    val noReadingActivityYet: String,
    val findInChapter: String,
    val listenAudio: String,
    val listenFromHere: String,
    val audioUnavailable: String,
    val aboutAuthor: String,
    val biographyShort: String,
    val volLabel: (Int) -> String,
    val libraryCountLabel: (Int, Int) -> String,
    val bookStatsLabel: (Int, Int, Int) -> String,
    val resultsLabel: (Int) -> String,
    val chapterProgressLabel: (Int, Int) -> String,
    val durationLabel: (Int) -> String,
    val themeLabel: (ReaderTheme) -> String,
    val modeLabel: (ReadingMode) -> String,
    val fontLabel: (ReaderFontStyle) -> String,
    val alignLabel: (ReaderTextAlign) -> String,
    val colorLabel: (HighlightColor) -> String,
)

private val EnglishStrings = UiStrings(
    isEnglish = true,
    libraryTitle = "Gülen Library",
    authorDisplay = "M. Fethullah Gülen",
    continueReading = "Continue Reading",
    startReading = "Start Reading",
    searchPlaceholder = "Search across books...",
    allBooks = "All Books",
    currentBookOnly = "This Book",
    libraryNav = "Library",
    books = "Books",
    chapters = "Chapters",
    parts = "Parts",
    saved = "Saved",
    settings = "Settings",
    language = "Language",
    bookmarks = "Bookmarks",
    highlights = "Highlights",
    all = "All",
    availableFilter = "Ready",
    availableOffline = "Offline",
    comingSoon = "Coming Soon",
    comingSoonMessage = "This title from Gulenarabic.com is organized in your library and will unlock offline as soon as its .docx or .txt manuscript is added.",
    openChapters = "Chapters",
    noResults = "No matches found",
    noBookmarks = "No bookmarks yet",
    noHighlights = "No highlights yet",
    previous = "Previous",
    nextChapter = "Next Chapter",
    next = "Next",
    bookmark = "Bookmark",
    bookmarked = "Saved",
    copy = "Copy",
    share = "Share",
    highlight = "Highlight",
    notePlaceholder = "Add a note...",
    save = "Save",
    delete = "Remove",
    theme = "Theme",
    readingMode = "Reading Mode",
    font = "Reading Font",
    fontSize = "Text Size",
    lineSpacing = "Line Spacing",
    alignment = "Arabic Alignment",
    keepScreenOn = "Keep screen awake",
    keepScreenOnDesc = "Prevent screen dimming while reading",
    previewLabel = "Live Preview",
    sectionGeneral = "GENERAL",
    sectionAppearance = "APPEARANCE",
    sectionReading = "TYPOGRAPHY & READING",
    sectionDisplay = "DISPLAY",
    readingInsights = "Reading Insights",
    dailyGoal = "DAILY READING GOAL",
    todayLabel = "TODAY",
    goalReached = "Goal Met",
    streakLabel = "Streak",
    totalTimeLabel = "Total Read",
    chaptersDoneLabel = "Completed",
    last7DaysLabel = "Last 7 Days",
    timeByBookLabel = "TIME BY BOOK",
    noReadingActivityYet = "Start reading any book to see your daily progress and reading history here.",
    findInChapter = "Find in book…",
    listenAudio = "Listen",
    listenFromHere = "Listen from here",
    audioUnavailable = "Arabic voice engine unavailable on this device",
    aboutAuthor = "About the Author",
    biographyShort = "Biography",
    volLabel = { v -> "Vol. $v" },
    libraryCountLabel = { total, avail -> "$total books · $avail ready offline" },
    bookStatsLabel = { parts, chapters, mins ->
        val dur = if (mins < 60) "${mins}m" else "${mins / 60}h"
        if (parts > 1) "$parts parts · $chapters ch · $dur" else "$chapters chapters · $dur"
    },
    resultsLabel = { n -> if (n == 1) "1 result" else "$n results" },
    chapterProgressLabel = { done, total -> "$done of $total chapters" },
    durationLabel = { mins ->
        val safe = mins.coerceAtLeast(1)
        when {
            safe < 60 -> "$safe min"
            safe % 60 == 0 -> "${safe / 60} hr"
            else -> "${safe / 60}h ${safe % 60}m"
        }
    },
    themeLabel = { t ->
        when (t) {
            ReaderTheme.SOFT_WHITE -> "Soft White"
            ReaderTheme.FULL_DARK -> "Full Dark"
        }
    },
    modeLabel = { m ->
        when (m) {
            ReadingMode.SCROLL -> "Scroll"
            ReadingMode.PAGED -> "Pages"
        }
    },
    fontLabel = { f ->
        when (f) {
            ReaderFontStyle.NASKH -> "Naskh"
            ReaderFontStyle.MODERN -> "Modern"
            ReaderFontStyle.AMIRI -> "Amiri"
        }
    },
    alignLabel = { a ->
        when (a) {
            ReaderTextAlign.START -> "Right (RTL)"
            ReaderTextAlign.JUSTIFY -> "Justified"
        }
    },
    colorLabel = { c ->
        when (c) {
            HighlightColor.GOLD -> "Gold"
            HighlightColor.SAGE -> "Green"
            HighlightColor.SKY -> "Blue"
            HighlightColor.ROSE -> "Rose"
        }
    },
)

private val ArabicStrings = UiStrings(
    isEnglish = false,
    libraryTitle = "مكتبة كولن",
    authorDisplay = "محمد فتح الله كولن",
    continueReading = "متابعة القراءة",
    startReading = "ابدأ القراءة",
    searchPlaceholder = "ابحث في جميع الكتب...",
    allBooks = "جميع الكتب",
    currentBookOnly = "هذا الكتاب",
    libraryNav = "المكتبة",
    books = "الكتب",
    chapters = "الفهرس",
    parts = "الأقسام",
    saved = "المحفوظات",
    settings = "الإعدادات",
    language = "اللغة",
    bookmarks = "الإشارات",
    highlights = "التظليلات",
    all = "الكل",
    availableFilter = "متاح",
    availableOffline = "متاح",
    comingSoon = "قريباً",
    comingSoonMessage = "هذا الكتاب مدرج ضمن مكتبة مؤلفات الأستاذ من موقع gulenarabic.com وسيتاح للقراءة فور إضافة ملفه النصي.",
    openChapters = "الفهرس",
    noResults = "لا نتائج",
    noBookmarks = "لا توجد إشارات",
    noHighlights = "لا توجد تظليلات",
    previous = "السابق",
    nextChapter = "الفصل التالي",
    next = "التالي",
    bookmark = "إشارة",
    bookmarked = "محفوظة",
    copy = "نسخ",
    share = "مشاركة",
    highlight = "تظليل",
    notePlaceholder = "أضف ملاحظة...",
    save = "حفظ",
    delete = "حذف",
    theme = "المظهر",
    readingMode = "وضع القراءة",
    font = "خط القراءة",
    fontSize = "حجم الخط",
    lineSpacing = "تباعد الأسطر",
    alignment = "محاذاة النص",
    keepScreenOn = "منع قفل الشاشة",
    keepScreenOnDesc = "إبقاء الشاشة مضاءة أثناء القراءة",
    previewLabel = "معاينة مباشرة",
    sectionGeneral = "عام",
    sectionAppearance = "المظهر",
    sectionReading = "الخط والقراءة",
    sectionDisplay = "الشاشة",
    readingInsights = "إحصائيات القراءة",
    dailyGoal = "الهدف اليومي للقراءة",
    todayLabel = "اليوم",
    goalReached = "تم الهدف",
    streakLabel = "السلسلة",
    totalTimeLabel = "إجمالي القراءة",
    chaptersDoneLabel = "المكتملة",
    last7DaysLabel = "آخر 7 أيام",
    timeByBookLabel = "الوقت حسب الكتاب",
    noReadingActivityYet = "ابدأ بقراءة أي كتاب لتظهر هنا إحصائيات وقت القراءة والهدف اليومي.",
    findInChapter = "ابحث في هذا الكتاب…",
    listenAudio = "استماع",
    listenFromHere = "استمع من هنا",
    audioUnavailable = "محرك الصوت العربي غير متوفر على هذا الجهاز",
    aboutAuthor = "عن المؤلف",
    biographyShort = "السيرة الذاتية",
    volLabel = { v -> "الجزء $v" },
    libraryCountLabel = { total, avail -> "$total كتاباً · $avail متاح للقراءة" },
    bookStatsLabel = { parts, chapters, mins ->
        val dur = if (mins < 60) "$mins د" else "${mins / 60} س"
        if (parts > 1) "$parts أقسام · $chapters فصلاً · $dur" else "$chapters فصلاً · $dur"
    },
    resultsLabel = { n -> "$n نتيجة" },
    chapterProgressLabel = { done, total -> "$done من $total فصلاً" },
    durationLabel = { mins ->
        val safe = mins.coerceAtLeast(1)
        when {
            safe < 60 -> "$safe د"
            safe % 60 == 0 -> "${safe / 60} س"
            else -> "${safe / 60} س ${safe % 60} د"
        }
    },
    themeLabel = { it.labelAr },
    modeLabel = { it.labelAr },
    fontLabel = { it.labelAr },
    alignLabel = { it.labelAr },
    colorLabel = { it.labelAr },
)

fun stringsFor(language: AppLanguage): UiStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.ARABIC -> ArabicStrings
}
