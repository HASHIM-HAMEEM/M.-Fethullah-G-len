package com.alnoor.bookapp.domain

import androidx.compose.runtime.Immutable
import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Chapter
import com.alnoor.bookapp.domain.model.Paragraph
import kotlin.math.ceil
import kotlin.math.max

@Immutable
sealed interface BookPageBlock {
    @Immutable
    data class BookOpeningMasthead(
        val book: BookSummary,
    ) : BookPageBlock

    @Immutable
    data class ChapterHeading(
        val chapter: Chapter,
        val partLabel: String,
        val chapterIndex: Int,
        val totalChapters: Int,
        val showTopDivider: Boolean,
    ) : BookPageBlock

    @Immutable
    data class ParagraphSlice(
        val paragraph: Paragraph,
        val chapter: Chapter,
        val chapterIndex: Int,
        val displayText: String,
        val isContinuation: Boolean = false,
        val startCharOffset: Int = 0,
    ) : BookPageBlock
}

@Immutable
data class BookPage(
    val pageIndex: Int,
    val blocks: List<BookPageBlock>,
    val primaryChapter: Chapter,
    val primaryChapterIndex: Int,
    val firstParagraph: Paragraph?,
)

@Immutable
data class PageSlice(
    val paragraph: Paragraph,
    val displayText: String,
    val isContinuation: Boolean = false,
    val startCharOffset: Int = 0,
)

@Immutable
data class ReaderPage(
    val pageIndex: Int,
    val slices: List<PageSlice>,
    val isChapterOpening: Boolean = false,
)

/**
 * Pure-Kotlin deterministic pagination engine for horizontal page-turn mode.
 *
 * Balances page density based on viewport size, font size, and line height
 * without ever splitting inside a word or stranding a subheading at the bottom
 * of a page.
 */
object PaginationEngine {

    fun paginate(
        paragraphs: List<Paragraph>,
        fontSizeSp: Float,
        lineHeightMultiplier: Float,
        viewportWidthDp: Float,
        viewportHeightDp: Float,
    ): List<ReaderPage> {
        if (paragraphs.isEmpty()) return emptyList()

        val usableWidth = max(220f, viewportWidthDp - 48f)
        val usableHeight = max(320f, viewportHeightDp - 148f)

        // Average Arabic glyph advance is ~0.52 * fontSizeSp
        val charsPerLine = max(20, (usableWidth / (fontSizeSp * 0.54f)).toInt())
        val lineHeightDp = fontSizeSp * lineHeightMultiplier
        val maxLinesPerPage = max(8, (usableHeight / lineHeightDp).toInt())

        // Opening page reserves headroom for the literary chapter title & ornament
        val openingOverheadLines = 5
        val pages = mutableListOf<ReaderPage>()
        var currentSlices = mutableListOf<PageSlice>()
        var usedLines = openingOverheadLines
        var isFirstPage = true

        fun flushPage() {
            if (currentSlices.isNotEmpty()) {
                pages.add(
                    ReaderPage(
                        pageIndex = pages.size,
                        slices = currentSlices.toList(),
                        isChapterOpening = isFirstPage,
                    )
                )
                currentSlices = mutableListOf()
                usedLines = 0
                isFirstPage = false
            }
        }

        fun estimateLines(text: String, blockType: BlockType): Int {
            val baseLines = max(1, ceil(text.length.toDouble() / charsPerLine).toInt())
            val spacingLines = when (blockType) {
                BlockType.SUBHEADING -> 2
                BlockType.QURAN -> 2
                BlockType.DIVIDER -> 2
                BlockType.SIGNATURE -> 1
                BlockType.BODY -> 1
            }
            return baseLines + spacingLines
        }

        for (index in paragraphs.indices) {
            val p = paragraphs[index]
            val neededLines = estimateLines(p.text, p.blockType)

            // Keep subheadings paired with at least 3 lines of the next paragraph
            if (p.blockType == BlockType.SUBHEADING && currentSlices.isNotEmpty()) {
                val remaining = maxLinesPerPage - usedLines
                if (remaining < neededLines + 3) {
                    flushPage()
                }
            }

            // If paragraph fits whole on current page
            if (usedLines + neededLines <= maxLinesPerPage) {
                currentSlices.add(PageSlice(paragraph = p, displayText = p.text))
                usedLines += neededLines
                continue
            }

            // If paragraph fits whole on a fresh page, move it there for cleaner reading flow
            if (neededLines <= maxLinesPerPage && currentSlices.isNotEmpty()) {
                flushPage()
                currentSlices.add(PageSlice(paragraph = p, displayText = p.text))
                usedLines += neededLines
                continue
            }

            // Very long paragraph: split cleanly at word boundaries across pages while preserving exact char offsets
            var cursorOffset = 0
            var continuation = false
            while (cursorOffset < p.text.length) {
                val remainingText = p.text.substring(cursorOffset)
                val availableLines = maxLinesPerPage - usedLines
                if (availableLines < 3 && currentSlices.isNotEmpty()) {
                    flushPage()
                    continue
                }
                val budgetLines = max(3, maxLinesPerPage - usedLines - 1)
                val maxChars = max(60, budgetLines * charsPerLine)
                if (remainingText.length <= maxChars) {
                    currentSlices.add(
                        PageSlice(
                            paragraph = p,
                            displayText = remainingText,
                            isContinuation = continuation,
                            startCharOffset = cursorOffset,
                        )
                    )
                    usedLines += estimateLines(remainingText, p.blockType)
                    cursorOffset = p.text.length
                } else {
                    val splitAt = findWordBoundary(remainingText, maxChars)
                    val chunk = remainingText.substring(0, splitAt).trimEnd()
                    currentSlices.add(
                        PageSlice(
                            paragraph = p,
                            displayText = chunk,
                            isContinuation = continuation,
                            startCharOffset = cursorOffset,
                        )
                    )
                    var nextOffset = cursorOffset + splitAt
                    while (nextOffset < p.text.length && p.text[nextOffset].isWhitespace()) {
                        nextOffset++
                    }
                    cursorOffset = nextOffset
                    continuation = true
                    flushPage()
                }
            }
        }

        flushPage()
        return pages
    }

