package com.alnoor.bookapp.domain

import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.Paragraph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationEngineTest {

    @Test
    fun paginate_preservesAllWordsAndNeverCutsMidWord() {
        val longText = List(160) { idx -> "كلمة$idx" }.joinToString(" ")
        val paragraphs = listOf(
            Paragraph(id = 1, chapterId = 1, orderInChapter = 0, blockType = BlockType.SUBHEADING, text = "العنوان الفرعي الأول", wordCount = 3),
            Paragraph(id = 2, chapterId = 1, orderInChapter = 1, blockType = BlockType.BODY, text = longText, wordCount = 160),
            Paragraph(id = 3, chapterId = 1, orderInChapter = 2, blockType = BlockType.BODY, text = "فقرة ختامية قصيرة وواضحة.", wordCount = 4),
        )

        val pages = PaginationEngine.paginate(
            paragraphs = paragraphs,
            fontSizeSp = 20f,
            lineHeightMultiplier = 1.85f,
            viewportWidthDp = 390f,
            viewportHeightDp = 820f,
        )

        assertTrue("Expected multiple pages for long chapter", pages.size >= 2)
        assertTrue("First page must be marked as chapter opening", pages.first().isChapterOpening)

        val reconstructedLong = pages
            .flatMap { it.slices }
            .filter { it.paragraph.id == 2 }
            .joinToString(" ") { it.displayText }
        assertEquals(longText, reconstructedLong)

        val lastParaPage = PaginationEngine.findPageIndexForParagraph(pages, 3)
        assertEquals(pages.lastIndex, lastParaPage)
    }

    @Test
    fun paginate_largerFontProducesMoreOrEqualPages() {
        val paras = (1..25).map { i ->
            Paragraph(
                id = i,
                chapterId = 1,
                orderInChapter = i - 1,
                blockType = BlockType.BODY,
                text = "النور الخالد في سيرة المصطفى صلى الله عليه وسلم وتجليات الرحمة والهداية للعالمين في كل عصر.",
                wordCount = 16,
            )
        }
        val smallPages = PaginationEngine.paginate(paras, 16f, 1.6f, 380f, 800f)
        val largePages = PaginationEngine.paginate(paras, 28f, 2.1f, 380f, 800f)
        assertTrue(largePages.size > smallPages.size)
    }
}
