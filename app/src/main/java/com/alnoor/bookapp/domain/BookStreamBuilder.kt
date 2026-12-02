package com.alnoor.bookapp.domain

import androidx.compose.runtime.Immutable
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Chapter
import com.alnoor.bookapp.domain.model.Paragraph
import com.alnoor.bookapp.domain.model.PartWithChapters

/**
 * Virtualized item inside a continuous single-page full-book reading stream.
 * Every chapter of a book flows seamlessly in one vertical LazyColumn with zero forced breaks.
 */
@Immutable
sealed interface BookStreamItem {
    val stableKey: String

    @Immutable
    data class BookMasthead(
        val book: BookSummary,
    ) : BookStreamItem {
        override val stableKey: String = "book_hdr_${book.id}"
    }

    @Immutable
    data class ChapterBanner(
        val chapter: Chapter,
        val partLabel: String,
        val chapterIndex: Int,
        val totalChapters: Int,
    ) : BookStreamItem {
        override val stableKey: String = "ch_hdr_${chapter.id}"
    }

    @Immutable
    data class ParagraphItem(
        val paragraph: Paragraph,
        val chapter: Chapter,
        val chapterIndex: Int,
        val flatParagraphIndex: Int,
    ) : BookStreamItem {
        override val stableKey: String = "p_${paragraph.id}"
    }

    @Immutable
    data class BookFooter(
        val book: BookSummary,
        val previousBook: BookSummary?,
        val nextBook: BookSummary?,
    ) : BookStreamItem {
        override val stableKey: String = "book_ftr_${book.id}"
    }
}

@Immutable
data class FullBookStream(
    val book: BookSummary,
    val partsWithChapters: List<PartWithChapters>,
    val chapters: List<Chapter>,
    val paragraphs: List<Paragraph>,
    val items: List<BookStreamItem>,
    val itemIndexByChapterId: Map<Int, Int>,
    val itemIndexByParagraphId: Map<Int, Int>,
    val paragraphCountByChapterId: Map<Int, Int>,
    val chapterById: Map<Int, Chapter>,
)

@Immutable
data class BookScrollSnapshot(
    val chapter: Chapter,
    val chapterIndex: Int,
    val paragraph: Paragraph,
    val chapterProgressFraction: Float,
    val bookProgressFraction: Float,
    val remainingBookMinutes: Int,
)

/**
 * Pure-Kotlin builder that flattens an entire book's parts, chapters, and paragraphs
 * into a single continuous virtualized reading stream with O(1) jump indices.
 */
object BookStreamBuilder {

    fun build(
        book: BookSummary,
        partsWithChapters: List<PartWithChapters>,
        allParagraphsOrdered: List<Paragraph>,
        previousBook: BookSummary? = null,
        nextBook: BookSummary? = null,
    ): FullBookStream {
        val chapters = partsWithChapters.flatMap { it.chapters }
        val chapterById = chapters.associateBy { it.id }
        val partLabelByChapterId = HashMap<Int, String>(chapters.size * 2)
        for (pwc in partsWithChapters) {
            for (ch in pwc.chapters) {
                partLabelByChapterId[ch.id] = pwc.part.label
            }
        }

        val paragraphsByChapter = allParagraphsOrdered.groupBy { it.chapterId }
        val items = ArrayList<BookStreamItem>(allParagraphsOrdered.size + chapters.size + 2)
        val flatParagraphs = ArrayList<Paragraph>(allParagraphsOrdered.size)
        val itemIndexByChapterId = HashMap<Int, Int>(chapters.size * 2)
        val itemIndexByParagraphId = HashMap<Int, Int>(allParagraphsOrdered.size * 2)
        val paragraphCountByChapterId = HashMap<Int, Int>(chapters.size * 2)

        items.add(BookStreamItem.BookMasthead(book = book))

        chapters.forEachIndexed { chIdx, chapter ->
            val chParas = paragraphsByChapter[chapter.id].orEmpty()
            paragraphCountByChapterId[chapter.id] = chParas.size
            itemIndexByChapterId[chapter.id] = items.size
            items.add(
                BookStreamItem.ChapterBanner(
                    chapter = chapter,
                    partLabel = partLabelByChapterId[chapter.id].orEmpty(),
                    chapterIndex = chIdx,
                    totalChapters = chapters.size,
                )
            )
            for (p in chParas) {
                val flatIdx = flatParagraphs.size
                flatParagraphs.add(p)
                itemIndexByParagraphId[p.id] = items.size
                items.add(
                    BookStreamItem.ParagraphItem(
                        paragraph = p,
                        chapter = chapter,
                        chapterIndex = chIdx,
                        flatParagraphIndex = flatIdx,
                    )
                )
            }
        }

        items.add(
            BookStreamItem.BookFooter(
                book = book,
                previousBook = previousBook,
                nextBook = nextBook,
            )
        )

        return FullBookStream(
            book = book,
            partsWithChapters = partsWithChapters,
            chapters = chapters,
            paragraphs = flatParagraphs,
            items = items,
            itemIndexByChapterId = itemIndexByChapterId,
            itemIndexByParagraphId = itemIndexByParagraphId,
            paragraphCountByChapterId = paragraphCountByChapterId,
            chapterById = chapterById,
        )
    }

