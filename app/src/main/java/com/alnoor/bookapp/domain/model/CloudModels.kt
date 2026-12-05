package com.alnoor.bookapp.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class CloudSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochMs: Long,
    val userId: String,
    val email: String,
) {
    fun isExpiredOrNearExpiry(nowEpochMs: Long = System.currentTimeMillis(), skewMs: Long = 90_000L): Boolean =
        nowEpochMs + skewMs >= expiresAtEpochMs
}

@Immutable
data class CloudEdition(
    val editionId: Long,
    val bookSlug: String,
    val title: String,
    val alternateTitle: String?,
    val authorName: String,
    val language: String,
    val kind: String,
    val volume: Int?,
    val publicationMonth: String?,
    val isbn: String?,
    val sourceUrl: String?,
    val sectionCount: Int,
    val textCount: Int,
    val linkedAudioCount: Int,
    val coverUrl: String?,
) {
    val isRtl: Boolean
        get() = isRtlLanguageCode(language)

    val displaySubtitle: String
        get() = alternateTitle?.takeIf { it.isNotBlank() && it != title }
            ?: authorName
}

@Immutable
data class CloudCatalogPage(
    val items: List<CloudEdition>,
    val page: Int,
    val pageSize: Int,
    val total: Int,
    val hasMore: Boolean,
    val totalCatalogBooks: Int,
    val audioBookCount: Int,
    val languageCounts: Map<String, Int>,
)

@Immutable
data class CloudSection(
    val id: Long,
    val editionId: Long,
    val position: Int,
    val title: String?,
    val kind: String,
    val partTitle: String?,
    val publicationMonth: String?,
    val sourceUrl: String?,
    val audioCount: Int = 0,
    val hasTimedPassage: Boolean = false,
) {
    fun displayTitle(isEnglish: Boolean): String =
        title?.takeIf { it.isNotBlank() }
            ?: if (isEnglish) "Chapter $position" else "الفصل $position"
}

@Immutable
data class CloudTextBlock(
    val id: Long,
    val sectionId: Long,
    val position: Int,
    val kind: String,
    val text: String,
)

@Immutable
data class BookAudioLink(
    val editionId: Long,
    val bookSlug: String,
    val bookTitle: String,
    val bookLanguage: String,
    val bookVolume: Int?,
    val chapterId: Long?,
    val chapterPosition: Int?,
    val chapterTitle: String?,
    val paragraphPosition: Int?,
    val relationship: String,
    val linkedPassage: String?,
    val passageSourceUrl: String?,
    val recordingId: String,
    val recordingTitle: String,
    val audioLanguage: String? = null,
    val speaker: String?,
    val recordingSourceUrl: String?,
    val mediaCoverage: String,
    val audioDurationMs: Long?,
    val sourceStartMs: Long?,
    val sourceEndMs: Long?,
    val localStartMs: Long?,
    val localEndMs: Long?,
    val passageTimedToUploadedAudio: Boolean,
) {
    val isBookLevelOnly: Boolean
        get() = chapterId == null

    val isExcerpt: Boolean
        get() = mediaCoverage.contains("excerpt", ignoreCase = true) ||
            relationship.contains("excerpt", ignoreCase = true)

    val isRelatedOnly: Boolean
        get() = relationship.contains("related", ignoreCase = true)

    val isCrossLanguageAudio: Boolean
        get() = !audioLanguage.isNullOrBlank() && !audioLanguage.equals(bookLanguage, ignoreCase = true)
}

@Immutable
data class ExternalAudioReference(
    val editionId: Long,
    val bookSlug: String,
    val bookTitle: String,
    val language: String,
    val chapterId: Long?,
    val chapterPosition: Int?,
    val chapterTitle: String?,
    val recordingId: String,
    val recordingTitle: String,
    val publisher: String?,
    val recordingSourceUrl: String?,
    val mediaCoverage: String?,
    val reuseStatus: String?,
    val relationship: String?,
    val note: String?,
)

@Immutable
data class AudiobookTrack(
    val recordingId: String,
    val collectionId: String,
    val title: String,
    val relatedWork: String?,
    val language: String?,
    val narrator: String?,
    val creditRole: String?,
    val publisher: String?,
    val sourceVolume: Int,
    val sourceTrack: Int,
    val sourceArchiveItem: String?,
    val sourcePageUrl: String?,
    val sourceMediaUrl: String?,
    val sourceFormat: String?,
    val audioTransform: String?,
    val editionMatch: String?,
    val matchEvidence: String?,
    val trackCoverage: String,
    val reuseStatus: String?,
    val reuseEvidence: String?,
    val durationMs: Long,
)

@Immutable
data class AudiobookPlaylist(
    val collectionId: String,
    val collectionTitle: String,
    val collectionCoverage: String,
    val language: String?,
    val narrator: String?,
    val publisher: String?,
    val relatedWork: String?,
    val trackCount: Int,
    val totalDurationMs: Long,
    val tracks: List<AudiobookTrack>,
)

