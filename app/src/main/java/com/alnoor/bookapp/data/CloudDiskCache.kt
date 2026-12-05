package com.alnoor.bookapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Persistent on-device SQLite cache for all fetched library payloads (catalog pages,
 * book tables of contents, chapter texts, audio link metadata, and audiobook playlists).
 *
 * Ensures instant startup from device storage and seamless offline reading after content
 * has been fetched online once, without exposing any cloud/offline split to the reader.
 */
class CloudDiskCache(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION,
) {
    data class CacheEntry(
        val payload: String,
        val updatedAtMs: Long,
    )

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS api_cache (
                cache_key TEXT PRIMARY KEY,
                payload TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_api_cache_updated ON api_cache(updated_at)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS api_cache")
        onCreate(db)
    }

    fun get(key: String): CacheEntry? = runCatching {
        readableDatabase.rawQuery(
            "SELECT payload, updated_at FROM api_cache WHERE cache_key = ? LIMIT 1",
            arrayOf(key),
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                CacheEntry(
                    payload = cursor.getString(0),
                    updatedAtMs = cursor.getLong(1),
                )
            } else {
                null
            }
        }
    }.getOrNull()

    fun put(key: String, payload: String, nowMs: Long = System.currentTimeMillis()) {
        runCatching {
            val values = ContentValues().apply {
                put("cache_key", key)
                put("payload", payload)
                put("updated_at", nowMs)
            }
            writableDatabase.insertWithOnConflict(
                "api_cache",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
    }

    fun hasKey(key: String): Boolean = runCatching {
        readableDatabase.rawQuery(
            "SELECT 1 FROM api_cache WHERE cache_key = ? LIMIT 1",
            arrayOf(key),
        ).use { c -> c.moveToFirst() }
    }.getOrDefault(false)

    fun delete(key: String) {
        runCatching {
            writableDatabase.delete("api_cache", "cache_key = ?", arrayOf(key))
        }
    }

    fun getKeysWithPrefix(prefix: String): Set<String> = runCatching {
        val result = mutableSetOf<String>()
        readableDatabase.rawQuery(
            "SELECT cache_key FROM api_cache WHERE cache_key LIKE ?",
            arrayOf("$prefix%"),
        ).use { c ->
            while (c.moveToNext()) {
                result.add(c.getString(0))
            }
        }
        result
    }.getOrDefault(emptySet())

    fun getOfflineDownloadedEditionIds(): Set<Long> =
        getKeysWithPrefix("offline_edition:")
            .mapNotNull { it.removePrefix("offline_edition:").toLongOrNull() }
            .toSet()

    fun markEditionOfflineDownloaded(editionId: Long) {
        put("offline_edition:$editionId", System.currentTimeMillis().toString())
    }

    fun clearEditionOfflineMark(editionId: Long) {
        delete("offline_edition:$editionId")
    }

    fun countCachedSections(): Int = runCatching {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM api_cache WHERE cache_key LIKE 'section_texts_v2:%' OR cache_key LIKE 'section_texts:%'",
            null,
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
    }.getOrDefault(0)

    fun clearAll() {
        runCatching {
            writableDatabase.delete("api_cache", null, null)
        }
    }

    companion object {
        private const val DB_NAME = "gulen_library_cache_v1.db"
        private const val DB_VERSION = 1
    }
}