    /**
     * Resolves current chapter, paragraph, per-chapter completion fraction, and whole-book
     * progress from the current LazyColumn viewport indices.
     */
    fun resolveScrollSnapshot(
        stream: FullBookStream,
        firstVisibleItemIndex: Int,
        lastVisibleItemIndex: Int,
    ): BookScrollSnapshot? {
        if (stream.items.isEmpty() || stream.paragraphs.isEmpty()) return null
        val safeFirst = firstVisibleItemIndex.coerceIn(0, stream.items.lastIndex)
        val atEnd = lastVisibleItemIndex >= stream.items.lastIndex - 1

        // Find the nearest paragraph item at or after safeFirst (falling back backwards if on footer)
        var targetParaItem: BookStreamItem.ParagraphItem? = null
        for (i in safeFirst..stream.items.lastIndex) {
            val item = stream.items[i]
            if (item is BookStreamItem.ParagraphItem) {
                targetParaItem = item
                break
            }
        }
        if (targetParaItem == null) {
            for (i in safeFirst downTo 0) {
                val item = stream.items[i]
                if (item is BookStreamItem.ParagraphItem) {
                    targetParaItem = item
                    break
                }
            }
        }
        val pItem = targetParaItem ?: return null

        val chCount = (stream.paragraphCountByChapterId[pItem.chapter.id] ?: 1).coerceAtLeast(1)
        val chapterFraction = if (atEnd) {
            1f
        } else {
            ((pItem.paragraph.orderInChapter + 1).toFloat() / chCount.toFloat()).coerceIn(0f, 1f)
        }

        val totalParas = stream.paragraphs.size.coerceAtLeast(1)
        val bookFraction = if (atEnd) {
            1f
        } else {
            (pItem.flatParagraphIndex.toFloat() / (totalParas - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        }

        val totalBookMinutes = stream.book.totalReadingMinutes.coerceAtLeast(
            stream.chapters.sumOf { it.readingMinutes }.coerceAtLeast(1)
        )
        val remainingMinutes = ((1f - bookFraction) * totalBookMinutes).toInt().coerceAtLeast(1)

        return BookScrollSnapshot(
            chapter = pItem.chapter,
            chapterIndex = pItem.chapterIndex,
            paragraph = pItem.paragraph,
            chapterProgressFraction = chapterFraction,
            bookProgressFraction = bookFraction,
            remainingBookMinutes = remainingMinutes,
        )
    }

    /**
     * Resolves the LazyColumn scroll target index for a requested chapterId and/or paragraphId.
     */
    fun resolveTargetItemIndex(
        stream: FullBookStream,
        chapterId: Int?,
        paragraphId: Int?,
    ): Int {
        if (paragraphId != null) {
            stream.itemIndexByParagraphId[paragraphId]?.let { return it }
        }
        if (chapterId != null) {
            stream.itemIndexByChapterId[chapterId]?.let { return it }
        }
        return 0
    }
}