    private fun findWordBoundary(text: String, maxChars: Int): Int {
        if (maxChars >= text.length) return text.length
        // Prefer sentence break near the end of the chunk
        val minPreferred = (maxChars * 0.72f).toInt()
        for (i in maxChars downTo minPreferred) {
            val ch = text[i]
            if (ch == '.' || ch == '؟' || ch == '!' || ch == '،' || ch == '؛') {
                return i + 1
            }
        }
        // Otherwise break on whitespace
        for (i in maxChars downTo max(1, maxChars - 40)) {
            if (text[i].isWhitespace()) return i
        }
        return maxChars
    }

    fun findPageIndexForParagraph(pages: List<ReaderPage>, paragraphId: Int): Int {
        val idx = pages.indexOfFirst { page ->
            page.slices.any { it.paragraph.id == paragraphId }
        }
        return if (idx >= 0) idx else 0
    }

    /**
     * Finds the exact page containing [charOffset] inside [paragraphId], accurately handling
     * long paragraphs split across multiple pages for in-page search and synced audio playback.
     */
    fun findPageIndexForOffset(pages: List<ReaderPage>, paragraphId: Int, charOffset: Int): Int {
        val exact = pages.indexOfFirst { page ->
            page.slices.any { slice ->
                slice.paragraph.id == paragraphId &&
                    charOffset >= slice.startCharOffset &&
                    charOffset < slice.startCharOffset + slice.displayText.length
            }
        }
        if (exact >= 0) return exact
        val boundary = pages.indexOfFirst { page ->
            page.slices.any { slice ->
                slice.paragraph.id == paragraphId &&
                    charOffset == slice.startCharOffset + slice.displayText.length
            }
        }
        if (boundary >= 0) return boundary
        return findPageIndexForParagraph(pages, paragraphId)
    }

