package com.alnoor.bookapp.domain

import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Chapter
import com.alnoor.bookapp.domain.model.Paragraph
import com.alnoor.bookapp.domain.model.Part
import com.alnoor.bookapp.domain.model.PartWithChapters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookStreamBuilderTest {

    private fun sampleBook(id: Int, title: String, chapters: Int, mins: Int) = BookSummary(
        id = id,
        slug = "book-$id",
        categoryId = 1,
        seriesSlug = "",
        seriesTitleAr = "",
        seriesTitleEn = "",
        volumeNumber = 0,
        sortOrder = id,
        titleAr = title,
        titleEn = title,
        subtitleAr = "",
        authorAr = "محمد فتح الله كولن",
        authorEn = "M. Fethullah Gülen",
        descriptionAr = "",
        descriptionEn = "",
        isAvailable = true,
        totalParts = 1,
        totalChapters = chapters,
        totalParagraphs = chapters * 2,
        totalWords = chapters * 100,
        totalReadingMinutes = mins,
    )

    @Test
    fun build_flattensAllChaptersContinuouslyWithExactJumpIndices() {
        val book1 = sampleBook(1, "The Infinite Light", chapters = 3, mins = 30)
        val book2 = sampleBook(2, "Journeying Toward a Noble Goal", chapters = 40, mins = 45)
        val part = Part(id = 10, bookId = 1, sortOrder = 1, label = "المقدمات", title = "المقدمات")
        val chapters = listOf(
            Chapter(id = 101, bookId = 1, partId = 10, sortOrder = 1, title = "الإهداء", wordCount = 20, readingMinutes = 1, paragraphCount = 1, firstParagraphId = 1001),
            Chapter(id = 102, bookId = 1, partId = 10, sortOrder = 2, title = "مقدمة المترجم", wordCount = 120, readingMinutes = 2, paragraphCount = 2, firstParagraphId = 1002),
            Chapter(id = 103, bookId = 1, partId = 10, sortOrder = 3, title = "الفصل الأول", wordCount = 300, readingMinutes = 3, paragraphCount = 2, firstParagraphId = 1004),
        )
        val paragraphs = listOf(
            Paragraph(id = 1001, bookId = 1, chapterId = 101, orderInChapter = 0, blockType = BlockType.BODY, text = "إهداء قصير.", wordCount = 2),
            Paragraph(id = 1002, bookId = 1, chapterId = 102, orderInChapter = 0, blockType = BlockType.BODY, text = "فقرة أولى في المقدمة.", wordCount = 4),
            Paragraph(id = 1003, bookId = 1, chapterId = 102, orderInChapter = 1, blockType = BlockType.BODY, text = "فقرة ثانية في المقدمة.", wordCount = 4),
            Paragraph(id = 1004, bookId = 1, chapterId = 103, orderInChapter = 0, blockType = BlockType.BODY, text = "النور الخالد في سيرة المصطفى.", wordCount = 5),
            Paragraph(id = 1005, bookId = 1, chapterId = 103, orderInChapter = 1, blockType = BlockType.BODY, text = "خاتمة الفصل.", wordCount = 2),
        )

        val stream = BookStreamBuilder.build(
            book = book1,
            partsWithChapters = listOf(PartWithChapters(part, chapters)),
            allParagraphsOrdered = paragraphs,
            previousBook = null,
            nextBook = book2,
        )

        // Layout: [Masthead, Ch1Banner, P1001, Ch2Banner, P1002, P1003, Ch3Banner, P1004, P1005, Footer] = 10 items
        assertEquals(10, stream.items.size)
        assertEquals(5, stream.paragraphs.size)
        assertEquals(1, stream.itemIndexByChapterId[101])
        assertEquals(3, stream.itemIndexByChapterId[102])
        assertEquals(6, stream.itemIndexByChapterId[103])
        assertEquals(2, stream.itemIndexByParagraphId[1001])
        assertEquals(5, stream.itemIndexByParagraphId[1003])
        assertEquals(8, stream.itemIndexByParagraphId[1005])

        // Target jump resolution prefers paragraphId over chapterId
        assertEquals(5, BookStreamBuilder.resolveTargetItemIndex(stream, chapterId = 102, paragraphId = 1003))
        assertEquals(6, BookStreamBuilder.resolveTargetItemIndex(stream, chapterId = 103, paragraphId = null))
        assertEquals(0, BookStreamBuilder.resolveTargetItemIndex(stream, chapterId = null, paragraphId = null))

        // Full-book in-page search works across all chapters seamlessly!
        val searchRes = InChapterSearchEngine.findMatches(stream.paragraphs, "المقدمة")
        assertEquals(2, searchRes.matches.size)
        assertEquals(listOf(1002, 1003), searchRes.matches.map { it.paragraphId })
    }

    @Test
    fun resolveScrollSnapshot_tracksChapterTransitionAndBookProgressAccurately() {
        val book = sampleBook(1, "The Infinite Light", chapters = 2, mins = 20)
        val part = Part(id = 1, bookId = 1, sortOrder = 1, label = "القسم", title = "القسم")
        val ch1 = Chapter(id = 10, bookId = 1, partId = 1, sortOrder = 1, title = "الأول", wordCount = 50, readingMinutes = 10, paragraphCount = 2, firstParagraphId = 1)
        val ch2 = Chapter(id = 20, bookId = 1, partId = 1, sortOrder = 2, title = "الثاني", wordCount = 50, readingMinutes = 10, paragraphCount = 2, firstParagraphId = 3)
        val paras = listOf(
            Paragraph(id = 1, bookId = 1, chapterId = 10, orderInChapter = 0, blockType = BlockType.BODY, text = "أول", wordCount = 1),
            Paragraph(id = 2, bookId = 1, chapterId = 10, orderInChapter = 1, blockType = BlockType.BODY, text = "ثاني", wordCount = 1),
            Paragraph(id = 3, bookId = 1, chapterId = 20, orderInChapter = 0, blockType = BlockType.BODY, text = "ثالث", wordCount = 1),
            Paragraph(id = 4, bookId = 1, chapterId = 20, orderInChapter = 1, blockType = BlockType.BODY, text = "رابع", wordCount = 1),
        )
        val stream = BookStreamBuilder.build(book, listOf(PartWithChapters(part, listOf(ch1, ch2))), paras)

        // Scrolling to Chapter 2 banner (index 4) resolves to Ch2 / Paragraph 3
        val midSnap = BookStreamBuilder.resolveScrollSnapshot(stream, firstVisibleItemIndex = 4, lastVisibleItemIndex = 5)
        assertNotNull(midSnap)
        assertEquals(20, midSnap!!.chapter.id)
        assertEquals(3, midSnap.paragraph.id)
        assertTrue(midSnap.bookProgressFraction > 0.5f)

        // Reaching footer marks 100% completion cleanly
        val endSnap = BookStreamBuilder.resolveScrollSnapshot(stream, firstVisibleItemIndex = 6, lastVisibleItemIndex = stream.items.lastIndex)
        assertNotNull(endSnap)
        assertEquals(1.0f, endSnap!!.bookProgressFraction, 0.001f)
        assertEquals(1.0f, endSnap.chapterProgressFraction, 0.001f)
    }
}
