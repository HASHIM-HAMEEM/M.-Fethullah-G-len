package com.alnoor.bookapp.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alnoor.bookapp.audio.StudioAudioPlayer
import com.alnoor.bookapp.audio.StudioPlaybackState
import com.alnoor.bookapp.data.AppRecordingLibrary
import com.alnoor.bookapp.data.CloudLibraryRepository
import com.alnoor.bookapp.data.CloudUserRepository
import com.alnoor.bookapp.data.OfflineRecordingLibraryState
import com.alnoor.bookapp.domain.ChapterAudioTextSyncEngine
import com.alnoor.bookapp.domain.model.AudiobookPlaylist
import com.alnoor.bookapp.domain.model.AudiobookTrack
import com.alnoor.bookapp.domain.model.BookAudioLink
import com.alnoor.bookapp.domain.model.CloudBookmark
import com.alnoor.bookapp.domain.model.CloudEdition
import com.alnoor.bookapp.domain.model.CloudHighlight
import com.alnoor.bookapp.domain.model.CloudReadingProgress
import com.alnoor.bookapp.domain.model.CloudSearchHit
import com.alnoor.bookapp.domain.model.CloudSection
import com.alnoor.bookapp.domain.model.CloudSectionTextsBundle
import com.alnoor.bookapp.domain.model.CloudTextBlock
import com.alnoor.bookapp.domain.model.ExternalAudioReference
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.LocalImportedRecording
import com.alnoor.bookapp.domain.model.OfflineBookDownloadProgress
import com.alnoor.bookapp.domain.model.formatMediaCoverageLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class CloudCatalogFilter(val languageParam: String, val hasAudioOnly: Boolean) {
    ALL("", false),
    WITH_AUDIO("", true),
    ARABIC("ar", false),
    TURKISH("tr", false),
    OTHER("other", false),
}

@Immutable
data class CloudCatalogUiState(
    val allItems: List<CloudEdition> = emptyList(),
    val items: List<CloudEdition> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val hasMore: Boolean = false,
    val totalCatalogBooks: Int = 0,
    val audioBookCount: Int = 0,
    val languageCounts: Map<String, Int> = emptyMap(),
    val filter: CloudCatalogFilter = CloudCatalogFilter.ALL,
    val query: String = "",
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
)

@Immutable
data class CloudReaderUiState(
    val edition: CloudEdition? = null,
    val sections: List<CloudSection> = emptyList(),
    val allEditionAudioLinks: List<BookAudioLink> = emptyList(),
    val bookLevelAudioLinks: List<BookAudioLink> = emptyList(),
    val editionExternalReferences: List<ExternalAudioReference> = emptyList(),
    val currentSectionIndex: Int = 0,
    val currentSectionBundle: CloudSectionTextsBundle? = null,
    val loadedSectionBundles: Map<Long, CloudSectionTextsBundle> = emptyMap(),
    val targetTextPosition: Int? = null,
    val targetJumpNonce: Int = 0,
    val openTocNonce: Int = 0,
    val openAudioTabOnToc: Boolean = false,
    val isLoadingEdition: Boolean = false,
    val isLoadingSection: Boolean = false,
    val error: String? = null,
) {
    val currentSection: CloudSection?
        get() = sections.getOrNull(currentSectionIndex)
}

@Immutable
data class RecordingsUiState(
    val playlists: List<AudiobookPlaylist> = emptyList(),
    val standalonePlaylists: List<AudiobookPlaylist> = emptyList(),
    val focusedCollectionId: String? = null,
    val audioLinks: List<BookAudioLink> = emptyList(),
    val timedOnlyFilter: Boolean = false,
    val isLoadingPlaylists: Boolean = false,
    val isLoadingLinks: Boolean = false,
    val error: String? = null,
    val importStatusMessage: String? = null,
)

@Immutable
data class CloudSearchUiState(
    val query: String = "",
    val results: List<CloudSearchHit> = emptyList(),
    val isSearching: Boolean = false,
    val lastQueryMs: Long = 0L,
    val error: String? = null,
)

/**
 * Collection IDs whose recordings do NOT have a corresponding book edition text in `book_catalog`.
 * All other collections are integrated directly inside their respective books.
 */
private val STANDALONE_AUDIO_COLLECTION_IDS = setOf(
    "ia-gufranla-tullenen-ibadet-oruc",
)

/**
 * Passwordless, cache-first ViewModel managing the unified 84-work library,
 * chapter reader (Scroll + Pages modes), synchronized studio audio playback,
 * audio-only collections, and local offline recording imports.
 */
