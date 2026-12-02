package com.alnoor.bookapp.domain

import androidx.compose.runtime.Immutable
import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.Paragraph

@Immutable
data class ChapterMatch(
    val paragraphId: Int,
    val paragraphIndex: Int,
    val range: IntRange,
)

@Immutable
data class ChapterSearchResult(
    val query: String = "",
    val matches: List<ChapterMatch> = emptyList(),
    val rangesByParagraph: Map<Int, List<IntRange>> = emptyMap(),
)

/**
 * Pure-Kotlin diacritic-insensitive in-chapter search & page-slice range projector.
 */
object InChapterSearchEngine {

    fun findMatches(paragraphs: List<Paragraph>, rawQuery: String): ChapterSearchResult {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty() || paragraphs.isEmpty()) {
            return ChapterSearchResult(query = rawQuery)
        }

        val allMatches = mutableListOf<ChapterMatch>()
        val byParagraph = mutableMapOf<Int, List<IntRange>>()

        paragraphs.forEachIndexed { idx, para ->
            if (para.blockType == BlockType.DIVIDER || para.text.isBlank()) return@forEachIndexed
            val ranges = ArabicNormalizer.findMatchRanges(para.text, trimmed)
            if (ranges.isNotEmpty()) {
                byParagraph[para.id] = ranges
                ranges.forEach { range ->
                    allMatches.add(
                        ChapterMatch(
                            paragraphId = para.id,
                            paragraphIndex = idx,
                            range = range,
                        )
                    )
                }
            }
        }

        return ChapterSearchResult(
            query = rawQuery,
            matches = allMatches,
            rangesByParagraph = byParagraph,
        )
    }

    /**
     * Projects a full-paragraph character range into a PageSlice's local [0 until sliceLength] coordinates.
     * Returns null if the range does not overlap this slice.
     */
    fun projectRangeToSlice(
        fullRange: IntRange?,
        sliceStartOffset: Int,
        sliceLength: Int,
    ): IntRange? {
        if (fullRange == null || sliceLength <= 0) return null
        val sliceEndExclusive = sliceStartOffset + sliceLength
        val overlapStart = maxOf(fullRange.first, sliceStartOffset)
        val overlapEndInclusive = minOf(fullRange.last, sliceEndExclusive - 1)
        if (overlapEndInclusive < overlapStart) return null
        return (overlapStart - sliceStartOffset)..(overlapEndInclusive - sliceStartOffset)
    }

    fun projectRangesToSlice(
        fullRanges: List<IntRange>,
        sliceStartOffset: Int,
        sliceLength: Int,
    ): List<IntRange> {
        if (fullRanges.isEmpty() || sliceLength <= 0) return emptyList()
        return fullRanges.mapNotNull { projectRangeToSlice(it, sliceStartOffset, sliceLength) }
    }
}
