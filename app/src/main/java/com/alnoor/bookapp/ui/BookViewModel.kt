package com.alnoor.bookapp.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alnoor.bookapp.data.BookRepository
import com.alnoor.bookapp.data.ReaderSettingsStore
import com.alnoor.bookapp.domain.model.AppLanguage
import com.alnoor.bookapp.domain.model.BookCategory
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Bookmark
import com.alnoor.bookapp.domain.model.Chapter
import com.alnoor.bookapp.domain.model.Highlight
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.LibraryMeta
import com.alnoor.bookapp.domain.model.Paragraph
import com.alnoor.bookapp.domain.model.PartWithChapters
import com.alnoor.bookapp.domain.model.ReaderFontStyle
import com.alnoor.bookapp.domain.model.ReaderSettings
import com.alnoor.bookapp.domain.model.ReaderTextAlign
import com.alnoor.bookapp.domain.model.ReaderTheme
import com.alnoor.bookapp.domain.model.ReadingMode
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.domain.model.SearchHit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.alnoor.bookapp.domain.FullBookStream
import com.alnoor.bookapp.domain.ReadingAnalyticsEngine
import com.alnoor.bookapp.domain.model.ReadingAnalyticsSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class AppDestination {
    HOME,
    RECORDINGS,
    READER,
    CLOUD_READER,
    INDEX,
    SAVED,
    SEARCH,
    STATS,
    AUTHOR,
    SETTINGS,
}

@Immutable
data class ReaderUiState(
    val book: BookSummary? = null,
    val chapter: Chapter? = null,
    val partLabel: String = "",
    val paragraphs: List<Paragraph> = emptyList(),
    val targetChapterId: Int? = null,
    val targetParagraphId: Int? = null,
    val targetJumpNonce: Int = 0,
    val highlightedPulseParagraphId: Int? = null,
    val isLoadingChapter: Boolean = false,
    val hasPreviousChapter: Boolean = false,
    val hasNextChapter: Boolean = false,
)

@Immutable
data class SearchUiState(
    val query: String = "",
    val scopeBookId: Int? = null, // null = search across all books
    val results: List<SearchHit> = emptyList(),
    val isSearching: Boolean = false,
    val lastQueryMs: Long = 0L,
)

@Immutable
data class AppUiState(
    val isReady: Boolean = false,
    val destination: AppDestination = AppDestination.HOME,
    val libraryMeta: LibraryMeta = LibraryMeta(),
    val categories: List<BookCategory> = emptyList(),
    val books: List<BookSummary> = emptyList(),
    val activeBook: BookSummary? = null,
    val partsWithChapters: List<PartWithChapters> = emptyList(),
    val reader: ReaderUiState = ReaderUiState(),
    val search: SearchUiState = SearchUiState(),
)