class CloudLibraryViewModel(
    private val cloudLibrary: CloudLibraryRepository,
    private val cloudUserRepository: CloudUserRepository,
    private val offlineRecordingLibrary: AppRecordingLibrary,
    private val studioPlayer: StudioAudioPlayer,
) : ViewModel() {

    val offlineRecordings: StateFlow<OfflineRecordingLibraryState> = offlineRecordingLibrary.state
    val playbackState: StateFlow<StudioPlaybackState> = studioPlayer.state
    val playbackPositionMs: StateFlow<Long> = studioPlayer.positionMs

    val cloudBookmarks: StateFlow<List<CloudBookmark>> = cloudUserRepository.bookmarks
    val cloudHighlights: StateFlow<List<CloudHighlight>> = cloudUserRepository.highlights
    val cloudProgressByEdition: StateFlow<Map<Long, CloudReadingProgress>> = cloudUserRepository.progressByEdition

    private val _offlineDownloadedEditionIds = MutableStateFlow<Set<Long>>(emptySet())
    val offlineDownloadedEditionIds: StateFlow<Set<Long>> = _offlineDownloadedEditionIds.asStateFlow()

    private val _offlineDownloadProgress = MutableStateFlow<Map<Long, OfflineBookDownloadProgress>>(emptyMap())
    val offlineDownloadProgress: StateFlow<Map<Long, OfflineBookDownloadProgress>> = _offlineDownloadProgress.asStateFlow()

    private val _catalogState = MutableStateFlow(CloudCatalogUiState())
    val catalogState: StateFlow<CloudCatalogUiState> = _catalogState.asStateFlow()

    private val _readerState = MutableStateFlow(CloudReaderUiState())
    val readerState: StateFlow<CloudReaderUiState> = _readerState.asStateFlow()

    private val _recordingsState = MutableStateFlow(RecordingsUiState())
    val recordingsState: StateFlow<RecordingsUiState> = _recordingsState.asStateFlow()

    private val _cloudSearchState = MutableStateFlow(CloudSearchUiState())
    val cloudSearchState: StateFlow<CloudSearchUiState> = _cloudSearchState.asStateFlow()

    private var catalogJob: Job? = null
    private var editionJob: Job? = null
    private var sectionJob: Job? = null
    private var searchJob: Job? = null
    private var saveProgressJob: Job? = null
    private val activeDownloadJobs = mutableMapOf<Long, Job>()

    init {
        // 1. Instant 0ms hydration from on-device SQLite cache if available
        cloudLibrary.peekCachedCatalog(page = 1, pageSize = FULL_CATALOG_PAGE_SIZE)?.let { cached ->
            _catalogState.value = CloudCatalogUiState(
                allItems = cached.items,
                items = applyLocalFilter(cached.items, CloudCatalogFilter.ALL),
                page = cached.page,
                total = cached.total,
                hasMore = cached.hasMore,
                totalCatalogBooks = cached.totalCatalogBooks,
                audioBookCount = cached.audioBookCount,
                languageCounts = cached.languageCounts,
                isLoading = false,
            )
        }
        // 2. Refresh full catalog, audio-only playlists, local offline recordings, and cloud user data
        _offlineDownloadedEditionIds.value = cloudLibrary.getOfflineDownloadedEditionIds()
        viewModelScope.launch {
            cloudUserRepository.warmUp()
        }
        viewModelScope.launch {
            offlineRecordingLibrary.reload()
        }
        loadCatalog(reset = true)
        loadRecordingsCatalog(forceRefresh = false)

        // Persist audio resume position cleanly while listening (every 4s) and whenever playback pauses
        viewModelScope.launch {
            while (isActive) {
                delay(4_000L)
                val pb = studioPlayer.state.value
                val edId = pb.editionId
                val chId = pb.chapterId
                val recId = pb.recordingId
                if (pb.isPlaying && edId != null && chId != null && recId != null) {
                    cloudUserRepository.updateAudioResumePosition(
                        editionId = edId,
                        sectionId = chId,
                        recordingId = recId,
                        audioPositionMs = studioPlayer.positionMs.value,
                    )
                }
            }
        }

        // Seamless continuity:
        // 1. Part 1 -> Part 2 auto-advance for multi-recording chapters (e.g. Turuq al-Irshad)
        // 2. Chapter N -> Chapter N+1 auto-advance when a multi-chapter episode slice finishes cleanly
        viewModelScope.launch {
            studioPlayer.completionEvents.collect { evt ->
                val curReader = _readerState.value
                val bundle = curReader.currentSectionBundle ?: return@collect
                if (evt.chapterId != null && bundle.section.id != evt.chapterId) return@collect
                curReader.edition?.editionId?.let { edId ->
                    cloudUserRepository.markSectionCompleted(edId, bundle.section.id)
                }

                if (evt.reachedSliceEnd) {
                    val nextIdx = curReader.currentSectionIndex + 1
                    val nextSec = curReader.sections.getOrNull(nextIdx)
                    if (nextSec != null && nextSec.audioCount > 0) {
                        loadSectionAtIndex(
                            index = nextIdx,
                            targetTextPosition = null,
                            autoPlayOnLoaded = true,
                            isEnglish = true,
                        )
                    }
                    return@collect
                }

                if (bundle.audioLinks.size <= 1) return@collect
                val unified = ChapterAudioTextSyncEngine.buildUnifiedChapterMap(
                    texts = bundle.texts,
                    audioLinks = bundle.audioLinks,
                    verifiedWindows = bundle.verifiedWindows,
                )
                val nextPart = unified.nextPartLinkAfter(evt.recordingId) ?: return@collect
                val nextTimeline = unified.timelineFor(nextPart.recordingId)
                playAudioLink(
                    link = nextPart,
                    playPassage = false,
                    passageOnlyMode = false,
                    isEnglish = true,
                    customSeekMs = nextTimeline?.chapterStartMs ?: 0L,
                    sliceStartMs = if (nextTimeline?.isSlicedEpisode == true) nextTimeline.chapterStartMs else null,
                    sliceEndMs = if (nextTimeline?.isSlicedEpisode == true) nextTimeline.chapterEndMs else null,
                )
            }
        }
    }

    private fun applyLocalFilter(all: List<CloudEdition>, filter: CloudCatalogFilter): List<CloudEdition> = when (filter) {
        CloudCatalogFilter.ALL -> all
        CloudCatalogFilter.WITH_AUDIO -> all.filter { it.linkedAudioCount > 0 }
        CloudCatalogFilter.ARABIC -> all.filter { it.language.equals("ar", ignoreCase = true) }
        CloudCatalogFilter.TURKISH -> all.filter { it.language.equals("tr", ignoreCase = true) }
        CloudCatalogFilter.OTHER -> all.filter {
            !it.language.equals("ar", ignoreCase = true) && !it.language.equals("tr", ignoreCase = true)
        }
    }

    fun setCatalogFilter(filter: CloudCatalogFilter) {
        _catalogState.update { state ->
            state.copy(
                filter = filter,
                items = applyLocalFilter(state.allItems, filter),
            )
        }
        if (_catalogState.value.allItems.isEmpty()) {
            loadCatalog(reset = true)
        }
    }

    fun loadCatalog(reset: Boolean = true) {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            if (reset && _catalogState.value.allItems.isEmpty()) {
                cloudLibrary.peekCachedCatalog(page = 1, pageSize = FULL_CATALOG_PAGE_SIZE)?.let { cached ->
                    _catalogState.update { state ->
                        state.copy(
                            allItems = cached.items,
                            items = applyLocalFilter(cached.items, state.filter),
                            page = cached.page,
                            total = cached.total,
                            hasMore = cached.hasMore,
                            totalCatalogBooks = cached.totalCatalogBooks,
                            audioBookCount = cached.audioBookCount,
                            languageCounts = cached.languageCounts,
                            isLoading = false,
                            error = null,
                        )
                    }
                }
            }
            _catalogState.update {
                it.copy(isLoading = it.allItems.isEmpty(), error = null)
            }
            runCatching {
                cloudLibrary.getCatalog(
                    page = 1,
                    pageSize = FULL_CATALOG_PAGE_SIZE,
                    preferCache = false,
                )
            }.onSuccess { pageData ->
                _catalogState.update { state ->
                    state.copy(
                        allItems = pageData.items,
                        items = applyLocalFilter(pageData.items, state.filter),
                        page = pageData.page,
                        total = pageData.total,
                        hasMore = pageData.hasMore,
                        totalCatalogBooks = pageData.totalCatalogBooks,
                        audioBookCount = pageData.audioBookCount,
                        languageCounts = pageData.languageCounts,
                        isLoading = false,
                        isLoadingMore = false,
                        error = null,
                    )
                }
            }.onFailure { err ->
                _catalogState.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = if (it.allItems.isEmpty()) (err.message ?: "Could not load library") else null,
                    )
                }
            }
        }
    }

    fun openCloudEdition(
        editionId: Long,
        initialSectionId: Long? = null,
        initialSectionPosition: Int? = null,
        targetTextPosition: Int? = null,
        openTocOnLoad: Boolean = false,
        openAudioTabOnToc: Boolean = false,
        autoPlayAudio: Boolean = false,
        isEnglish: Boolean = true,
    ) {
        editionJob?.cancel()
        sectionJob?.cancel()
        val prevNonce = _readerState.value.openTocNonce
        editionJob = viewModelScope.launch {
            _readerState.update {
                it.copy(
                    isLoadingEdition = true,
                    isLoadingSection = true,
                    targetTextPosition = targetTextPosition,
                    error = null,
                )
            }
            runCatching {
                val bundle = cloudLibrary.getEditionSections(editionId)
                val audioBundle = runCatching { cloudLibrary.getEditionAudio(editionId) }.getOrNull()
                Pair(bundle, audioBundle)
            }.onSuccess { (bundle, audioBundle) ->
                val savedProgress = cloudUserRepository.getProgressSnapshot(editionId)
                val savedSectionId = if (initialSectionId == null && initialSectionPosition == null && !autoPlayAudio) {
                    savedProgress?.sectionId ?: cloudLibrary.getLastReadSectionId(editionId)
                } else null
                val targetIndex = when {
                    initialSectionId != null -> bundle.sections.indexOfFirst { it.id == initialSectionId }.takeIf { it >= 0 } ?: 0
                    initialSectionPosition != null -> bundle.sections.indexOfFirst { it.position == initialSectionPosition }.takeIf { it >= 0 } ?: 0
                    autoPlayAudio -> bundle.sections.indexOfFirst { it.audioCount > 0 }.takeIf { it >= 0 } ?: 0
                    savedSectionId != null -> bundle.sections.indexOfFirst { it.id == savedSectionId }.takeIf { it >= 0 } ?: 0
                    else -> 0
                }
                val resolvedTargetSectionId = bundle.sections.getOrNull(targetIndex)?.id
                val restoredTextPos = targetTextPosition ?: if (
                    savedProgress != null &&
                    resolvedTargetSectionId != null &&
                    savedProgress.sectionId == resolvedTargetSectionId &&
                    savedProgress.textPosition > 1
                ) {
                    savedProgress.textPosition
                } else {
                    null
                }
                val prevJumpNonce = _readerState.value.targetJumpNonce
                _readerState.value = CloudReaderUiState(
                    edition = bundle.edition,
                    sections = bundle.sections,
                    allEditionAudioLinks = audioBundle?.playableLinks.orEmpty(),
                    bookLevelAudioLinks = audioBundle?.bookLevelLinks.orEmpty(),
                    editionExternalReferences = audioBundle?.externalReferences.orEmpty(),
                    currentSectionIndex = targetIndex,
                    currentSectionBundle = null,
                    loadedSectionBundles = emptyMap(),
                    targetTextPosition = restoredTextPos,
                    targetJumpNonce = prevJumpNonce + 1,
                    openTocNonce = if (openTocOnLoad) prevNonce + 1 else prevNonce,
                    openAudioTabOnToc = openAudioTabOnToc,
                    isLoadingEdition = false,
                    isLoadingSection = bundle.sections.isNotEmpty(),
                    error = null,
                )
                if (bundle.sections.isNotEmpty()) {
                    loadSectionAtIndex(
                        index = targetIndex,
                        targetTextPosition = restoredTextPos,
                        autoPlayOnLoaded = autoPlayAudio,
                        isEnglish = isEnglish,
                    )
                } else if (autoPlayAudio) {
                    audioBundle?.playableLinks?.firstOrNull()?.let { firstLink ->
                        playAudioLink(firstLink, playPassage = firstLink.passageTimedToUploadedAudio, isEnglish = isEnglish)
                    }
                }
            }.onFailure { err ->
                _readerState.update {
                    it.copy(
                        isLoadingEdition = false,
                        isLoadingSection = false,
                        error = err.message ?: "Failed to load book",
                    )
                }
            }
        }
    }

    fun selectCloudSection(index: Int, targetTextPosition: Int? = null) {
        val state = _readerState.value
        val sections = state.sections
        if (index !in sections.indices) return
        val changingSection = index != state.currentSectionIndex
        val pb = studioPlayer.state.value
        val wasPlayingThisBook = changingSection && pb.isPlaying && pb.editionId != null && pb.editionId == state.edition?.editionId
        loadSectionAtIndex(
            index = index,
            targetTextPosition = targetTextPosition,
            autoPlayOnLoaded = wasPlayingThisBook,
            pauseIfNoChapterAudio = wasPlayingThisBook,
        )
    }

    fun ensureSectionLoaded(index: Int) {
        val state = _readerState.value
        val sec = state.sections.getOrNull(index) ?: return
        if (state.loadedSectionBundles.containsKey(sec.id)) return
        viewModelScope.launch {
            runCatching { cloudLibrary.getSectionTexts(sec.id) }.onSuccess { bundle ->
                _readerState.update { cur ->
                    if (cur.edition?.editionId != state.edition?.editionId) cur
                    else cur.copy(loadedSectionBundles = cur.loadedSectionBundles + (sec.id to bundle))
                }
            }
        }
    }

    private fun loadSectionAtIndex(
        index: Int,
        targetTextPosition: Int? = null,
        autoPlayOnLoaded: Boolean = false,
        pauseIfNoChapterAudio: Boolean = false,
        isEnglish: Boolean = true,
    ) {
        val curState = _readerState.value
        val sections = curState.sections
        val target = sections.getOrNull(index) ?: return
        curState.edition?.let { ed ->
            cloudLibrary.saveLastReadSectionId(ed.editionId, target.id)
            viewModelScope.launch {
                val existing = cloudUserRepository.getProgressSnapshot(ed.editionId)
                val initialPos = targetTextPosition
                    ?: if (existing?.sectionId == target.id) existing.textPosition else 1
                val initialFrac = if (existing?.sectionId == target.id) existing.chapterProgressFraction else 0f
                cloudUserRepository.saveReadingProgress(
                    editionId = ed.editionId,
                    editionTitle = ed.title,
                    editionLanguage = ed.language,
                    coverUrl = ed.coverUrl,
                    sectionId = target.id,
                    sectionPosition = target.position,
                    sectionTitle = target.displayTitle(isEnglish),
                    totalSections = sections.size,
                    textPosition = initialPos,
                    chapterProgressFraction = initialFrac,
                )
            }
        }

        val alreadyLoaded = curState.loadedSectionBundles[target.id]
        if (alreadyLoaded != null) {
            _readerState.update {
                it.copy(
                    currentSectionIndex = index,
                    currentSectionBundle = alreadyLoaded,
                    targetTextPosition = targetTextPosition,
                    targetJumpNonce = if (targetTextPosition != null) it.targetJumpNonce + 1 else it.targetJumpNonce,
                    isLoadingSection = false,
                    error = null,
                )
            }
            if (autoPlayOnLoaded) {
                val chapterLink = alreadyLoaded.audioLinks.firstOrNull()
                if (chapterLink != null) {
                    val unified = ChapterAudioTextSyncEngine.buildUnifiedChapterMap(
                        texts = alreadyLoaded.texts,
                        audioLinks = alreadyLoaded.audioLinks,
                        verifiedWindows = alreadyLoaded.verifiedWindows,
                    )
                    val orderedFirst = unified.links.firstOrNull() ?: chapterLink
                    val tl = unified.timelineFor(orderedFirst.recordingId)
                    playAudioLink(
                        link = orderedFirst,
                        playPassage = false,
                        isEnglish = isEnglish,
                        customSeekMs = tl?.chapterStartMs,
                        sliceStartMs = if (tl?.isSlicedEpisode == true) tl.chapterStartMs else null,
                        sliceEndMs = if (tl?.isSlicedEpisode == true) tl.chapterEndMs else null,
                    )
                } else if (pauseIfNoChapterAudio) {
                    if (studioPlayer.state.value.isPlaying) studioPlayer.togglePlayPause()
                } else {
                    curState.allEditionAudioLinks.firstOrNull()?.let { fallback ->
                        playAudioLink(fallback, playPassage = fallback.passageTimedToUploadedAudio, isEnglish = isEnglish)
                    }
                }
            }
            warmNeighbors(sections, index)
            return
        }

        sectionJob?.cancel()
        sectionJob = viewModelScope.launch {
            _readerState.update {
                it.copy(
                    currentSectionIndex = index,
                    isLoadingSection = true,
                    targetTextPosition = targetTextPosition,
                    error = null,
                )
            }
            runCatching {
                cloudLibrary.getSectionTexts(target.id)
            }.onSuccess { sectionBundle ->
                _readerState.update {
                    it.copy(
                        currentSectionIndex = index,
                        currentSectionBundle = sectionBundle,
                        loadedSectionBundles = it.loadedSectionBundles + (target.id to sectionBundle),
                        isLoadingSection = false,
                        error = null,
                    )
                }
                if (autoPlayOnLoaded) {
                    val chapterLink = sectionBundle.audioLinks.firstOrNull()
                    if (chapterLink != null) {
                        val unified = ChapterAudioTextSyncEngine.buildUnifiedChapterMap(
                            texts = sectionBundle.texts,
                            audioLinks = sectionBundle.audioLinks,
                            verifiedWindows = sectionBundle.verifiedWindows,
                        )
                        val orderedFirst = unified.links.firstOrNull() ?: chapterLink
                        val tl = unified.timelineFor(orderedFirst.recordingId)
                        playAudioLink(
                            link = orderedFirst,
                            playPassage = false,
                            isEnglish = isEnglish,
                            customSeekMs = tl?.chapterStartMs,
                            sliceStartMs = if (tl?.isSlicedEpisode == true) tl.chapterStartMs else null,
                            sliceEndMs = if (tl?.isSlicedEpisode == true) tl.chapterEndMs else null,
                        )
                    } else if (pauseIfNoChapterAudio) {
                        if (studioPlayer.state.value.isPlaying) studioPlayer.togglePlayPause()
                    } else {
                        _readerState.value.allEditionAudioLinks.firstOrNull()?.let { fallback ->
                            playAudioLink(fallback, playPassage = fallback.passageTimedToUploadedAudio, isEnglish = isEnglish)
                        }
                    }
                }
                warmNeighbors(sections, index)
            }.onFailure { err ->
                _readerState.update {
                    it.copy(
                        isLoadingSection = false,
                        error = err.message ?: "Could not load chapter text",
                    )
                }
            }
        }
    }

    private fun warmNeighbors(sections: List<CloudSection>, index: Int) {
        val expectedEditionId = _readerState.value.edition?.editionId ?: return
        listOfNotNull(sections.getOrNull(index + 1), sections.getOrNull(index - 1)).forEach { neighbor ->
            if (!_readerState.value.loadedSectionBundles.containsKey(neighbor.id)) {
                viewModelScope.launch {
                    runCatching { cloudLibrary.getSectionTexts(neighbor.id) }.onSuccess { b ->
                        _readerState.update { cur ->
                            if (cur.edition?.editionId != expectedEditionId) cur
                            else cur.copy(loadedSectionBundles = cur.loadedSectionBundles + (neighbor.id to b))
                        }
                    }
                }
            }
        }
    }

    fun focusAudioArchiveCollection(collectionId: String?) {
        _recordingsState.update { it.copy(focusedCollectionId = collectionId) }
    }

    fun loadRecordingsCatalog(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _recordingsState.update {
                it.copy(
                    isLoadingPlaylists = it.playlists.isEmpty(),
                    error = null,
                )
            }
            val plRes = runCatching { cloudLibrary.getPlaylists(forceRefresh) }
            _recordingsState.update { state ->
                val playlists = plRes.getOrElse { state.playlists }
                val standalone = playlists.filter { it.collectionId in STANDALONE_AUDIO_COLLECTION_IDS }
                state.copy(
                    playlists = playlists,
                    standalonePlaylists = standalone,
                    isLoadingPlaylists = false,
                    error = plRes.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun searchCloud(query: String) {
        _cloudSearchState.update { it.copy(query = query, error = null) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _cloudSearchState.update { it.copy(results = emptyList(), isSearching = false, lastQueryMs = 0L) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(200L)
            _cloudSearchState.update { it.copy(isSearching = true, error = null) }
            val t0 = System.currentTimeMillis()
            runCatching { cloudLibrary.searchCloud(trimmed) }
                .onSuccess { hits ->
                    _cloudSearchState.update {
                        it.copy(
                            results = hits,
                            isSearching = false,
                            lastQueryMs = (System.currentTimeMillis() - t0).coerceAtLeast(1L),
                            error = null,
                        )
                    }
                }
                .onFailure { err ->
                    _cloudSearchState.update {
                        it.copy(
                            isSearching = false,
                            error = err.message ?: "Search unavailable offline",
                        )
                    }
                }
        }
    }

    fun playAudioLink(
        link: BookAudioLink,
        playPassage: Boolean,
        passageOnlyMode: Boolean = false,
        isEnglish: Boolean = true,
        customSeekMs: Long? = null,
        sliceStartMs: Long? = null,
        sliceEndMs: Long? = null,
    ) {
        val savedAudioPos = if (customSeekMs == null && !playPassage && link.chapterId != null) {
            val saved = cloudUserRepository.getProgressSnapshot(link.editionId)
            val minBound = (sliceStartMs ?: 0L) + 3_000L
            val maxBound = ((sliceEndMs ?: link.audioDurationMs ?: Long.MAX_VALUE) - 5_000L).coerceAtLeast(minBound)
            if (saved != null &&
                saved.sectionId == link.chapterId &&
                saved.recordingId == link.recordingId &&
                saved.audioPositionMs in minBound..maxBound
            ) {
                saved.audioPositionMs
            } else {
                null
            }
        } else {
            null
        }
        val seekMs = customSeekMs
            ?: savedAudioPos
            ?: if (playPassage && link.passageTimedToUploadedAudio && link.localStartMs != null) {
                link.localStartMs
            } else {
                sliceStartMs ?: 0L
            }
        val subtitle = buildString {
            append(link.bookTitle)
            link.chapterTitle?.takeIf { it.isNotBlank() }?.let { append(" · ").append(it) }
            link.speaker?.takeIf { it.isNotBlank() }?.let { append(" · ").append(it) }
        }
        val coverUrl = _readerState.value.edition
            ?.takeIf { it.editionId == link.editionId }
            ?.coverUrl
            ?: _catalogState.value.allItems.firstOrNull { it.editionId == link.editionId }?.coverUrl
        studioPlayer.playCloudRecording(
            recordingId = link.recordingId,
            title = link.chapterTitle?.takeIf { it.isNotBlank() } ?: link.recordingTitle.ifBlank { link.bookTitle },
            subtitle = subtitle,
            coverageLabel = formatMediaCoverageLabel(link.mediaCoverage, isEnglish),
            language = link.audioLanguage ?: link.bookLanguage,
            editionId = link.editionId,
            chapterId = link.chapterId,
            seekToMs = seekMs,
            sliceStartMs = sliceStartMs,
            sliceEndMs = sliceEndMs,
            passageStartMs = if (link.passageTimedToUploadedAudio) link.localStartMs else null,
            passageEndMs = if (link.passageTimedToUploadedAudio) link.localEndMs else null,
            passageOnlyMode = passageOnlyMode && link.passageTimedToUploadedAudio,
            sourceStartMs = link.sourceStartMs,
            sourceEndMs = link.sourceEndMs,
            knownDurationMs = link.audioDurationMs ?: 0L,
            artworkUrl = coverUrl,
        )
    }

    fun playPlaylistTrack(playlist: AudiobookPlaylist, track: AudiobookTrack, isEnglish: Boolean = true) {
        val subtitle = buildString {
            append(playlist.collectionTitle)
            track.narrator?.takeIf { it.isNotBlank() }?.let { append(" · ").append(it) }
                ?: playlist.publisher?.takeIf { it.isNotBlank() }?.let { append(" · ").append(it) }
        }
        studioPlayer.playCloudRecording(
            recordingId = track.recordingId,
            title = track.title.ifBlank { "${playlist.collectionTitle} #${track.sourceTrack}" },
            subtitle = subtitle,
            coverageLabel = formatMediaCoverageLabel(track.trackCoverage, isEnglish),
            language = track.language ?: playlist.language ?: "tr",
            knownDurationMs = track.durationMs,
        )
    }

    fun playLocalRecording(recording: LocalImportedRecording, seekToPassage: Boolean = false) {
        val uri = recording.resolvedUriString ?: return
        val seekMs = if (seekToPassage && recording.localStartMs != null) recording.localStartMs else 0L
        studioPlayer.playLocalRecording(
            uriString = uri,
            recordingId = recording.recordingId,
            title = recording.title.ifBlank { recording.recordingId },
            subtitle = recording.bookSlug ?: recording.localAudioPath.substringAfterLast('/'),
            coverageLabel = recording.mediaCoverage ?: "Offline file",
            language = recording.language ?: "ar",
            seekToMs = seekMs,
            passageStartMs = recording.localStartMs,
            passageEndMs = recording.localEndMs,
            passageOnlyMode = false,
            knownDurationMs = recording.durationMs,
        )
    }

    fun toggleStudioPlayPause() {
        val pb = studioPlayer.state.value
        if (pb.isPlaying && pb.editionId != null && pb.chapterId != null && pb.recordingId != null) {
            val pos = studioPlayer.positionMs.value
            viewModelScope.launch {
                cloudUserRepository.updateAudioResumePosition(
                    editionId = pb.editionId,
                    sectionId = pb.chapterId,
                    recordingId = pb.recordingId,
                    audioPositionMs = pos,
                )
            }
        }
        studioPlayer.togglePlayPause()
    }
    fun seekStudioTo(ms: Long) = studioPlayer.seekTo(ms)
    fun seekStudioBy(deltaMs: Long) = studioPlayer.seekBy(deltaMs)
    fun jumpToPassageStart() = studioPlayer.jumpToPassageStart()
    fun setPassageOnlyMode(enabled: Boolean) = studioPlayer.setPassageOnlyMode(enabled)
    fun cycleStudioSpeed() = studioPlayer.cyclePlaybackSpeed()
    fun refreshActiveSignedUrl() = studioPlayer.refreshSignedUrlAndResume()
    fun stopStudioPlayback() = studioPlayer.stopAndDismiss()

    // =========================================================================
    // Cloud Bookmarks, Highlights + Notes, Exact Progress & Offline Book Saving
    // =========================================================================

    fun toggleCloudBookmark(text: CloudTextBlock, sectionTitle: String, sectionPosition: Int) {
        val ed = _readerState.value.edition ?: return
        viewModelScope.launch {
            cloudUserRepository.toggleBookmark(
                editionId = ed.editionId,
                editionTitle = ed.title,
                editionLanguage = ed.language,
                sectionId = text.sectionId,
                sectionPosition = sectionPosition,
                sectionTitle = sectionTitle,
                textId = text.id,
                textPosition = text.position,
                excerpt = text.text,
            )
        }
    }

    fun deleteCloudBookmark(textId: Long) {
        viewModelScope.launch {
            cloudUserRepository.deleteBookmark(textId)
        }
    }

    fun saveCloudHighlight(
        text: CloudTextBlock,
        sectionTitle: String,
        sectionPosition: Int,
        startChar: Int,
        endChar: Int,
        selectedExcerpt: String,
        color: HighlightColor,
        note: String,
        existingHighlightId: Long? = null,
        onSavedId: ((Long) -> Unit)? = null,
    ) {
        val ed = _readerState.value.edition ?: return
        val cleanExcerpt = selectedExcerpt.trim().ifBlank { text.text }
        viewModelScope.launch {
            val savedId = cloudUserRepository.upsertHighlight(
                highlightId = existingHighlightId,
                editionId = ed.editionId,
                editionTitle = ed.title,
                editionLanguage = ed.language,
                sectionId = text.sectionId,
                sectionPosition = sectionPosition,
                sectionTitle = sectionTitle,
                textId = text.id,
                textPosition = text.position,
                startChar = startChar,
                endChar = endChar,
                excerpt = cleanExcerpt,
                color = color,
                note = note,
            )
            onSavedId?.invoke(savedId)
        }
    }

    fun updateCloudHighlight(highlight: CloudHighlight, color: HighlightColor, note: String) {
        viewModelScope.launch {
            cloudUserRepository.upsertHighlight(
                highlightId = highlight.id,
                editionId = highlight.editionId,
                editionTitle = highlight.editionTitle,
                editionLanguage = highlight.editionLanguage,
                sectionId = highlight.sectionId,
                sectionPosition = highlight.sectionPosition,
                sectionTitle = highlight.sectionTitle,
                textId = highlight.textId,
                textPosition = highlight.textPosition,
                startChar = highlight.startChar,
                endChar = highlight.endChar,
                excerpt = highlight.excerpt,
                color = color,
                note = note,
            )
        }
    }

    fun deleteCloudHighlight(highlightId: Long) {
        viewModelScope.launch {
            cloudUserRepository.deleteHighlight(highlightId)
        }
    }

    fun saveCloudScrollProgress(
        sectionId: Long,
        sectionPosition: Int,
        sectionTitle: String,
        textPosition: Int,
        chapterProgressFraction: Float,
    ) {
        val reader = _readerState.value
        val ed = reader.edition ?: return
        val totalSections = reader.sections.size.coerceAtLeast(1)
        saveProgressJob?.cancel()
        saveProgressJob = viewModelScope.launch {
            delay(500L)
            cloudUserRepository.saveReadingProgress(
                editionId = ed.editionId,
                editionTitle = ed.title,
                editionLanguage = ed.language,
                coverUrl = ed.coverUrl,
                sectionId = sectionId,
                sectionPosition = sectionPosition,
                sectionTitle = sectionTitle,
                totalSections = totalSections,
                textPosition = textPosition,
                chapterProgressFraction = chapterProgressFraction,
                markSectionComplete = chapterProgressFraction >= 0.88f,
            )
        }
    }

    fun downloadEditionOffline(editionId: Long) {
        if (activeDownloadJobs[editionId]?.isActive == true) return
        val job = viewModelScope.launch {
            _offlineDownloadProgress.update { map ->
                map + (editionId to OfflineBookDownloadProgress(editionId = editionId, isDownloading = true))
            }
            runCatching {
                cloudLibrary.downloadEditionOffline(editionId) { done, total ->
                    _offlineDownloadProgress.update { map ->
                        map + (editionId to OfflineBookDownloadProgress(
                            editionId = editionId,
                            downloadedChapters = done,
                            totalChapters = total,
                            isDownloading = true,
                            isComplete = false,
                        ))
                    }
                }
            }.onSuccess { total ->
                _offlineDownloadedEditionIds.update { it + editionId }
                _offlineDownloadProgress.update { map ->
                    map + (editionId to OfflineBookDownloadProgress(
                        editionId = editionId,
                        downloadedChapters = total,
                        totalChapters = total,
                        isDownloading = false,
                        isComplete = true,
                    ))
                }
            }.onFailure { err ->
                _offlineDownloadProgress.update { map ->
                    map + (editionId to OfflineBookDownloadProgress(
                        editionId = editionId,
                        isDownloading = false,
                        isComplete = false,
                        errorMessage = err.message ?: "Offline download failed",
                    ))
                }
            }
        }
        activeDownloadJobs[editionId] = job
    }

    fun importOfflineSqlite(uri: Uri) {
        viewModelScope.launch {
            val res = offlineRecordingLibrary.importSqliteCatalog(uri)
            _recordingsState.update {
                it.copy(
                    importStatusMessage = res.fold(
                        onSuccess = { cnt -> "Imported $cnt recordings from offline SQLite catalog" },
                        onFailure = { e -> e.message ?: "Offline SQLite import failed" },
                    )
                )
            }
        }
    }

    fun attachOfflineAudioFolder(treeUri: Uri) {
        viewModelScope.launch {
            val res = offlineRecordingLibrary.attachLocalAudioFolder(treeUri)
            _recordingsState.update {
                it.copy(
                    importStatusMessage = res.fold(
                        onSuccess = { cnt -> "Linked local audio folder ($cnt playable recordings)" },
                        onFailure = { e -> e.message ?: "Could not link audio folder" },
                    )
                )
            }
        }
    }

    fun importSingleOfflineAudio(uri: Uri) {
        viewModelScope.launch {
            val res = offlineRecordingLibrary.importSingleAudioFile(uri)
            _recordingsState.update {
                it.copy(
                    importStatusMessage = res.fold(
                        onSuccess = { rec -> "Imported local audio: ${rec.title}" },
                        onFailure = { e -> e.message ?: "Could not import local audio file" },
                    )
                )
            }
        }
    }

    fun clearOfflineCatalog() {
        viewModelScope.launch {
            offlineRecordingLibrary.clearImportedCatalog()
            _recordingsState.update { it.copy(importStatusMessage = "Cleared imported offline SQLite catalog") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Keep application-scoped StudioAudioPlayer alive so StudioPlaybackService continues
        // playing reliably in the background across Activity/ViewModel recreations.
    }

    class Factory(
        private val cloudLibrary: CloudLibraryRepository,
        private val cloudUserRepository: CloudUserRepository,
        private val offlineRecordingLibrary: AppRecordingLibrary,
        private val studioPlayer: StudioAudioPlayer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CloudLibraryViewModel(
                cloudLibrary = cloudLibrary,
                cloudUserRepository = cloudUserRepository,
                offlineRecordingLibrary = offlineRecordingLibrary,
                studioPlayer = studioPlayer,
            ) as T
        }
    }

    companion object {
        private const val FULL_CATALOG_PAGE_SIZE = 100
    }
}
