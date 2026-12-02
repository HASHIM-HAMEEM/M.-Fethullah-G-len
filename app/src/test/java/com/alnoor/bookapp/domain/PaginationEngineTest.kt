package com.alnoor.bookapp.domain

import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Chapter
import com.alnoor.bookapp.domain.model.Paragraph
import com.alnoor.bookapp.domain.model.Part
import com.alnoor.bookapp.domain.model.PartWithChapters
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

    @Test
    fun findPageIndexForOffset_resolvesExactContinuationPageForLongSplitParagraph() {
        val words = List(180) { idx -> "كلمةرقم$idx" }
        val longText = words.joinToString(" ")
        val paragraphs = listOf(
            Paragraph(id = 42, chapterId = 1, orderInChapter = 0, blockType = BlockType.BODY, text = longText, wordCount = 180)
        )

        val pages = PaginationEngine.paginate(
            paragraphs = paragraphs,
            fontSizeSp = 22f,
            lineHeightMultiplier = 1.9f,
            viewportWidthDp = 360f,
            viewportHeightDp = 760f,
        )

        assertTrue("Expected split paragraph to span at least 2 pages", pages.size >= 2)

        // Every slice's startCharOffset must map 1:1 to displayText inside longText
        pages.forEachIndexed { pageIdx, page ->
            page.slices.forEach { slice ->
                assertEquals(
                    slice.displayText,
                    longText.substring(slice.startCharOffset, slice.startCharOffset + slice.displayText.length),
                )
                assertEquals(pageIdx, PaginationEngine.findPageIndexForOffset(pages, 42, slice.startCharOffset))
                val midOffset = slice.startCharOffset + slice.displayText.length / 2
                assertEquals(pageIdx, PaginationEngine.findPageIndexForOffset(pages, 42, midOffset))
            }
        }
    }

    @Test
    fun paginateFullBook_mergesShortChaptersOntoFullPagesAndPreservesAllOffsets() {
        val book = BookSummary(
            id = 1, slug = "noor", categoryId = 1, seriesSlug = "", seriesTitleAr = "", seriesTitleEn = "",
            volumeNumber = 0, sortOrder = 1, titleAr = "النور الخالد", titleEn = "The Infinite Light",
            subtitleAr = "", authorAr = "كولن", authorEn = "Gulen", descriptionAr = "", descriptionEn = "",
            isAvailable = true, totalParts = 1, totalChapters = 3, totalParagraphs = 5, totalWords = 200, totalReadingMinutes = 10,
        )
        val part = Part(1, 1, 1, "المقدمات", "المقدمات")
        val ch1 = Chapter(101, 1, 1, 1, "الإهداء", 6, 1, 1, 1)
        val ch2 = Chapter(102, 1, 1, 2, "مقدمة قصيرة", 10, 1, 1, 2)
        val ch3 = Chapter(103, 1, 1, 3, "الفصل الأول", 160, 5, 1, 3)
        val longBody = List(150) { idx -> "كلمة$idx" }.joinToString(" ")
        val paras = listOf(
            Paragraph(1, 1, 101, 0, BlockType.BODY, "إهداء قصير من سطر واحد.", 5),
            Paragraph(2, 1, 102, 0, BlockType.BODY, "مقدمة وجيزة تتبع الإهداء مباشرة في نفس الصفحة.", 8),
            Paragraph(3, 1, 103, 0, BlockType.BODY, longBody, 150),
        )
        val stream = BookStreamBuilder.build(book, listOf(PartWithChapters(part, listOf(ch1, ch2, ch3))), paras)

        val pages = PaginationEngine.paginateFullBook(
            stream = stream,
            fontSizeSp = 19f,
            lineHeightMultiplier = 1.85f,
            viewportWidthDp = 390f,
            viewportHeightDp = 820f,
        )

        assertTrue("Expected full-book pages", pages.size >= 2)
        // Both short chapters (101 and 102) MUST share Page 0 instead of sparse 2-line pages!
        assertEquals(0, PaginationEngine.findBookPageIndexForChapter(pages, 101))
        assertEquals(0, PaginationEngine.findBookPageIndexForChapter(pages, 102))

        // Long paragraph text & offsets must reconstruct 100% accurately
        val slicesForLong = pages.flatMap { it.blocks }
            .filterIsInstance<BookPageBlock.ParagraphSlice>()
            .filter { it.paragraph.id == 3 }
        assertTrue(slicesForLong.size >= 2)
        assertEquals(longBody, slicesForLong.joinToString(" ") { it.displayText })
        slicesForLong.forEach { s ->
            assertEquals(s.displayText, longBody.substring(s.startCharOffset, s.startCharOffset + s.displayText.length))
        }
    }
}
