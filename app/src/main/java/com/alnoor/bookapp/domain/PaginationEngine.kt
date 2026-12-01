package com.alnoor.bookapp.domain

import androidx.compose.runtime.Immutable
import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.Paragraph
import kotlin.math.ceil
import kotlin.math.max

@Immutable
data class PageSlice(
    val paragraph: Paragraph,
    val displayText: String,
    val isContinuation: Boolean = false,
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

            // Very long paragraph: split cleanly at word boundaries across pages
            var remainingText = p.text
            var continuation = false
            while (remainingText.isNotEmpty()) {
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
                        )
                    )
                    usedLines += estimateLines(remainingText, p.blockType)
                    remainingText = ""
                } else {
                    val splitAt = findWordBoundary(remainingText, maxChars)
                    val chunk = remainingText.substring(0, splitAt).trimEnd()
                    currentSlices.add(
                        PageSlice(
                            paragraph = p,
                            displayText = chunk,
                            isContinuation = continuation,
                        )
                    )
                    remainingText = remainingText.substring(splitAt).trimStart()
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
}