@Immutable
data class SignedAudioGrant(
    val recordingId: String,
    val title: String,
    val signedUrl: String,
    val expiresInSeconds: Int,
    val expiresAtEpochMs: Long,
    val durationMs: Long?,
    val mimeType: String,
    val mediaCoverage: String?,
) {
    fun needsRefresh(nowEpochMs: Long = System.currentTimeMillis(), refreshLeadMs: Long = 60_000L): Boolean =
        nowEpochMs + refreshLeadMs >= expiresAtEpochMs
}

@Immutable
data class CloudSearchHit(
    val editionId: Long,
    val bookSlug: String,
    val bookTitle: String,
    val language: String,
    val sectionId: Long,
    val sectionPosition: Int,
    val sectionTitle: String?,
    val textId: Long,
    val textPosition: Int,
    val text: String,
)

@Immutable
data class CloudEditionSectionsBundle(
    val edition: CloudEdition,
    val sections: List<CloudSection>,
)

@Immutable
data class VerifiedAudioWindow(
    val recordingId: String,
    val reviewKind: String,
    val audioStartMs: Long,
    val audioEndMs: Long,
    val status: String,
    val firstTextId: Long?,
    val lastTextId: Long?,
    val firstToken: Int? = null,
    val lastToken: Int? = null,
    val matchedTermShare: Double? = null,
) {
    val isHighConfidence: Boolean
        get() = status == "verified_passage" ||
            status == "verified_parallel_passage" ||
            status == "verified_source_passage"
}

@Immutable
data class CloudSectionTextsBundle(
    val section: CloudSection,
    val language: String,
    val bookSlug: String,
    val bookTitle: String,
    val texts: List<CloudTextBlock>,
    val audioLinks: List<BookAudioLink>,
    val externalAudioLinks: List<ExternalAudioReference>,
    val verifiedWindows: List<VerifiedAudioWindow> = emptyList(),
)

@Immutable
data class CloudEditionAudioBundle(
    val editionId: Long,
    val chapterId: Long?,
    val playableLinks: List<BookAudioLink>,
    val bookLevelLinks: List<BookAudioLink>,
    val chapterLinks: List<BookAudioLink>,
    val externalReferences: List<ExternalAudioReference>,
)

@Immutable
data class LocalImportedRecording(
    val recordingId: String,
    val title: String,
    val bookSlug: String?,
    val sectionPosition: Int?,
    val speaker: String?,
    val language: String?,
    val mediaCoverage: String?,
    val localAudioPath: String,
    val resolvedUriString: String?,
    val durationMs: Long,
    val localStartMs: Long?,
    val localEndMs: Long?,
) {
    val isPlayableLocally: Boolean
        get() = !resolvedUriString.isNullOrBlank()
}

fun isRtlLanguageCode(code: String?): Boolean {
    val normalized = code?.trim()?.lowercase().orEmpty()
    return normalized == "ar" || normalized == "ur" || normalized == "fa" || normalized == "he"
}

fun languageDisplayName(code: String?, isEnglish: Boolean): String = when (code?.trim()?.lowercase()) {
    "ar" -> if (isEnglish) "Arabic" else "العربية"
    "tr" -> if (isEnglish) "Turkish" else "التركية"
    "en" -> if (isEnglish) "English" else "الإنجليزية"
    "es" -> if (isEnglish) "Spanish" else "الإسبانية"
    "id" -> if (isEnglish) "Indonesian" else "الإندونيسية"
    "sq" -> if (isEnglish) "Albanian" else "الألبانية"
    "ur" -> if (isEnglish) "Urdu" else "الأردية"
    else -> code?.uppercase().orEmpty()
}

/**
 * Human-readable media coverage label that intentionally distinguishes publisher episode sequences
 * and excerpts from print-edition completeness claims.
 */
fun formatMediaCoverageLabel(coverage: String?, isEnglish: Boolean): String = when (coverage?.trim()) {
    "complete_publisher_episode" -> if (isEnglish) "Full publisher episode" else "حلقة ناشر كاملة"
    "complete_publisher_source_track" -> if (isEnglish) "Full publisher track" else "تسجيل ناشر كامل"
    "complete_source_track" -> if (isEnglish) "Full archived track" else "تسجيل أرشيفي كامل"
    "complete_archived_source_track" -> if (isEnglish) "Full archived prayer" else "دعاء أرشيفي كامل"
    "reference_excerpt" -> if (isEnglish) "Reference excerpt" else "مقتطف مرجعي"
    "captured_audio_copy" -> if (isEnglish) "Related audio copy" else "نسخة صوتية ذات صلة"
    "publisher_arabic_translation_all_chapter_headings" ->
        if (isEnglish) "Publisher feed · chapter headings" else "قائمة الناشر · عناوين الفصول"
    "publisher_numbered_chapter_readings" ->
        if (isEnglish) "Publisher numbered feed" else "سلسلة ناشر مرقمة"
    "archived_three_volume_track_list" ->
        if (isEnglish) "Archived 3-vol track list" else "أرشيف ٣ مجلدات"
    "archived_track_list_matches_catalog_chapters" ->
        if (isEnglish) "Archived catalog tracks" else "تسجيلات مطابقة للفهرس"
    "selected_feed_readings" ->
        if (isEnglish) "Selected feed episodes" else "حلقات مختارة"
    "selected_archived_arabic_prayer_readings" ->
        if (isEnglish) "Selected Arabic prayers" else "أدعية عربية مختارة"
    "selected_authored_articles" ->
        if (isEnglish) "Selected article readings" else "قراءات مقالات مختارة"
    "selected_publisher_feed_chapter_readings" ->
        if (isEnglish) "Selected publisher chapters" else "فصول مختارة من الناشر"
    "selected_archived_video_tracks" ->
        if (isEnglish) "Selected archived tracks" else "تسجيلات أرشيفية مختارة"
    "publisher_labeled_chapter_part" ->
        if (isEnglish) "External publisher part" else "جزء خارجي من الناشر"
    else -> coverage?.replace('_', ' ')?.replaceFirstChar { it.uppercase() }.orEmpty()
}

