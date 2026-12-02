# Gülen Library (مكتبة كولن)

An offline-first native Android library and editorial reader for the complete Arabic works of **M. Fethullah Gülen** (sourced from [gulenarabic.com](https://gulenarabic.com)), built with **Kotlin**, **Jetpack Compose**, and **SQLite**.

---

## Highlights & Metrics

| Metric | Value |
| :--- | :--- |
| **Offline Library** | 28 complete Arabic books (33 catalog entries with custom copperplate covers) |
| **Corpus Scale** | 1,192 chapters · 29,099 paragraphs · 8,653,749 text characters |
| **Release APK Size** | **12.02 MB** (`app-release.apk`, R8 minified + resource-shrunk + lossless DB compaction) |
| **Min / Target SDK** | Android 7.0 (`minSdk 24`) / Android 15 (`targetSdk 35`) |
| **Automated Tests** | 24 / 24 JVM unit tests passing |
| **Languages & Layout** | Full Bilingual **English (LTR)** & **Arabic (RTL)** with Light & Dark themes |

---

## Core Features

### 1. Strict Single-Book Reader (`Pages` & `Scroll` Modes)
- **Pages Mode (`ChapterPerPageReader`):** Each swipeable page contains **one complete chapter** with all of its headings and paragraphs vertically scrollable inside that single page (never splitting a chapter into fragmented micro-pages and never swiping into a different book).
- **Scroll Mode (`ContinuousFullBookScrollReader`):** Flows all chapters of the opened book in a single uninterrupted vertical scroll.
- Switch seamlessly between `Scroll` and `Pages` in Reader Settings or App Settings (`AppearanceScreen`).
- Typography controls for font family (4 bundled Arabic/Latin families), text size, line spacing, and reading theme.

### 2. Synchronized Offline Arabic Audio Reader
- Powered by a pluggable `ChapterAudioEngine` backed by on-device Android TTS (`ChapterAudioController`) with automatic selection of the highest-quality local offline Arabic voice.
- **Live word-by-word highlighting** synchronized with speech (`onRangeStart` on API 26+).
- **Exact-word resume** when changing playback speed (`0.8×` – `1.5×`) or pausing/resuming — never restarts the sentence from the beginning.
- Floating monochrome audio control dock with play/pause, speed cycling, and chapter auto-advance.

### 3. Fast Diacritic-Insensitive Global & In-Book Search
- **Full-Library Search (`SearchScreen`):** Universal multi-token, diacritic-insensitive Arabic search across all 29,099 paragraphs with exact-phrase prioritization and optional single-book scoping (`< 100 ms` on device, compatible with 100% of stock Android SQLite builds without requiring `fts5`).
- **In-Book Search (`ReaderScreen`):** Instant search across every chapter of the currently opened book with `1/N` match counter, Up/Down jump navigation, dual text highlights, and `BackHandler` dismissal.
- **Deep Jump:** Tapping any search result opens the book directly at the exact matching paragraph with a visual highlight pulse.

### 4. Reading Time Analytics & Daily Goal
- Lifecycle-aware active reading timer persisted to SQLite v3 (`daily_reading_sessions`).
- Compact **Daily Goal ring** pill in the Home masthead.
- Dedicated **Reading Insights (`ReadingStatsScreen`)** featuring an animated daily progress ring, customizable daily goal presets, streak tracking with proper EN/AR singular/dual/plural grammar, an RTL-aware 7-day reading bar chart, and per-book time breakdown.

### 5. Bookmarks, Highlights, Notes & Quote Cards
- Bookmark chapters, highlight passages in multiple colors, and attach study notes directly from the reader with confirmation toasts.
- **Saved Library (`LibraryScreen`):** Filter by All, Bookmarks, Highlights, or **Notes**, edit highlight colors and notes inline via a dedicated bottom sheet, or jump straight back to any saved passage.
- Export styled editorial quote cards via `QuoteCardSharer`.

### 6. Author Biography Monograph
- Dedicated bilingual **About the Author / عن المؤلف** page (`AuthorBiographyScreen`) accessible from the Home masthead, Sidebar header, and Settings.
- Includes narrative biographical sections, a chronological `1941–2024` milestone timeline, library statistics, and a tappable Essential Works cover shelf.

---

## Architecture & Project Structure

```text
BookApp/
├── app/
│   ├── build.gradle.kts                         # R8 minification, resource shrinking, ar/en locale filter
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml              # Includes Android 11+ TTS_SERVICE <queries>
│       │   ├── assets/databases/book.db         # Losslessly compacted read-only SQLite library (33.2 MB raw)
│       │   └── java/com/alnoor/bookapp/
│       │       ├── audio/                       # ChapterAudioController (offline Arabic TTS + word sync)
│       │       ├── data/                        # BookDatabaseHelper (v4), UserDatabaseHelper (v3), BookRepository, ReaderSettingsStore
│       │       ├── domain/                      # ArabicNormalizer, AudioTextChunker, BookStreamBuilder, InChapterSearchEngine, PaginationEngine, ReadingAnalyticsEngine
│       │       └── ui/
│       │           ├── BookViewModel.kt         # Unidirectional state flows & reading session tracking
│       │           ├── UiStrings.kt             # Complete bilingual EN / AR localization
│       │           ├── components/              # BookIcons, QafBookCover, QafFloatingDock, QafSidebarDrawer, QuoteCardSharer, EditorialOrnaments
│       │           ├── screens/                 # HomeScreen, ReaderScreen, SearchScreen, LibraryScreen, IndexScreen, ReadingStatsScreen, AuthorBiographyScreen, AppearanceScreen
│       │           └── theme/                   # AlNoorTheme (monochrome editorial palette & typography)
│       └── test/java/com/alnoor/bookapp/domain/ # 24 JVM unit tests
├── books/                                       # Source manifest and harvested Arabic book payloads
└── scripts/                                     # Python corpus harvesting, SQLite build, and copperplate cover scripts
```

---

## Building & Testing

### Prerequisites
- JDK 17
- Android SDK (API 35)

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

### Build Lean Release APK
```bash
./gradlew clean testDebugUnitTest assembleRelease
```
The release APK is generated at:
```text
app/build/outputs/apk/release/app-release.apk
```

### Install on a Connected Android Device
```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

---

## Release Size Optimization Notes

The release APK is kept lean at **12.02 MB** with zero loss of books, covers, fonts, or functionality:
1. **Lossless SQLite Compaction:** Dropped the unused FTS5 shadow table (`paragraphs_fts`), added a composite `idx_paragraphs_book_chapter_order(book_id, chapter_id, order_in_chapter)` index, and ran `PRAGMA page_size = 16384; VACUUM; ANALYZE;` — shrinking `book.db` from `44.06 MB` to `33.20 MB` raw (`8.22 MB` compressed in APK).
2. **R8 Minification & Resource Shrinking:** Enabled `isMinifyEnabled = true` and `isShrinkResources = true` for release builds.
3. **Locale & Packaging Hygiene:** Restricted Android resources to `ar` and `en` (`localeFilters`) and excluded unnecessary Kotlin/license packaging metadata.
