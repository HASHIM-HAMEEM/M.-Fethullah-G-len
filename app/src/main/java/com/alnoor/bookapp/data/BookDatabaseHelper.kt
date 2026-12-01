package com.alnoor.bookapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.alnoor.bookapp.domain.ArabicNormalizer
import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.BookCategory
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Chapter
import com.alnoor.bookapp.domain.model.LibraryMeta
import com.alnoor.bookapp.domain.model.Paragraph
import com.alnoor.bookapp.domain.model.Part
import com.alnoor.bookapp.domain.model.PartWithChapters
import com.alnoor.bookapp.domain.model.SearchHit
import java.io.File
import java.io.FileOutputStream

/**
 * Read-only multi-book SQLite + FTS5 accessor for the bundled offline author library.
 * Atomically unpacks assets/databases/book.db to local storage on first launch / version bump.
 */
class BookDatabaseHelper(private val context: Context) {

    companion object {
        private const val ASSET_DB_PATH = "databases/book.db"
        private const val LOCAL_DB_NAME = "alnoor_library_v3.db"
        private val LEGACY_DB_NAMES = listOf("alnoor_book_v1.db", "alnoor_library_v2.db")
    }

    @Volatile
    private var database: SQLiteDatabase? = null
    private val lock = Any()

    private fun openReadOnly(): SQLiteDatabase {
        database?.let { if (it.isOpen) return it }
        synchronized(lock) {
            database?.let { if (it.isOpen) return it }
            val dbFile = ensureDatabaseCopied()
            val db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            database = db
            return db
        }
    }