fun formatRelationshipLabel(relationship: String?, isEnglish: Boolean): String = when (relationship?.trim()) {
    "audiobook_spoken_passage" -> if (isEnglish) "Timed spoken passage" else "مقطع منطوق مؤقّت"
    "prayer_reading_passage" -> if (isEnglish) "Timed prayer reading" else "قراءة دعاء مؤقّتة"
    "audiobook_chapter_track", "audiobook_chapter_title", "publisher_translation_chapter_reading" ->
        if (isEnglish) "Chapter recording" else "تسجيل الفصل"
    "serialized_article_reading" -> if (isEnglish) "Article reading" else "قراءة المقال"
    "audiobook_book_volume" -> if (isEnglish) "Book volume playlist" else "قائمة المجلد"
    "audiobook_front_matter" -> if (isEnglish) "Front matter recording" else "تسجيل المقدمة"
    "checked_transcript_book_passage" -> if (isEnglish) "Checked excerpt" else "مقتطف موثّق"
    "related_book_passage" -> if (isEnglish) "Related recording" else "تسجيل ذو صلة"
    else -> relationship?.replace('_', ' ')?.replaceFirstChar { it.uppercase() }.orEmpty()
}

fun formatDurationMs(ms: Long?): String {
    if (ms == null || ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

/**
 * Namespace offset used when storing cloud-edition reading time in `daily_reading_sessions`
 * so cloud edition IDs never collide with legacy bundled local book IDs.
 */
const val CLOUD_STATS_BOOK_ID_OFFSET = 1_000_000

fun cloudStatsBookId(editionId: Long): Int =
    CLOUD_STATS_BOOK_ID_OFFSET + editionId.toInt().coerceAtLeast(1)

fun cloudEditionIdFromStatsBookId(statsBookId: Int): Long? =
    if (statsBookId >= CLOUD_STATS_BOOK_ID_OFFSET) (statsBookId - CLOUD_STATS_BOOK_ID_OFFSET).toLong() else null

@Immutable
data class CloudBookmark(
    val editionId: Long,
    val editionTitle: String,
    val editionLanguage: String,
    val sectionId: Long,
    val sectionPosition: Int,
    val sectionTitle: String,
    val textId: Long,
    val textPosition: Int,
    val excerpt: String,
    val createdAt: Long,
)

@Immutable
data class CloudHighlight(
    val id: Long = 0L,
    val editionId: Long,
    val editionTitle: String,
    val editionLanguage: String,
    val sectionId: Long,
    val sectionPosition: Int,
    val sectionTitle: String,
    val textId: Long,
    val textPosition: Int,
    val startChar: Int = 0,
    val endChar: Int = Int.MAX_VALUE,
    val excerpt: String,
    val color: HighlightColor,
    val note: String,
    val createdAt: Long,
) {
    val isFullParagraph: Boolean
        get() = startChar <= 0 && endChar >= Int.MAX_VALUE / 2
}

@Immutable
data class CloudReadingProgress(
    val editionId: Long,
    val editionTitle: String,
    val editionLanguage: String,
    val coverUrl: String?,
    val sectionId: Long,
    val sectionPosition: Int,
    val sectionTitle: String,
    val totalSections: Int,
    val textPosition: Int,
    val chapterProgressFraction: Float,
    val recordingId: String? = null,
    val audioPositionMs: Long = 0L,
    val completedSectionIds: Set<Long> = emptySet(),
    val updatedAt: Long = 0L,
) {
    val overallProgressFraction: Float
        get() {
            val total = totalSections.coerceAtLeast(1)
            val completedCount = completedSectionIds.size
            val posFrac = ((sectionPosition - 1).coerceAtLeast(0).toFloat() + chapterProgressFraction.coerceIn(0f, 1f)) / total.toFloat()
            val doneFrac = completedCount.toFloat() / total.toFloat()
            return maxOf(posFrac, doneFrac).coerceIn(0f, 1f)
        }
}

@Immutable
data class OfflineBookDownloadProgress(
    val editionId: Long,
    val downloadedChapters: Int = 0,
    val totalChapters: Int = 0,
    val isDownloading: Boolean = false,
    val isComplete: Boolean = false,
    val errorMessage: String? = null,
) {
    val fraction: Float
        get() = if (totalChapters > 0) (downloadedChapters.toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f) else 0f
}
