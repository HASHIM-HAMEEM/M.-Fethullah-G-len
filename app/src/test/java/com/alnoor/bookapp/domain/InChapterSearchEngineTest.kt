package com.alnoor.bookapp.domain

import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.Paragraph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InChapterSearchEngineTest {

    @Test
    fun findMatches_matchesDiacriticAndHamzaVariantsAndSkipsDividers() {
        val paragraphs = listOf(
            Paragraph(
                id = 10,
                chapterId = 1,
                orderInChapter = 0,
                blockType = BlockType.BODY,
                text = "النُّورُ الخَالِدُ فِي سِيرَةِ الإِيمَانِ وَالرَّحْمَةِ.",
                wordCount = 7,
            ),
            Paragraph(
                id = 11,
                chapterId = 1,
                orderInChapter = 1,
                blockType = BlockType.DIVIDER,
                text = "الايمان",
                wordCount = 1,
            ),
            Paragraph(
                id = 12,
                chapterId = 1,
                orderInChapter = 2,
                blockType = BlockType.BODY,
                text = "إن الإيمان يضيء القلوب بنور الإيمان الحق.",
                wordCount = 7,
            ),
        )

        val result = InChapterSearchEngine.findMatches(paragraphs, "الايمان")

        assertEquals(3, result.matches.size)
        assertEquals(listOf(10, 12, 12), result.matches.map { it.paragraphId })
        assertEquals(listOf(0, 2, 2), result.matches.map { it.paragraphIndex })
        assertEquals(1, result.rangesByParagraph[10]?.size)
        assertEquals(2, result.rangesByParagraph[12]?.size)
        assertNull(result.rangesByParagraph[11])
    }

    @Test
    fun findMatches_blankQueryReturnsEmptyResult() {
        val paragraphs = listOf(
            Paragraph(id = 1, chapterId = 1, orderInChapter = 0, blockType = BlockType.BODY, text = "مرحباً بالعالم", wordCount = 2)
        )
        val result = InChapterSearchEngine.findMatches(paragraphs, "   ")
        assertTrue(result.matches.isEmpty())
        assertTrue(result.rangesByParagraph.isEmpty())
    }

    @Test
    fun projectRangeToSlice_handlesBeforeInsideBoundaryAndAfter() {
        // Slice covers indices 20..39 in full paragraph (start=20, length=20)
        assertNull(InChapterSearchEngine.projectRangeToSlice(5..12, sliceStartOffset = 20, sliceLength = 20))
        assertNull(InChapterSearchEngine.projectRangeToSlice(40..48, sliceStartOffset = 20, sliceLength = 20))
        assertEquals(
            5..10,
            InChapterSearchEngine.projectRangeToSlice(25..30, sliceStartOffset = 20, sliceLength = 20),
        )
        // Partially overlapping left boundary
        assertEquals(
            0..4,
            InChapterSearchEngine.projectRangeToSlice(15..24, sliceStartOffset = 20, sliceLength = 20),
        )
        // Partially overlapping right boundary
        assertEquals(
            16..19,
            InChapterSearchEngine.projectRangeToSlice(36..44, sliceStartOffset = 20, sliceLength = 20),
        )
    }

    @Test
    fun projectRangesToSlice_filtersOnlyOverlappingRanges() {
        val ranges = listOf(2..6, 22..28, 35..42, 55..60)
        val projected = InChapterSearchEngine.projectRangesToSlice(ranges, sliceStartOffset = 20, sliceLength = 20)
        assertEquals(listOf(2..8, 15..19), projected)
    }
}