    private fun ensureDatabaseCopied(): File {
        val dbFile = context.getDatabasePath(LOCAL_DB_NAME)
        if (dbFile.exists() && dbFile.length() > 100_000L) {
            return dbFile
        }
        dbFile.parentFile?.mkdirs()
        val tempFile = File(dbFile.parentFile, "$LOCAL_DB_NAME.tmp")
        context.assets.open(ASSET_DB_PATH).use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output, bufferSize = 32 * 1024)
                output.fd.sync()
            }
        }
        if (dbFile.exists()) dbFile.delete()
        if (!tempFile.renameTo(dbFile)) {
            tempFile.copyTo(dbFile, overwrite = true)
            tempFile.delete()
        }
        LEGACY_DB_NAMES.forEach { oldName ->
            runCatching { context.getDatabasePath(oldName).delete() }
        }
        return dbFile
    }

    fun getLibraryMeta(): LibraryMeta {
        val db = openReadOnly()
        val map = mutableMapOf<String, String>()
        db.rawQuery("SELECT key, value FROM library_meta", null).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getString(1)
            }
        }
        return LibraryMeta(
            authorAr = map["author_ar"] ?: "محمد فتح الله كولن",
            authorEn = map["author_en"] ?: "M. Fethullah Gülen",
            sourceSite = map["source_site"] ?: "https://gulenarabic.com",
            totalBooks = map["total_books"]?.toIntOrNull() ?: 0,
            availableBooks = map["available_books"]?.toIntOrNull() ?: 0,
            totalWords = map["total_words"]?.toIntOrNull() ?: 0,
        )
    }

    fun getCategories(): List<BookCategory> {
        val db = openReadOnly()
        val list = mutableListOf<BookCategory>()
        db.rawQuery(
            "SELECT id, slug, sort_order, title_ar, title_en FROM categories ORDER BY sort_order",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    BookCategory(
                        id = c.getInt(0),
                        slug = c.getString(1),
                        sortOrder = c.getInt(2),
                        titleAr = c.getString(3),
                        titleEn = c.getString(4),
                    )
                )
            }
        }
        return list
    }

    fun getAllBooks(): List<BookSummary> {
        val db = openReadOnly()
        val list = mutableListOf<BookSummary>()
        db.rawQuery(
            """
            SELECT id, slug, category_id, series_slug, series_title_ar, series_title_en,
                   volume_number, sort_order, title_ar, title_en, subtitle_ar,
                   author_ar, author_en, description_ar, description_en,
                   is_available, total_parts, total_chapters, total_paragraphs,
                   total_words, total_reading_minutes
            FROM books
            ORDER BY sort_order
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    BookSummary(
                        id = c.getInt(0),
                        slug = c.getString(1),
                        categoryId = c.getInt(2),
                        seriesSlug = c.getString(3),
                        seriesTitleAr = c.getString(4),
                        seriesTitleEn = c.getString(5),
                        volumeNumber = c.getInt(6),
                        sortOrder = c.getInt(7),
                        titleAr = c.getString(8),
                        titleEn = c.getString(9),
                        subtitleAr = c.getString(10),
                        authorAr = c.getString(11),
                        authorEn = c.getString(12),
                        descriptionAr = c.getString(13),
                        descriptionEn = c.getString(14),
                        isAvailable = c.getInt(15) == 1,
                        totalParts = c.getInt(16),
                        totalChapters = c.getInt(17),
                        totalParagraphs = c.getInt(18),
                        totalWords = c.getInt(19),
                        totalReadingMinutes = c.getInt(20),
                    )
                )
            }
        }
        return list
    }

    fun getPartsWithChapters(bookId: Int): List<PartWithChapters> {
        val db = openReadOnly()
        val parts = mutableListOf<Part>()
        db.rawQuery(
            "SELECT id, book_id, sort_order, label, title FROM parts WHERE book_id = ? ORDER BY sort_order",
            arrayOf(bookId.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                parts.add(
                    Part(
                        id = c.getInt(0),
                        bookId = c.getInt(1),
                        sortOrder = c.getInt(2),
                        label = c.getString(3),
                        title = c.getString(4),
                    )
                )
            }
        }

        val chaptersByPart = mutableMapOf<Int, MutableList<Chapter>>()
        db.rawQuery(
            """
            SELECT id, book_id, part_id, sort_order, title, word_count, reading_minutes, paragraph_count, first_paragraph_id
            FROM chapters
            WHERE book_id = ?
            ORDER BY sort_order
            """.trimIndent(),
            arrayOf(bookId.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                val chapter = Chapter(
                    id = c.getInt(0),
                    bookId = c.getInt(1),
                    partId = c.getInt(2),
                    sortOrder = c.getInt(3),
                    title = c.getString(4),
                    wordCount = c.getInt(5),
                    readingMinutes = c.getInt(6),
                    paragraphCount = c.getInt(7),
                    firstParagraphId = c.getInt(8),
                )
                chaptersByPart.getOrPut(chapter.partId) { mutableListOf() }.add(chapter)
            }
        }

        return parts.map { part ->
            PartWithChapters(
                part = part,
                chapters = chaptersByPart[part.id].orEmpty(),
            )
        }
    }

    fun getChapterParagraphs(chapterId: Int): List<Paragraph> {
        val db = openReadOnly()
        val list = ArrayList<Paragraph>(96)
        db.rawQuery(
            """
            SELECT id, book_id, chapter_id, order_in_chapter, block_type, text, word_count
            FROM paragraphs
            WHERE chapter_id = ?
            ORDER BY order_in_chapter
            """.trimIndent(),
            arrayOf(chapterId.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Paragraph(
                        id = c.getInt(0),
                        bookId = c.getInt(1),
                        chapterId = c.getInt(2),
                        orderInChapter = c.getInt(3),
                        blockType = BlockType.fromDb(c.getString(4)),
                        text = c.getString(5),
                        wordCount = c.getInt(6),
                    )
                )
            }
        }
        return list
    }

    fun search(rawQuery: String, bookIdFilter: Int? = null, limit: Int = 80): List<SearchHit> {
        val ftsQuery = ArabicNormalizer.buildFtsQuery(rawQuery) ?: return emptyList()
        val db = openReadOnly()
        val results = ArrayList<SearchHit>(32)

        val sql = if (bookIdFilter != null) {
            """
            SELECT p.id, p.book_id, b.title_ar, p.chapter_id, c.title, pt.label, p.order_in_chapter, p.text
            FROM paragraphs_fts f
            JOIN paragraphs p ON p.id = f.rowid
            JOIN books b ON b.id = p.book_id
            JOIN chapters c ON c.id = p.chapter_id
            JOIN parts pt ON pt.id = c.part_id
            WHERE paragraphs_fts MATCH ? AND p.book_id = ?
            ORDER BY bm25(paragraphs_fts), p.id
            LIMIT ?
            """.trimIndent()
        } else {
            """
            SELECT p.id, p.book_id, b.title_ar, p.chapter_id, c.title, pt.label, p.order_in_chapter, p.text
            FROM paragraphs_fts f
            JOIN paragraphs p ON p.id = f.rowid
            JOIN books b ON b.id = p.book_id
            JOIN chapters c ON c.id = p.chapter_id
            JOIN parts pt ON pt.id = c.part_id
            WHERE paragraphs_fts MATCH ?
            ORDER BY bm25(paragraphs_fts), p.id
            LIMIT ?
            """.trimIndent()
        }

        val args = if (bookIdFilter != null) {
            arrayOf(ftsQuery, bookIdFilter.toString(), limit.toString())
        } else {
            arrayOf(ftsQuery, limit.toString())
        }

        try {
            db.rawQuery(sql, args).use { c ->
                while (c.moveToNext()) {
                    val text = c.getString(7)
                    results.add(
                        SearchHit(
                            paragraphId = c.getInt(0),
                            bookId = c.getInt(1),
                            bookTitleAr = c.getString(2),
                            chapterId = c.getInt(3),
                            chapterTitle = c.getString(4),
                            partLabel = c.getString(5),
                            orderInChapter = c.getInt(6),
                            text = text,
                            matchRanges = ArabicNormalizer.findMatchRanges(text, rawQuery),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return results
    }
}