    /**
     * Paginates an ENTIRE book (all chapters & paragraphs together) into full, evenly balanced
     * editorial pages staying strictly within this single book:
     * - Short subchapters flow naturally together onto full pages (zero sparse 2-line pages)
     * - Long paragraphs fill available space cleanly before continuing onto the next page
     * - Chapter headings never orphan alone at the bottom of a page
     * - Exact character offsets are preserved for full-book search & live word audio sync
     */
    fun paginateFullBook(
        stream: FullBookStream,
        fontSizeSp: Float,
        lineHeightMultiplier: Float,
        viewportWidthDp: Float,
        viewportHeightDp: Float,
    ): List<BookPage> {
        if (stream.chapters.isEmpty() || stream.paragraphs.isEmpty()) return emptyList()

        val usableWidth = max(220f, viewportWidthDp - 48f)
        // Reserve top bar + bottom bar chrome comfort margin so pages feel full without vertical clipping
        val usableHeight = max(320f, viewportHeightDp - 168f)

        val charsPerLine = max(20, (usableWidth / (fontSizeSp * 0.54f)).toInt())
        val lineHeightDp = fontSizeSp * lineHeightMultiplier
        val maxLinesPerPage = max(9, (usableHeight / lineHeightDp).toInt())

        val partLabelByChapterId = HashMap<Int, String>(stream.chapters.size * 2)
        for (pwc in stream.partsWithChapters) {
            for (ch in pwc.chapters) {
                partLabelByChapterId[ch.id] = pwc.part.label
            }
        }
        val paragraphsByChapter = stream.paragraphs.groupBy { it.chapterId }

        val pages = mutableListOf<BookPage>()
        var currentBlocks = mutableListOf<BookPageBlock>()
        var usedLines = 0
        var activeChapter = stream.chapters.first()
        var activeChapterIdx = 0

        fun flushPage() {
            if (currentBlocks.isNotEmpty()) {
                val firstParaBlock = currentBlocks.firstOrNull { it is BookPageBlock.ParagraphSlice } as? BookPageBlock.ParagraphSlice
                val firstHeading = currentBlocks.firstOrNull { it is BookPageBlock.ChapterHeading } as? BookPageBlock.ChapterHeading
                val pageChapter = firstHeading?.chapter ?: firstParaBlock?.chapter ?: activeChapter
                val pageChapterIdx = firstHeading?.chapterIndex ?: firstParaBlock?.chapterIndex ?: activeChapterIdx
                pages.add(
                    BookPage(
                        pageIndex = pages.size,
                        blocks = currentBlocks.toList(),
                        primaryChapter = pageChapter,
                        primaryChapterIndex = pageChapterIdx,
                        firstParagraph = firstParaBlock?.paragraph,
                    )
                )
                currentBlocks = mutableListOf()
                usedLines = 0
            }
        }

        fun estimateLines(text: String, blockType: BlockType): Int {
            val baseLines = max(1, ceil(text.length.toDouble() / charsPerLine).toInt())
            val spacingLines = when (blockType) {
                BlockType.SUBHEADING -> 2
                BlockType.QURAN -> 2
                BlockType.DIVIDER -> 1
                BlockType.SIGNATURE -> 1
                BlockType.BODY -> 1
            }
            return baseLines + spacingLines
        }

        // Compact opening masthead on page 1 (uses ~4 lines so Chapter 1 begins right below on the same full page)
        currentBlocks.add(BookPageBlock.BookOpeningMasthead(book = stream.book))
        usedLines = 4

        val totalChapters = stream.chapters.size
        stream.chapters.forEachIndexed { chIdx, chapter ->
            activeChapter = chapter
            activeChapterIdx = chIdx
            val chParas = paragraphsByChapter[chapter.id].orEmpty()
            val headingLines = 3
            val firstParaMinLines = if (chParas.isEmpty()) 0 else minOf(3, estimateLines(chParas.first().text, chParas.first().blockType))

            // Keep chapter heading paired with at least the start of its first paragraph — never stranded at page bottom
            if (currentBlocks.isNotEmpty() && usedLines + headingLines + firstParaMinLines > maxLinesPerPage) {
                flushPage()
            }

            val showDivider = currentBlocks.isNotEmpty() && currentBlocks.last() !is BookPageBlock.BookOpeningMasthead
            currentBlocks.add(
                BookPageBlock.ChapterHeading(
                    chapter = chapter,
                    partLabel = partLabelByChapterId[chapter.id].orEmpty(),
                    chapterIndex = chIdx,
                    totalChapters = totalChapters,
                    showTopDivider = showDivider,
                )
            )
            usedLines += headingLines

            for (p in chParas) {
                val neededLines = estimateLines(p.text, p.blockType)

                // Never strand a subheading at the very bottom of a page
                if (p.blockType == BlockType.SUBHEADING && currentBlocks.isNotEmpty()) {
                    if (maxLinesPerPage - usedLines < neededLines + 3) {
                        flushPage()
                    }
                }

                // Fits whole on current page
                if (usedLines + neededLines <= maxLinesPerPage) {
                    currentBlocks.add(
                        BookPageBlock.ParagraphSlice(
                            paragraph = p,
                            chapter = chapter,
                            chapterIndex = chIdx,
                            displayText = p.text,
                            isContinuation = false,
                            startCharOffset = 0,
                        )
                    )
                    usedLines += neededLines
                    continue
                }

                // If only a tiny sliver (< 3 lines) remains on the current page, flush cleanly first
                val remainingOnPage = maxLinesPerPage - usedLines
                if (remainingOnPage < 3 && currentBlocks.isNotEmpty()) {
                    flushPage()
                    if (neededLines <= maxLinesPerPage) {
                        currentBlocks.add(
                            BookPageBlock.ParagraphSlice(
                                paragraph = p,
                                chapter = chapter,
                                chapterIndex = chIdx,
                                displayText = p.text,
                                isContinuation = false,
                                startCharOffset = 0,
                            )
                        )
                        usedLines += neededLines
                        continue
                    }
                }

                // Fill the current page cleanly at a sentence/word boundary and continue smoothly on the next page!
                var cursorOffset = 0
                var continuation = false
                while (cursorOffset < p.text.length) {
                    val remainingText = p.text.substring(cursorOffset)
                    val availLines = maxLinesPerPage - usedLines
                    if (availLines < 3 && currentBlocks.isNotEmpty()) {
                        flushPage()
                        continue
                    }
                    val budgetLines = max(2, maxLinesPerPage - usedLines - 1)
                    val maxChars = max(55, budgetLines * charsPerLine)
                    if (remainingText.length <= maxChars) {
                        currentBlocks.add(
                            BookPageBlock.ParagraphSlice(
                                paragraph = p,
                                chapter = chapter,
                                chapterIndex = chIdx,
                                displayText = remainingText,
                                isContinuation = continuation,
                                startCharOffset = cursorOffset,
                            )
                        )
                        usedLines += estimateLines(remainingText, p.blockType)
                        cursorOffset = p.text.length
                    } else {
                        val splitAt = findWordBoundary(remainingText, maxChars)
                        val chunk = remainingText.substring(0, splitAt).trimEnd()
                        if (chunk.isNotEmpty()) {
                            currentBlocks.add(
                                BookPageBlock.ParagraphSlice(
                                    paragraph = p,
                                    chapter = chapter,
                                    chapterIndex = chIdx,
                                    displayText = chunk,
                                    isContinuation = continuation,
                                    startCharOffset = cursorOffset,
                                )
                            )
                        }
                        var nextOffset = cursorOffset + splitAt
                        while (nextOffset < p.text.length && p.text[nextOffset].isWhitespace()) {
                            nextOffset++
                        }
                        cursorOffset = nextOffset.coerceAtLeast(cursorOffset + 1)
                        continuation = true
                        flushPage()
                    }
                }
            }
        }

        flushPage()
        return pages
    }

