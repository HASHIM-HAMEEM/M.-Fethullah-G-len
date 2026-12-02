package com.alnoor.bookapp.data

import android.util.LruCache
import com.alnoor.bookapp.domain.BookStreamBuilder
import com.alnoor.bookapp.domain.FullBookStream
import com.alnoor.bookapp.domain.model.BookCategory
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Bookmark
import com.alnoor.bookapp.domain.model.Chapter
import com.alnoor.bookapp.domain.model.Highlight
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.LibraryMeta
import com.alnoor.bookapp.domain.model.Paragraph
import com.alnoor.bookapp.domain.model.PartWithChapters
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.domain.model.SearchHit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class LibraryWarmupResult(
    val libraryMeta: LibraryMeta,
    val categories: List<BookCategory>,
    val books: List<BookSummary>,
    val activeBook: BookSummary,
    val activeBookParts: List<PartWithChapters>,
)

/**
 * Multi-book offline repository combining the read-only FTS5 library database
 * with per-book user annotations, cached parts/chapters, and neighbor prefetching.
 */
class BookRepository(
    private val bookDb: BookDatabaseHelper,
    private val userDb: UserDatabaseHelper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val prefetchScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val chapterCache = LruCache<Int, List<Paragraph>>(10)
    private val fullBookCache = LruCache<Int, FullBookStream>(4)
    private val partsCache = ConcurrentHashMap<Int, List<PartWithChapters>>()

    @Volatile
    private var cachedMeta: LibraryMeta? = null

    @Volatile
    private var cachedCategories: List<BookCategory>? = null

    @Volatile
    private var cachedBooks: List<BookSummary>? = null

    private val _bookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    private val _highlights = MutableStateFlow<List<Highlight>>(emptyList())
    val highlights: StateFlow<List<Highlight>> = _highlights.asStateFlow()

    private val _progressByBook = MutableStateFlow<Map<Int, ReadingProgress>>(emptyMap())
    val progressByBook: StateFlow<Map<Int, ReadingProgress>> = _progressByBook.asStateFlow()

    private val _readingSecondsByDate = MutableStateFlow<Map<String, Int>>(emptyMap())
    val readingSecondsByDate: StateFlow<Map<String, Int>> = _readingSecondsByDate.asStateFlow()

    private val _readingSecondsByBook = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val readingSecondsByBook: StateFlow<Map<Int, Int>> = _readingSecondsByBook.asStateFlow()

    suspend fun warmUp(): LibraryWarmupResult = withContext(ioDispatcher) {
        val meta = cachedMeta ?: bookDb.getLibraryMeta().also { cachedMeta = it }
        val categories = cachedCategories ?: bookDb.getCategories().also { cachedCategories = it }
        val books = cachedBooks ?: bookDb.getAllBooks().also { cachedBooks = it }

        _bookmarks.value = userDb.getAllBookmarks()
        _highlights.value = userDb.getAllHighlights()
        val progressMap = userDb.getAllReadingProgress()
        _progressByBook.value = progressMap
        _readingSecondsByDate.value = userDb.getTotalSecondsByDate()
        _readingSecondsByBook.value = userDb.getTotalSecondsByBook()

        // Pick most recently read available book, or first available book (النور الخالد)
        val mostRecentBookId = progressMap.values
            .filter { it.updatedAt > 0L }
            .maxByOrNull { it.updatedAt }
            ?.bookId
        val activeBook = books.firstOrNull { it.id == mostRecentBookId && it.isAvailable }
            ?: books.firstOrNull { it.isAvailable }
            ?: books.first()

        val activeParts = loadPartsForBook(activeBook.id)
        LibraryWarmupResult(
            libraryMeta = meta,
            categories = categories,
            books = books,
            activeBook = activeBook,
            activeBookParts = activeParts,
        )
    }

    suspend fun loadPartsForBook(bookId: Int): List<PartWithChapters> {
        partsCache[bookId]?.let { return it }
        val loaded = withContext(ioDispatcher) {
            bookDb.getPartsWithChapters(bookId)
        }
        partsCache[bookId] = loaded
        return loaded
    }

    fun findBookById(bookId: Int): BookSummary? =
        cachedBooks.orEmpty().firstOrNull { it.id == bookId }

    fun getAllChaptersFlat(bookId: Int): List<Chapter> =
        partsCache[bookId].orEmpty().flatMap { it.chapters }

    fun findChapterById(bookId: Int, chapterId: Int): Chapter? =
        getAllChaptersFlat(bookId).firstOrNull { it.id == chapterId }

    fun findPartLabelForChapter(bookId: Int, chapterId: Int): String {
        val parts = partsCache[bookId].orEmpty()
        for (pwc in parts) {
            if (pwc.chapters.any { it.id == chapterId }) {
                return pwc.part.label
            }
        }
        return ""
    }

    fun peekFullBookStream(bookId: Int): FullBookStream? = fullBookCache.get(bookId)

    /**
     * Loads and caches a full continuous book stream (all chapters & paragraphs in order)
     * and prefetches adjacent books so horizontal book swiping feels instantaneous.
     */
    suspend fun getFullBookStream(bookId: Int, prefetchNeighbors: Boolean = true): FullBookStream? {
        fullBookCache.get(bookId)?.let { cached ->
            if (prefetchNeighbors) prefetchNeighborBooks(bookId)
            return cached
        }
        val book = findBookById(bookId) ?: return null
        if (!book.isAvailable) return null
        val available = cachedBooks.orEmpty().filter { it.isAvailable }.sortedBy { it.sortOrder }
        val idx = available.indexOfFirst { it.id == bookId }
        val prevBook = if (idx > 0) available[idx - 1] else null
        val nextBook = if (idx in 0 until available.lastIndex) available[idx + 1] else null

        val parts = loadPartsForBook(bookId)
        val paragraphs = withContext(ioDispatcher) {
            bookDb.getBookParagraphs(bookId)
        }
        val stream = BookStreamBuilder.build(
            book = book,
            partsWithChapters = parts,
            allParagraphsOrdered = paragraphs,
            previousBook = prevBook,
            nextBook = nextBook,
        )
        fullBookCache.put(bookId, stream)
        if (prefetchNeighbors) prefetchNeighborBooks(bookId)
        return stream
    }

    private fun prefetchNeighborBooks(bookId: Int) {
        val available = cachedBooks.orEmpty().filter { it.isAvailable }.sortedBy { it.sortOrder }
        val idx = available.indexOfFirst { it.id == bookId }
        if (idx < 0) return
        val neighborIds = listOfNotNull(
            available.getOrNull(idx + 1)?.id,
            available.getOrNull(idx - 1)?.id,
        )
        for (nid in neighborIds) {
            if (fullBookCache.get(nid) == null) {
                prefetchScope.launch {
                    if (fullBookCache.get(nid) == null) {
                        getFullBookStream(nid, prefetchNeighbors = false)
                    }
                }
            }
        }
    }

    suspend fun getChapterParagraphs(bookId: Int, chapterId: Int): List<Paragraph> {
        chapterCache.get(chapterId)?.let { cached ->
            prefetchNeighbors(bookId, chapterId)
            return cached
        }
        val loaded = withContext(ioDispatcher) {
            bookDb.getChapterParagraphs(chapterId)
        }
        chapterCache.put(chapterId, loaded)
        prefetchNeighbors(bookId, chapterId)
        return loaded
    }

    private fun prefetchNeighbors(bookId: Int, chapterId: Int) {
        val chapters = getAllChaptersFlat(bookId)
        val idx = chapters.indexOfFirst { it.id == chapterId }
        if (idx < 0) return
        val neighborIds = listOfNotNull(
            chapters.getOrNull(idx + 1)?.id,
            chapters.getOrNull(idx - 1)?.id,
        )
        for (nid in neighborIds) {
            if (chapterCache.get(nid) == null) {
                prefetchScope.launch {
                    if (chapterCache.get(nid) == null) {
                        val paras = bookDb.getChapterParagraphs(nid)
                        chapterCache.put(nid, paras)
                    }
                }
            }
        }
    }

    suspend fun search(query: String, bookIdFilter: Int? = null): List<SearchHit> =
        withContext(ioDispatcher) {
            bookDb.search(query, bookIdFilter)
        }

    suspend fun toggleBookmark(
        bookId: Int,
        bookTitle: String,
        paragraph: Paragraph,
        chapterTitle: String,
    ): Boolean = withContext(ioDispatcher) {
        val added = userDb.toggleBookmark(
            bookId = bookId,
            bookTitle = bookTitle,
            paragraphId = paragraph.id,
            chapterId = paragraph.chapterId,
            chapterTitle = chapterTitle,
            excerpt = paragraph.text,
        )
        _bookmarks.value = userDb.getAllBookmarks()
        added
    }

    suspend fun deleteBookmark(paragraphId: Int) = withContext(ioDispatcher) {
        userDb.deleteBookmark(paragraphId)
        _bookmarks.value = userDb.getAllBookmarks()
    }

    suspend fun saveHighlight(
        bookId: Int,
        bookTitle: String,
        paragraph: Paragraph,
        chapterTitle: String,
        color: HighlightColor,
        note: String,
    ) = withContext(ioDispatcher) {
        userDb.upsertHighlight(
            bookId = bookId,
            bookTitle = bookTitle,
            paragraphId = paragraph.id,
            chapterId = paragraph.chapterId,
            chapterTitle = chapterTitle,
            excerpt = paragraph.text,
            color = color,
            note = note,
        )
        _highlights.value = userDb.getAllHighlights()
    }

    suspend fun deleteHighlight(paragraphId: Int) = withContext(ioDispatcher) {
        userDb.deleteHighlight(paragraphId)
        _highlights.value = userDb.getAllHighlights()
    }

    suspend fun updateHighlight(
        existing: Highlight,
        color: HighlightColor,
        note: String,
    ) = withContext(ioDispatcher) {
        userDb.upsertHighlight(
            bookId = existing.bookId,
            bookTitle = existing.bookTitle,
            paragraphId = existing.paragraphId,
            chapterId = existing.chapterId,
            chapterTitle = existing.chapterTitle,
            excerpt = existing.excerpt,
            color = color,
            note = note,
        )
        _highlights.value = userDb.getAllHighlights()
    }

    suspend fun saveReadingProgress(
        bookId: Int,
        chapterId: Int,
        paragraphId: Int,
        paragraphOrder: Int,
        chapterProgressFraction: Float,
    ) = withContext(ioDispatcher) {
        val markComplete = chapterProgressFraction >= 0.92f
        userDb.saveReadingProgress(
            bookId = bookId,
            chapterId = chapterId,
            paragraphId = paragraphId,
            paragraphOrder = paragraphOrder,
            chapterProgressFraction = chapterProgressFraction,
            markChapterComplete = markComplete,
        )
        _progressByBook.value = userDb.getAllReadingProgress()
    }

    suspend fun recordReadingSeconds(dateKey: String, bookId: Int, deltaSeconds: Int) = withContext(ioDispatcher) {
        if (deltaSeconds <= 0) return@withContext
        userDb.addReadingSeconds(dateKey, bookId, deltaSeconds)
        _readingSecondsByDate.value = userDb.getTotalSecondsByDate()
        _readingSecondsByBook.value = userDb.getTotalSecondsByBook()
    }
}