class BookViewModel(
    private val repository: BookRepository,
    private val settingsStore: ReaderSettingsStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _bookStreams = MutableStateFlow<Map<Int, FullBookStream>>(emptyMap())
    val bookStreams: StateFlow<Map<Int, FullBookStream>> = _bookStreams.asStateFlow()

    val settings: StateFlow<ReaderSettings> = settingsStore.settings
    val bookmarks: StateFlow<List<Bookmark>> = repository.bookmarks
    val highlights: StateFlow<List<Highlight>> = repository.highlights
    val progressByBook: StateFlow<Map<Int, ReadingProgress>> = repository.progressByBook
    val readingSecondsByBook: StateFlow<Map<Int, Int>> = repository.readingSecondsByBook

    val readingAnalytics: StateFlow<ReadingAnalyticsSummary> = combine(
        repository.readingSecondsByDate,
        repository.readingSecondsByBook,
        settingsStore.settings,
    ) { byDate, byBook, currentSettings ->
        ReadingAnalyticsEngine.computeSummary(
            secondsByDate = byDate,
            secondsByBook = byBook,
            dailyGoalMinutes = currentSettings.dailyGoalMinutes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ReadingAnalyticsSummary(dailyGoalMinutes = settingsStore.settings.value.dailyGoalMinutes),
    )

    private var searchJob: Job? = null
    private var saveProgressJob: Job? = null

    init {
        viewModelScope.launch {
            val warmed = repository.warmUp()
            _uiState.update {
                it.copy(
                    isReady = true,
                    libraryMeta = warmed.libraryMeta,
                    categories = warmed.categories,
                    books = warmed.books,
                    activeBook = warmed.activeBook,
                    partsWithChapters = warmed.activeBookParts,
                )
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value.destination
        if (current == AppDestination.HOME) return false
        _uiState.update { it.copy(destination = AppDestination.HOME) }
        return true
    }

    fun selectBook(bookId: Int, openReader: Boolean = true, openIndex: Boolean = false) {
        val targetBook = repository.findBookById(bookId) ?: return
        if (!targetBook.isAvailable) return

        viewModelScope.launch {
            val parts = repository.loadPartsForBook(bookId)
            _uiState.update {
                it.copy(
                    activeBook = targetBook,
                    partsWithChapters = parts,
                )
            }
            when {
                openIndex -> _uiState.update { it.copy(destination = AppDestination.INDEX) }
                openReader -> continueReading(bookId)
            }
        }
    }

    fun continueReading(bookId: Int? = null) {
        val bid = bookId ?: _uiState.value.activeBook?.id ?: return
        val p = progressByBook.value[bid]
        val targetChapterId = if (p != null && p.updatedAt > 0L) p.chapterId else -1
        val targetParagraph = if (p != null && p.updatedAt > 0L) p.paragraphId else null
        openChapter(
            bookId = bid,
            chapterId = targetChapterId,
            targetParagraphId = targetParagraph,
            pulseTarget = false,
        )
    }

    private fun cacheStreamInState(stream: FullBookStream) {
        _bookStreams.update { current ->
            val updated = LinkedHashMap<Int, FullBookStream>(current)
            updated.remove(stream.book.id)
            updated[stream.book.id] = stream
            while (updated.size > 4) {
                val oldestKey = updated.keys.firstOrNull() ?: break
                if (oldestKey == _uiState.value.reader.book?.id) break
                updated.remove(oldestKey)
            }
            updated
        }
    }

    fun ensureBookStreamLoaded(bookId: Int) {
        if (_bookStreams.value.containsKey(bookId)) return
        repository.peekFullBookStream(bookId)?.let { cached ->
            cacheStreamInState(cached)
            return
        }
        viewModelScope.launch {
            val stream = repository.getFullBookStream(bookId) ?: return@launch
            cacheStreamInState(stream)
        }
    }

    /**
     * Called when the user swipes horizontally between books inside the Reader Book-Pager.
     * Switches active book seamlessly without resetting or fighting the pager scroll animation.
     */
    fun onReaderBookSwiped(bookId: Int) {
        val targetBook = repository.findBookById(bookId) ?: return
        if (!targetBook.isAvailable) return
        if (_uiState.value.reader.book?.id == bookId) return

        viewModelScope.launch {
            val stream = repository.getFullBookStream(bookId) ?: return@launch
            cacheStreamInState(stream)
            val savedProg = progressByBook.value[bookId]
            val targetChapter = savedProg?.let { stream.chapterById[it.chapterId] }
                ?: stream.chapters.firstOrNull()
            val chIdx = targetChapter?.let { tc -> stream.chapters.indexOfFirst { it.id == tc.id } } ?: 0
            val partLabel = targetChapter?.let { repository.findPartLabelForChapter(bookId, it.id) }.orEmpty()

            _uiState.update { state ->
                state.copy(
                    activeBook = targetBook,
                    partsWithChapters = stream.partsWithChapters,
                    reader = state.reader.copy(
                        book = targetBook,
                        chapter = targetChapter,
                        partLabel = partLabel,
                        paragraphs = stream.paragraphs,
                        targetChapterId = targetChapter?.id,
                        targetParagraphId = if (savedProg != null && savedProg.updatedAt > 0L) savedProg.paragraphId else null,
                        highlightedPulseParagraphId = null,
                        isLoadingChapter = false,
                        hasPreviousChapter = chIdx > 0,
                        hasNextChapter = chIdx in 0 until stream.chapters.lastIndex,
                    ),
                )
            }
        }
    }

    fun openChapter(
        bookId: Int? = null,
        chapterId: Int,
        targetParagraphId: Int? = null,
        pulseTarget: Boolean = false,
    ) {
        val targetBookId = bookId ?: _uiState.value.activeBook?.id ?: return
        val targetBook = repository.findBookById(targetBookId) ?: return
        if (!targetBook.isAvailable) return

        viewModelScope.launch {
            val alreadyCached = _bookStreams.value[targetBookId] ?: repository.peekFullBookStream(targetBookId)
            if (alreadyCached == null) {
                _uiState.update { state ->
                    state.copy(
                        destination = AppDestination.READER,
                        activeBook = targetBook,
                        reader = state.reader.copy(
                            book = targetBook,
                            isLoadingChapter = true,
                        ),
                    )
                }
            }

            val stream = alreadyCached ?: repository.getFullBookStream(targetBookId) ?: return@launch
            cacheStreamInState(stream)
            val chapters = stream.chapters
            val idx = chapters.indexOfFirst { it.id == chapterId }.let { if (it >= 0) it else 0 }
            val chapter = chapters.getOrNull(idx) ?: return@launch
            val partLabel = repository.findPartLabelForChapter(targetBookId, chapter.id)

            _uiState.update { state ->
                state.copy(
                    destination = AppDestination.READER,
                    activeBook = targetBook,
                    partsWithChapters = stream.partsWithChapters,
                    reader = state.reader.copy(
                        book = targetBook,
                        chapter = chapter,
                        partLabel = partLabel,
                        paragraphs = stream.paragraphs,
                        targetChapterId = chapter.id,
                        targetParagraphId = targetParagraphId,
                        targetJumpNonce = state.reader.targetJumpNonce + 1,
                        highlightedPulseParagraphId = if (pulseTarget) targetParagraphId else null,
                        isLoadingChapter = false,
                        hasPreviousChapter = idx > 0,
                        hasNextChapter = idx in 0 until chapters.lastIndex,
                    ),
                )
            }
            if (pulseTarget && targetParagraphId != null) {
                delay(2400L)
                _uiState.update { state ->
                    if (state.reader.highlightedPulseParagraphId == targetParagraphId) {
                        state.copy(reader = state.reader.copy(highlightedPulseParagraphId = null))
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun openNextChapter() {
        val bookId = _uiState.value.reader.book?.id ?: _uiState.value.activeBook?.id ?: return
        val currentId = _uiState.value.reader.chapter?.id ?: return
        val chapters = repository.getAllChaptersFlat(bookId)
        val idx = chapters.indexOfFirst { it.id == currentId }
        val next = chapters.getOrNull(idx + 1) ?: return
        openChapter(bookId = bookId, chapterId = next.id)
    }

    fun openPreviousChapter() {
        val bookId = _uiState.value.reader.book?.id ?: _uiState.value.activeBook?.id ?: return
        val currentId = _uiState.value.reader.chapter?.id ?: return
        val chapters = repository.getAllChaptersFlat(bookId)
        val idx = chapters.indexOfFirst { it.id == currentId }
        val prev = chapters.getOrNull(idx - 1) ?: return
        openChapter(bookId = bookId, chapterId = prev.id)
    }

    fun updateActiveChapterIndicator(bookId: Int, chapter: Chapter) {
        if (_uiState.value.reader.book?.id != bookId) return
        if (_uiState.value.reader.chapter?.id == chapter.id) return
        val chapters = repository.getAllChaptersFlat(bookId)
        val idx = chapters.indexOfFirst { it.id == chapter.id }.coerceAtLeast(0)
        _uiState.update { state ->
            state.copy(
                reader = state.reader.copy(
                    chapter = chapter,
                    hasPreviousChapter = idx > 0,
                    hasNextChapter = idx in 0 until chapters.lastIndex,
                )
            )
        }
    }

    fun reportReadingPosition(
        bookId: Int,
        chapterId: Int,
        paragraphId: Int,
        paragraphOrder: Int,
        chapterProgressFraction: Float,
    ) {
        saveProgressJob?.cancel()
        saveProgressJob = viewModelScope.launch {
            delay(450L)
            repository.saveReadingProgress(
                bookId = bookId,
                chapterId = chapterId,
                paragraphId = paragraphId,
                paragraphOrder = paragraphOrder,
                chapterProgressFraction = chapterProgressFraction,
            )
        }
    }

    fun setSearchScope(bookId: Int?) {
        _uiState.update { it.copy(search = it.search.copy(scopeBookId = bookId)) }
        val currentQuery = _uiState.value.search.query
        if (currentQuery.trim().length >= 2) {
            updateSearchQuery(currentQuery)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(search = it.search.copy(query = query)) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update {
                it.copy(search = it.search.copy(results = emptyList(), isSearching = false, lastQueryMs = 0L))
            }
            return
        }
        val scopeBookId = _uiState.value.search.scopeBookId
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(search = it.search.copy(isSearching = true)) }
            delay(130L)
            val startNs = System.nanoTime()
            val hits = repository.search(query, bookIdFilter = scopeBookId)
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            _uiState.update {
                it.copy(
                    search = it.search.copy(
                        results = hits,
                        isSearching = false,
                        lastQueryMs = elapsedMs,
                    )
                )
            }
        }
    }

    fun toggleBookmark(bookId: Int, bookTitle: String, paragraph: Paragraph, chapterTitle: String) {
        viewModelScope.launch {
            repository.toggleBookmark(bookId, bookTitle, paragraph, chapterTitle)
        }
    }

    fun deleteBookmark(paragraphId: Int) {
        viewModelScope.launch {
            repository.deleteBookmark(paragraphId)
        }
    }

    fun saveHighlight(
        bookId: Int,
        bookTitle: String,
        paragraph: Paragraph,
        chapterTitle: String,
        color: HighlightColor,
        note: String,
    ) {
        viewModelScope.launch {
            repository.saveHighlight(bookId, bookTitle, paragraph, chapterTitle, color, note)
        }
    }

    fun deleteHighlight(paragraphId: Int) {
        viewModelScope.launch {
            repository.deleteHighlight(paragraphId)
        }
    }

    fun updateHighlight(existing: Highlight, color: HighlightColor, note: String) {
        viewModelScope.launch {
            repository.updateHighlight(existing, color, note)
        }
    }

    fun setLanguage(language: AppLanguage) = settingsStore.update { it.copy(language = language) }
    fun setTheme(theme: ReaderTheme) = settingsStore.update { it.copy(theme = theme) }
    fun setReadingMode(mode: ReadingMode) = settingsStore.update { it.copy(readingMode = mode) }
    fun setFontSize(sizeSp: Float) = settingsStore.update { it.copy(fontSizeSp = sizeSp.coerceIn(15f, 28f)) }
    fun setLineHeight(multiplier: Float) = settingsStore.update { it.copy(lineHeightMultiplier = multiplier.coerceIn(1.5f, 2.3f)) }
    fun setFontStyle(style: ReaderFontStyle) = settingsStore.update { it.copy(fontStyle = style) }
    fun setTextAlign(align: ReaderTextAlign) = settingsStore.update { it.copy(textAlign = align) }
    fun setKeepScreenOn(keepOn: Boolean) = settingsStore.update { it.copy(keepScreenOn = keepOn) }
    fun setDailyGoalMinutes(minutes: Int) = settingsStore.update { it.copy(dailyGoalMinutes = minutes.coerceIn(5, 180)) }
    fun setAudioSpeed(speed: Float) = settingsStore.update { it.copy(audioSpeed = speed.coerceIn(0.75f, 1.5f)) }
    fun completeOnboarding() = settingsStore.update { it.copy(hasCompletedOnboarding = true) }

    fun recordReadingTime(bookId: Int, deltaSeconds: Int) {
        if (deltaSeconds <= 0) return
        val today = ReadingAnalyticsEngine.todayDateKey()
        viewModelScope.launch {
            repository.recordReadingSeconds(dateKey = today, bookId = bookId, deltaSeconds = deltaSeconds)
        }
    }

    class Factory(
        private val repository: BookRepository,
        private val settingsStore: ReaderSettingsStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            BookViewModel(repository, settingsStore) as T
    }
}
