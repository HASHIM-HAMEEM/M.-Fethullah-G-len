package com.alnoor.bookapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.alnoor.bookapp.domain.model.Bookmark
import com.alnoor.bookapp.domain.model.Highlight
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.ReadingProgress

/**
 * Local WAL-mode SQLite store for multi-book user annotations:
 * per-book reading progress, chapter completion, bookmarks, and color-coded highlights.
 */
class UserDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "alnoor_user_data.db"
        private const val DB_VERSION = 2
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE bookmarks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                book_id INTEGER NOT NULL DEFAULT 1,
                book_title TEXT NOT NULL DEFAULT 'النور الخالد',
                paragraph_id INTEGER NOT NULL UNIQUE,
                chapter_id INTEGER NOT NULL,
                chapter_title TEXT NOT NULL,
                excerpt TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE highlights (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                book_id INTEGER NOT NULL DEFAULT 1,
                book_title TEXT NOT NULL DEFAULT 'النور الخالد',
                paragraph_id INTEGER NOT NULL UNIQUE,
                chapter_id INTEGER NOT NULL,
                chapter_title TEXT NOT NULL,
                excerpt TEXT NOT NULL,
                color TEXT NOT NULL,
                note TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE book_reading_progress (
                book_id INTEGER PRIMARY KEY NOT NULL,
                chapter_id INTEGER NOT NULL,
                paragraph_id INTEGER NOT NULL,
                paragraph_order INTEGER NOT NULL,
                chapter_progress REAL NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE completed_chapters (
                book_id INTEGER NOT NULL DEFAULT 1,
                chapter_id INTEGER PRIMARY KEY NOT NULL,
                completed_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE bookmarks ADD COLUMN book_id INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE bookmarks ADD COLUMN book_title TEXT NOT NULL DEFAULT 'النور الخالد'")
            db.execSQL("ALTER TABLE highlights ADD COLUMN book_id INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE highlights ADD COLUMN book_title TEXT NOT NULL DEFAULT 'النور الخالد'")
            db.execSQL("ALTER TABLE completed_chapters ADD COLUMN book_id INTEGER NOT NULL DEFAULT 1")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS book_reading_progress (
                    book_id INTEGER PRIMARY KEY NOT NULL,
                    chapter_id INTEGER NOT NULL,
                    paragraph_id INTEGER NOT NULL,
                    paragraph_order INTEGER NOT NULL,
                    chapter_progress REAL NOT NULL,
                    updated_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            // Migrate legacy single-book reading_progress row -> book_id = 1
            try {
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO book_reading_progress (
                        book_id, chapter_id, paragraph_id, paragraph_order, chapter_progress, updated_at
                    )
                    SELECT 1, chapter_id, paragraph_id, paragraph_order, chapter_progress, updated_at
                    FROM reading_progress WHERE id = 1
                    """.trimIndent()
                )
            } catch (_: Exception) {
                // Ignore if legacy table doesn't exist
            }
        }
    }

    fun getAllBookmarks(): List<Bookmark> {
        val list = mutableListOf<Bookmark>()
        readableDatabase.rawQuery(
            "SELECT id, book_id, book_title, paragraph_id, chapter_id, chapter_title, excerpt, created_at FROM bookmarks ORDER BY created_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Bookmark(
                        id = c.getLong(0),
                        bookId = c.getInt(1),
                        bookTitle = c.getString(2),
                        paragraphId = c.getInt(3),
                        chapterId = c.getInt(4),
                        chapterTitle = c.getString(5),
                        excerpt = c.getString(6),
                        createdAt = c.getLong(7),
                    )
                )
            }
        }
        return list
    }

    fun toggleBookmark(
        bookId: Int,
        bookTitle: String,
        paragraphId: Int,
        chapterId: Int,
        chapterTitle: String,
        excerpt: String,
    ): Boolean {
        val db = writableDatabase
        val deleted = db.delete("bookmarks", "paragraph_id = ?", arrayOf(paragraphId.toString()))
        if (deleted > 0) return false
        val values = ContentValues().apply {
            put("book_id", bookId)
            put("book_title", bookTitle)
            put("paragraph_id", paragraphId)
            put("chapter_id", chapterId)
            put("chapter_title", chapterTitle)
            put("excerpt", excerpt.take(180))
            put("created_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict("bookmarks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        return true
    }

    fun deleteBookmark(paragraphId: Int) {
        writableDatabase.delete("bookmarks", "paragraph_id = ?", arrayOf(paragraphId.toString()))
    }

    fun getAllHighlights(): List<Highlight> {
        val list = mutableListOf<Highlight>()
        readableDatabase.rawQuery(
            "SELECT id, book_id, book_title, paragraph_id, chapter_id, chapter_title, excerpt, color, note, created_at FROM highlights ORDER BY created_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Highlight(
                        id = c.getLong(0),
                        bookId = c.getInt(1),
                        bookTitle = c.getString(2),
                        paragraphId = c.getInt(3),
                        chapterId = c.getInt(4),
                        chapterTitle = c.getString(5),
                        excerpt = c.getString(6),
                        color = HighlightColor.fromKey(c.getString(7)),
                        note = c.getString(8),
                        createdAt = c.getLong(9),
                    )
                )
            }
        }
        return list
    }

    fun upsertHighlight(
        bookId: Int,
        bookTitle: String,
        paragraphId: Int,
        chapterId: Int,
        chapterTitle: String,
        excerpt: String,
        color: HighlightColor,
        note: String,
    ) {
        val values = ContentValues().apply {
            put("book_id", bookId)
            put("book_title", bookTitle)
            put("paragraph_id", paragraphId)
            put("chapter_id", chapterId)
            put("chapter_title", chapterTitle)
            put("excerpt", excerpt.take(220))
            put("color", color.key)
            put("note", note.trim())
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("highlights", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteHighlight(paragraphId: Int) {
        writableDatabase.delete("highlights", "paragraph_id = ?", arrayOf(paragraphId.toString()))
    }

    fun getAllReadingProgress(): Map<Int, ReadingProgress> {
        val completedByBook = mutableMapOf<Int, MutableSet<Int>>()
        readableDatabase.rawQuery("SELECT book_id, chapter_id FROM completed_chapters", null).use { c ->
            while (c.moveToNext()) {
                completedByBook.getOrPut(c.getInt(0)) { mutableSetOf() }.add(c.getInt(1))
            }
        }

        val map = mutableMapOf<Int, ReadingProgress>()
        readableDatabase.rawQuery(
            "SELECT book_id, chapter_id, paragraph_id, paragraph_order, chapter_progress, updated_at FROM book_reading_progress",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val bid = c.getInt(0)
                map[bid] = ReadingProgress(
                    bookId = bid,
                    chapterId = c.getInt(1),
                    paragraphId = c.getInt(2),
                    paragraphOrder = c.getInt(3),
                    chapterProgressFraction = c.getFloat(4),
                    completedChapterIds = completedByBook[bid].orEmpty(),
                    updatedAt = c.getLong(5),
                )
            }
        }

        // Ensure books with only completed chapters still appear in map
        for ((bid, done) in completedByBook) {
            if (bid !in map) {
                map[bid] = ReadingProgress(bookId = bid, completedChapterIds = done)
            }
        }
        return map
    }

    fun saveReadingProgress(
        bookId: Int,
        chapterId: Int,
        paragraphId: Int,
        paragraphOrder: Int,
        chapterProgressFraction: Float,
        markChapterComplete: Boolean,
    ) {
        val now = System.currentTimeMillis()
        val db = writableDatabase
        val values = ContentValues().apply {
            put("book_id", bookId)
            put("chapter_id", chapterId)
            put("paragraph_id", paragraphId)
            put("paragraph_order", paragraphOrder)
            put("chapter_progress", chapterProgressFraction.coerceIn(0f, 1f))
            put("updated_at", now)
        }
        db.insertWithOnConflict("book_reading_progress", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        if (markChapterComplete) {
            val completeValues = ContentValues().apply {
                put("book_id", bookId)
                put("chapter_id", chapterId)
                put("completed_at", now)
            }
            db.insertWithOnConflict("completed_chapters", null, completeValues, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }
}
