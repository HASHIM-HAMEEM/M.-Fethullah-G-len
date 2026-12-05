package com.alnoor.bookapp.data

import com.alnoor.bookapp.domain.model.CloudBookmark
import com.alnoor.bookapp.domain.model.CloudHighlight
import com.alnoor.bookapp.domain.model.CloudReadingProgress
import com.alnoor.bookapp.domain.model.HighlightColor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Reactive local persistence repository for all cloud-library user annotations
 * (bookmarks, highlights + notes) and exact reading / audio resume progress.
 */
class CloudUserRepository(
    private val userDb: UserDatabaseHelper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _bookmarks = MutableStateFlow<List<CloudBookmark>>(emptyList())
    val bookmarks: StateFlow<List<CloudBookmark>> = _bookmarks.asStateFlow()

    private val _highlights = MutableStateFlow<List<CloudHighlight>>(emptyList())
    val highlights: StateFlow<List<CloudHighlight>> = _highlights.asStateFlow()

    private val _progressByEdition = MutableStateFlow<Map<Long, CloudReadingProgress>>(emptyMap())
    val progressByEdition: StateFlow<Map<Long, CloudReadingProgress>> = _progressByEdition.asStateFlow()

    suspend fun warmUp() = withContext(ioDispatcher) {
        _bookmarks.value = userDb.getAllCloudBookmarks()
        _highlights.value = userDb.getAllCloudHighlights()
        _progressByEdition.value = userDb.getAllCloudReadingProgress()
    }

    fun getProgressSnapshot(editionId: Long): CloudReadingProgress? =
        _progressByEdition.value[editionId]

    suspend fun toggleBookmark(
        editionId: Long,
        editionTitle: String,
        editionLanguage: String,
        sectionId: Long,
        sectionPosition: Int,
        sectionTitle: String,
        textId: Long,
        textPosition: Int,
        excerpt: String,
    ): Boolean = withContext(ioDispatcher) {
        val added = userDb.toggleCloudBookmark(
            editionId = editionId,
            editionTitle = editionTitle,
            editionLanguage = editionLanguage,
            sectionId = sectionId,
            sectionPosition = sectionPosition,
            sectionTitle = sectionTitle,
            textId = textId,
            textPosition = textPosition,
            excerpt = excerpt,
        )
        _bookmarks.value = userDb.getAllCloudBookmarks()
        added
    }

    suspend fun deleteBookmark(textId: Long) = withContext(ioDispatcher) {
        userDb.deleteCloudBookmark(textId)
        _bookmarks.value = userDb.getAllCloudBookmarks()
    }

    suspend fun upsertHighlight(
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
    ): Long = withContext(ioDispatcher) {
        val id = userDb.upsertCloudHighlight(
            highlightId = highlightId,
            editionId = editionId,
            editionTitle = editionTitle,
            editionLanguage = editionLanguage,
            sectionId = sectionId,
            sectionPosition = sectionPosition,
            sectionTitle = sectionTitle,
            textId = textId,
            textPosition = textPosition,
            startChar = startChar,
            endChar = endChar,
            excerpt = excerpt,
            color = color,
            note = note,
        )
        _highlights.value = userDb.getAllCloudHighlights()
        id
    }

    suspend fun deleteHighlight(highlightId: Long) = withContext(ioDispatcher) {
        userDb.deleteCloudHighlight(highlightId)
        _highlights.value = userDb.getAllCloudHighlights()
    }

    suspend fun saveReadingProgress(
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
    ) = withContext(ioDispatcher) {
        userDb.saveCloudReadingProgress(
            editionId = editionId,
            editionTitle = editionTitle,
            editionLanguage = editionLanguage,
            coverUrl = coverUrl,
            sectionId = sectionId,
            sectionPosition = sectionPosition,
            sectionTitle = sectionTitle,
            totalSections = totalSections,
            textPosition = textPosition,
            chapterProgressFraction = chapterProgressFraction,
            recordingId = recordingId,
            audioPositionMs = audioPositionMs,
            markSectionComplete = markSectionComplete,
        )
        _progressByEdition.value = userDb.getAllCloudReadingProgress()
    }

    suspend fun updateAudioResumePosition(
        editionId: Long,
        sectionId: Long,
        recordingId: String,
        audioPositionMs: Long,
    ) = withContext(ioDispatcher) {
        userDb.updateCloudAudioResumePosition(
            editionId = editionId,
            sectionId = sectionId,
            recordingId = recordingId,
            audioPositionMs = audioPositionMs,
        )
        _progressByEdition.value = userDb.getAllCloudReadingProgress()
    }

    suspend fun markSectionCompleted(editionId: Long, sectionId: Long) = withContext(ioDispatcher) {
        userDb.markCloudSectionCompleted(editionId, sectionId)
        _progressByEdition.value = userDb.getAllCloudReadingProgress()
    }
}
