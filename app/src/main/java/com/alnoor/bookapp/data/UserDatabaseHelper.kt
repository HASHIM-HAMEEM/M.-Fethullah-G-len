package com.alnoor.bookapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.alnoor.bookapp.domain.model.Bookmark
import com.alnoor.bookapp.domain.model.CloudBookmark
import com.alnoor.bookapp.domain.model.CloudHighlight
import com.alnoor.bookapp.domain.model.CloudReadingProgress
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
        private const val DB_VERSION = 5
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
        createReadingSessionsTable(db)
        createCloudUserTables(db)
    }

    private fun createCloudUserTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cloud_bookmarks (
                text_id INTEGER PRIMARY KEY NOT NULL,
                edition_id INTEGER NOT NULL,
                edition_title TEXT NOT NULL,
                edition_language TEXT NOT NULL DEFAULT 'ar',
                section_id INTEGER NOT NULL,
                section_position INTEGER NOT NULL DEFAULT 1,
                section_title TEXT NOT NULL DEFAULT '',
                text_position INTEGER NOT NULL DEFAULT 1,
                excerpt TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cloud_bookmarks_edition ON cloud_bookmarks(edition_id, created_at DESC)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cloud_highlights (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                text_id INTEGER NOT NULL,
                edition_id INTEGER NOT NULL,
                edition_title TEXT NOT NULL,
                edition_language TEXT NOT NULL DEFAULT 'ar',
                section_id INTEGER NOT NULL,
                section_position INTEGER NOT NULL DEFAULT 1,
                section_title TEXT NOT NULL DEFAULT '',
                text_position INTEGER NOT NULL DEFAULT 1,
                start_char INTEGER NOT NULL DEFAULT 0,
                end_char INTEGER NOT NULL DEFAULT 2147483647,
                excerpt TEXT NOT NULL,
                color TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cloud_highlights_edition ON cloud_highlights(edition_id, created_at DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cloud_highlights_text ON cloud_highlights(text_id)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cloud_reading_progress (
                edition_id INTEGER PRIMARY KEY NOT NULL,
                edition_title TEXT NOT NULL,
                edition_language TEXT NOT NULL DEFAULT 'ar',
                cover_url TEXT,
                section_id INTEGER NOT NULL,
                section_position INTEGER NOT NULL DEFAULT 1,
                section_title TEXT NOT NULL DEFAULT '',
                total_sections INTEGER NOT NULL DEFAULT 1,
                text_position INTEGER NOT NULL DEFAULT 1,
                chapter_progress REAL NOT NULL DEFAULT 0.0,
                recording_id TEXT,
                audio_position_ms INTEGER NOT NULL DEFAULT 0,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cloud_completed_sections (
                edition_id INTEGER NOT NULL,
                section_id INTEGER PRIMARY KEY NOT NULL,
                completed_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createReadingSessionsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_reading_sessions (
                date_key TEXT NOT NULL,
                book_id INTEGER NOT NULL,
                seconds_read INTEGER NOT NULL DEFAULT 0,
                updated_at INTEGER NOT NULL,
                PRIMARY KEY (date_key, book_id)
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
        if (oldVersion < 3) {
            createReadingSessionsTable(db)
        }
        if (oldVersion < 4) {
            createCloudUserTables(db)
        } else if (oldVersion < 5) {
            // Migrate v4 single-per-paragraph cloud_highlights -> v5 multi-span exact character range highlights
            db.execSQL("ALTER TABLE cloud_highlights RENAME TO cloud_highlights_v4")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS cloud_highlights (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    text_id INTEGER NOT NULL,
                    edition_id INTEGER NOT NULL,
                    edition_title TEXT NOT NULL,
                    edition_language TEXT NOT NULL DEFAULT 'ar',
                    section_id INTEGER NOT NULL,
                    section_position INTEGER NOT NULL DEFAULT 1,
                    section_title TEXT NOT NULL DEFAULT '',
                    text_position INTEGER NOT NULL DEFAULT 1,
                    start_char INTEGER NOT NULL DEFAULT 0,
                    end_char INTEGER NOT NULL DEFAULT 2147483647,
                    excerpt TEXT NOT NULL,
                    color TEXT NOT NULL,
                    note TEXT NOT NULL DEFAULT '',
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO cloud_highlights (
                    text_id, edition_id, edition_title, edition_language, section_id,
                    section_position, section_title, text_position, start_char, end_char,
                    excerpt, color, note, created_at
                )
                SELECT text_id, edition_id, edition_title, edition_language, section_id,
                       section_position, section_title, text_position, 0, 2147483647,
                       excerpt, color, note, created_at
                FROM cloud_highlights_v4
                """.trimIndent()
            )
            db.execSQL("DROP TABLE IF EXISTS cloud_highlights_v4")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_cloud_highlights_edition ON cloud_highlights(edition_id, created_at DESC)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_cloud_highlights_text ON cloud_highlights(text_id)")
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

    /**
     * API-24-safe atomic increment of daily reading time per (date_key, book_id).
     */
    fun addReadingSeconds(dateKey: String, bookId: Int, deltaSeconds: Int) {
        if (deltaSeconds <= 0) return
        val now = System.currentTimeMillis()
        val db = writableDatabase
        db.beginTransaction()
        try {
            var existing = -1
            db.rawQuery(
                "SELECT seconds_read FROM daily_reading_sessions WHERE date_key = ? AND book_id = ?",
                arrayOf(dateKey, bookId.toString()),
            ).use { c ->
                if (c.moveToFirst()) existing = c.getInt(0)
            }
            if (existing >= 0) {
                val values = ContentValues().apply {
                    put("seconds_read", existing + deltaSeconds)
                    put("updated_at", now)
                }
                db.update(
                    "daily_reading_sessions",
                    values,
                    "date_key = ? AND book_id = ?",
                    arrayOf(dateKey, bookId.toString()),
                )
            } else {
                val values = ContentValues().apply {
                    put("date_key", dateKey)
                    put("book_id", bookId)
                    put("seconds_read", deltaSeconds)
                    put("updated_at", now)
                }
                db.insert("daily_reading_sessions", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getTotalSecondsByDate(): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        readableDatabase.rawQuery(
            "SELECT date_key, SUM(seconds_read) FROM daily_reading_sessions GROUP BY date_key",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getInt(1)
            }
        }
        return map
    }

    fun getTotalSecondsByBook(): Map<Int, Int> {
        val map = mutableMapOf<Int, Int>()
        readableDatabase.rawQuery(
            "SELECT book_id, SUM(seconds_read) FROM daily_reading_sessions GROUP BY book_id",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                map[c.getInt(0)] = c.getInt(1)
            }
        }
        return map
    }

    // =========================================================================
    // Cloud Library Bookmarks, Highlights & Exact Reading / Audio Progress
    // =========================================================================

    fun getAllCloudBookmarks(): List<CloudBookmark> {
        val list = mutableListOf<CloudBookmark>()
        readableDatabase.rawQuery(
            """
            SELECT text_id, edition_id, edition_title, edition_language, section_id,
                   section_position, section_title, text_position, excerpt, created_at
            FROM cloud_bookmarks
            ORDER BY created_at DESC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CloudBookmark(
                        textId = c.getLong(0),
                        editionId = c.getLong(1),
                        editionTitle = c.getString(2),
                        editionLanguage = c.getString(3),
                        sectionId = c.getLong(4),
                        sectionPosition = c.getInt(5),
                        sectionTitle = c.getString(6),
                        textPosition = c.getInt(7),
                        excerpt = c.getString(8),
                        createdAt = c.getLong(9),
                    )
                )
            }
        }
        return list
    }

    fun toggleCloudBookmark(
        editionId: Long,
        editionTitle: String,
        editionLanguage: String,
        sectionId: Long,
        sectionPosition: Int,
        sectionTitle: String,
        textId: Long,
        textPosition: Int,
        excerpt: String,
    ): Boolean {
        val db = writableDatabase
        val deleted = db.delete("cloud_bookmarks", "text_id = ?", arrayOf(textId.toString()))
        if (deleted > 0) return false
        val values = ContentValues().apply {
            put("text_id", textId)
            put("edition_id", editionId)
            put("edition_title", editionTitle)
            put("edition_language", editionLanguage)
            put("section_id", sectionId)
            put("section_position", sectionPosition)
            put("section_title", sectionTitle)
            put("text_position", textPosition)
            put("excerpt", excerpt.take(240))
            put("created_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict("cloud_bookmarks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        return true
    }

    fun deleteCloudBookmark(textId: Long) {
        writableDatabase.delete("cloud_bookmarks", "text_id = ?", arrayOf(textId.toString()))
    }

    fun getAllCloudHighlights(): List<CloudHighlight> {
        val list = mutableListOf<CloudHighlight>()
        readableDatabase.rawQuery(
            """
            SELECT id, text_id, edition_id, edition_title, edition_language, section_id,
                   section_position, section_title, text_position, start_char, end_char,
                   excerpt, color, note, created_at
            FROM cloud_highlights
            ORDER BY created_at DESC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CloudHighlight(
                        id = c.getLong(0),
                        textId = c.getLong(1),
                        editionId = c.getLong(2),
                        editionTitle = c.getString(3),
                        editionLanguage = c.getString(4),
                        sectionId = c.getLong(5),
                        sectionPosition = c.getInt(6),
                        sectionTitle = c.getString(7),
                        textPosition = c.getInt(8),
                        startChar = c.getInt(9),
                        endChar = c.getInt(10),
                        excerpt = c.getString(11),
                        color = HighlightColor.fromKey(c.getString(12)),
                        note = c.getString(13),
                        createdAt = c.getLong(14),
                    )
                )
            }
        }
        return list
    }

    fun upsertCloudHighlight(
        highlightId: Long? = null,
        editionId: Long,
        editionTitle: String,
        editionLanguage: String,
        sectionId: Long,
        sectionPosition: Int,
        sectionTitle: String,
        textId: Long,
        textPosition: Int,
        startChar: Int,
        endChar: Int,
        excerpt: String,
        color: HighlightColor,
        note: String,
    ): Long {
        val db = writableDatabase
        val safeStart = startChar.coerceAtLeast(0)
        val safeEnd = endChar.coerceAtLeast(safeStart)
        val values = ContentValues().apply {
            put("text_id", textId)
            put("edition_id", editionId)
            put("edition_title", editionTitle)
            put("edition_language", editionLanguage)
            put("section_id", sectionId)
            put("section_position", sectionPosition)
            put("section_title", sectionTitle)
            put("text_position", textPosition)
            put("start_char", safeStart)
            put("end_char", safeEnd)
            put("excerpt", excerpt.take(400))
            put("color", color.key)
            put("note", note.trim())
            put("created_at", System.currentTimeMillis())
        }
        if (highlightId != null && highlightId > 0L) {
            val updated = db.update("cloud_highlights", values, "id = ?", arrayOf(highlightId.toString()))
            if (updated > 0) return highlightId
        }
        // Check if an identical span already exists on this paragraph to prevent accidental duplicates
        var existingId = -1L
        db.rawQuery(
            "SELECT id FROM cloud_highlights WHERE text_id = ? AND start_char = ? AND end_char = ? LIMIT 1",
            arrayOf(textId.toString(), safeStart.toString(), safeEnd.toString()),
        ).use { c ->
            if (c.moveToFirst()) existingId = c.getLong(0)
        }
        if (existingId > 0L) {
            db.update("cloud_highlights", values, "id = ?", arrayOf(existingId.toString()))
            return existingId
        }
        return db.insert("cloud_highlights", null, values)
    }

    fun deleteCloudHighlight(highlightId: Long) {
        writableDatabase.delete("cloud_highlights", "id = ?", arrayOf(highlightId.toString()))
    }

    fun getAllCloudReadingProgress(): Map<Long, CloudReadingProgress> {
        val completedByEdition = mutableMapOf<Long, MutableSet<Long>>()
        readableDatabase.rawQuery("SELECT edition_id, section_id FROM cloud_completed_sections", null).use { c ->
            while (c.moveToNext()) {
                completedByEdition.getOrPut(c.getLong(0)) { mutableSetOf() }.add(c.getLong(1))
            }
        }
        val map = mutableMapOf<Long, CloudReadingProgress>()
        readableDatabase.rawQuery(
            """
            SELECT edition_id, edition_title, edition_language, cover_url, section_id,
                   section_position, section_title, total_sections, text_position,
                   chapter_progress, recording_id, audio_position_ms, updated_at
            FROM cloud_reading_progress
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val edId = c.getLong(0)
                map[edId] = CloudReadingProgress(
                    editionId = edId,
                    editionTitle = c.getString(1),
                    editionLanguage = c.getString(2),
                    coverUrl = if (c.isNull(3)) null else c.getString(3),
                    sectionId = c.getLong(4),
                    sectionPosition = c.getInt(5),
                    sectionTitle = c.getString(6),
                    totalSections = c.getInt(7),
                    textPosition = c.getInt(8),
                    chapterProgressFraction = c.getFloat(9),
                    recordingId = if (c.isNull(10)) null else c.getString(10),
                    audioPositionMs = c.getLong(11),
                    completedSectionIds = completedByEdition[edId].orEmpty(),
                    updatedAt = c.getLong(12),
                )
            }
        }
        return map
    }

    fun saveCloudReadingProgress(
        editionId: Long,
        editionTitle: String,
        editionLanguage: String,
        coverUrl: String?,
        sectionId: Long,
        sectionPosition: Int,
        sectionTitle: String,
        totalSections: Int,
        textPosition: Int,
        chapterProgressFraction: Float,
        recordingId: String? = null,
        audioPositionMs: Long? = null,
        markSectionComplete: Boolean = false,
    ) {
        val now = System.currentTimeMillis()
        val db = writableDatabase
        db.beginTransaction()
        try {
            var prevRecId: String? = null
            var prevAudioPos = 0L
            var prevSectionId = -1L
            db.rawQuery(
                "SELECT section_id, recording_id, audio_position_ms FROM cloud_reading_progress WHERE edition_id = ? LIMIT 1",
                arrayOf(editionId.toString()),
            ).use { c ->
                if (c.moveToFirst()) {
                    prevSectionId = c.getLong(0)
                    prevRecId = if (c.isNull(1)) null else c.getString(1)
                    prevAudioPos = c.getLong(2)
                }
            }

            val resolvedRecId = when {
                recordingId != null -> recordingId
                prevSectionId == sectionId -> prevRecId
                else -> null
            }
            val resolvedAudioPos = when {
                audioPositionMs != null -> audioPositionMs.coerceAtLeast(0L)
                prevSectionId == sectionId -> prevAudioPos
                else -> 0L
            }

            val values = ContentValues().apply {
                put("edition_id", editionId)
                put("edition_title", editionTitle)
                put("edition_language", editionLanguage)
                put("cover_url", coverUrl)
                put("section_id", sectionId)
                put("section_position", sectionPosition)
                put("section_title", sectionTitle)
                put("total_sections", totalSections.coerceAtLeast(1))
                put("text_position", textPosition.coerceAtLeast(1))
                put("chapter_progress", chapterProgressFraction.coerceIn(0f, 1f))
                put("recording_id", resolvedRecId)
                put("audio_position_ms", resolvedAudioPos)
                put("updated_at", now)
            }
            db.insertWithOnConflict("cloud_reading_progress", null, values, SQLiteDatabase.CONFLICT_REPLACE)

            if (markSectionComplete) {
                val doneValues = ContentValues().apply {
                    put("edition_id", editionId)
                    put("section_id", sectionId)
                    put("completed_at", now)
                }
                db.insertWithOnConflict("cloud_completed_sections", null, doneValues, SQLiteDatabase.CONFLICT_IGNORE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateCloudAudioResumePosition(
        editionId: Long,
        sectionId: Long,
        recordingId: String,
        audioPositionMs: Long,
    ) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("recording_id", recordingId)
            put("audio_position_ms", audioPositionMs.coerceAtLeast(0L))
            put("updated_at", System.currentTimeMillis())
        }
        db.update(
            "cloud_reading_progress",
            values,
            "edition_id = ? AND section_id = ?",
            arrayOf(editionId.toString(), sectionId.toString()),
        )
    }

    fun markCloudSectionCompleted(editionId: Long, sectionId: Long) {
        val values = ContentValues().apply {
            put("edition_id", editionId)
            put("section_id", sectionId)
            put("completed_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("cloud_completed_sections", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }
}