    fun findBookPageIndexForChapter(pages: List<BookPage>, chapterId: Int): Int {
        val headingMatch = pages.indexOfFirst { page ->
            page.blocks.any { it is BookPageBlock.ChapterHeading && it.chapter.id == chapterId }
        }
        if (headingMatch >= 0) return headingMatch
        val paraMatch = pages.indexOfFirst { page ->
            page.blocks.any { it is BookPageBlock.ParagraphSlice && it.chapter.id == chapterId }
        }
        return if (paraMatch >= 0) paraMatch else 0
    }

    fun findBookPageIndexForParagraph(pages: List<BookPage>, paragraphId: Int): Int {
        val idx = pages.indexOfFirst { page ->
            page.blocks.any { it is BookPageBlock.ParagraphSlice && it.paragraph.id == paragraphId }
        }
        return if (idx >= 0) idx else 0
    }

    fun findBookPageIndexForOffset(pages: List<BookPage>, paragraphId: Int, charOffset: Int): Int {
        val exact = pages.indexOfFirst { page ->
            page.blocks.any { blk ->
                blk is BookPageBlock.ParagraphSlice &&
                    blk.paragraph.id == paragraphId &&
                    charOffset >= blk.startCharOffset &&
                    charOffset < blk.startCharOffset + blk.displayText.length
            }
        }
        if (exact >= 0) return exact
        val boundary = pages.indexOfFirst { page ->
            page.blocks.any { blk ->
                blk is BookPageBlock.ParagraphSlice &&
                    blk.paragraph.id == paragraphId &&
                    charOffset == blk.startCharOffset + blk.displayText.length
            }
        }
        if (boundary >= 0) return boundary
        return findBookPageIndexForParagraph(pages, paragraphId)
    }
}
