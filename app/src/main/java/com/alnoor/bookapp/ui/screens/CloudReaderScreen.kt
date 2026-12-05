package com.alnoor.bookapp.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alnoor.bookapp.audio.StudioPlaybackState
import com.alnoor.bookapp.domain.ChapterAudioTextSyncEngine
import com.alnoor.bookapp.domain.ChapterSyncMode
import com.alnoor.bookapp.domain.ChapterUnifiedAudioMap
import com.alnoor.bookapp.domain.TextSpanSelectionEngine
import com.alnoor.bookapp.domain.model.BookAudioLink
import com.alnoor.bookapp.domain.model.CloudBookmark
import com.alnoor.bookapp.domain.model.CloudHighlight
import com.alnoor.bookapp.domain.model.CloudSection
import com.alnoor.bookapp.domain.model.CloudSectionTextsBundle
import com.alnoor.bookapp.domain.model.CloudTextBlock
import com.alnoor.bookapp.domain.model.ExternalAudioReference
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.OfflineBookDownloadProgress
import com.alnoor.bookapp.domain.model.ReaderFontStyle
import com.alnoor.bookapp.domain.model.ReaderSettings
import com.alnoor.bookapp.domain.model.ReaderTextAlign
import com.alnoor.bookapp.domain.model.ReaderTheme
import com.alnoor.bookapp.domain.model.ReadingMode
import com.alnoor.bookapp.domain.model.cloudStatsBookId
import com.alnoor.bookapp.domain.model.formatDurationMs
import com.alnoor.bookapp.domain.model.formatMediaCoverageLabel
import com.alnoor.bookapp.domain.model.isRtlLanguageCode
import com.alnoor.bookapp.domain.model.languageDisplayName
import com.alnoor.bookapp.ui.CloudReaderUiState
import com.alnoor.bookapp.ui.components.ActivePassageSelection
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.FloatingHighlightCapsule
import com.alnoor.bookapp.ui.components.HighlightNoteEditorSheet
import com.alnoor.bookapp.ui.components.PrecisionHighlightableParagraphText
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafHaptics
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.QafSlidingSegmentedControl
import com.alnoor.bookapp.ui.components.QafSmoothSliderRow
import com.alnoor.bookapp.ui.components.QafToggleSwitch
import com.alnoor.bookapp.ui.components.SegmentedItem
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily
import com.alnoor.bookapp.ui.theme.UiLatinFontFamily
import com.alnoor.bookapp.ui.theme.fontFamilyFor
import com.alnoor.bookapp.ui.theme.paletteFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Print-Edition Literary Reader with Seamless Integrated Studio Audio:
 * - Authentic book typography: Editorial Serif (Georgia/Noto Serif) for Latin/Turkish editions,
 *   Noto Naskh / Amiri for Arabic/RTL editions — matching the covers and Home masthead seamlessly.
 * - Calm bare-icon chrome (zero bordered circle bubbles), 100% opaque canvas with crisp hairline rules.
 * - Hairline-framed inline `Listen to chapter` strip (zero card-inside-a-card boxes or pill clutter).
 * - Flush-docked bottom audio player with edge-to-edge top scrubber, warm gold paragraph highlighting,
 *   tap-paragraph-to-seek, and flat hairline-separated Chapters | Audio sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudReaderScreen(
    state: CloudReaderUiState,
    settings: ReaderSettings,
    playbackState: StudioPlaybackState,
    playbackPositionMs: StateFlow<Long>,
    cloudBookmarks: List<CloudBookmark>,
    cloudHighlights: List<CloudHighlight>,
    isOfflineDownloaded: Boolean,
    offlineDownloadProgress: OfflineBookDownloadProgress?,
    onBack: () -> Unit,
    onSelectSection: (index: Int, targetTextPosition: Int?) -> Unit,
    onEnsureSectionLoaded: (index: Int) -> Unit,
    onToggleBookmark: (text: CloudTextBlock, sectionTitle: String, sectionPosition: Int) -> Unit,
    onSaveHighlight: (
        text: CloudTextBlock,
        sectionTitle: String,
        sectionPosition: Int,
        startChar: Int,
        endChar: Int,
        selectedExcerpt: String,
        color: HighlightColor,
        note: String,
        existingHighlightId: Long?,
        onSavedId: ((Long) -> Unit)?,
    ) -> Unit,
    onDeleteHighlight: (highlightId: Long) -> Unit,
    onSaveScrollProgress: (sectionId: Long, sectionPosition: Int, sectionTitle: String, textPosition: Int, chapterProgressFraction: Float) -> Unit,
    onDownloadOffline: (editionId: Long) -> Unit,
    onPlayAudioLink: (
        link: BookAudioLink,
        playPassage: Boolean,
        passageOnlyMode: Boolean,
        customSeekMs: Long?,
        sliceStartMs: Long?,
        sliceEndMs: Long?,
    ) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onJumpToPassage: () -> Unit,
    onSetPassageOnlyMode: (Boolean) -> Unit,
    onCycleSpeed: () -> Unit,
    onRefreshSignedUrl: () -> Unit,
    onStopAudio: () -> Unit,
    onRecordReadingSeconds: (bookId: Int, deltaSeconds: Int) -> Unit,
    onSetTheme: (ReaderTheme) -> Unit,
    onSetReadingMode: (ReadingMode) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onSetFontStyle: (ReaderFontStyle) -> Unit,
    onSetTextAlign: (ReaderTextAlign) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var chromeVisible by remember { mutableStateOf(true) }
    var showTocSheet by remember { mutableStateOf(false) }
    var tocSheetTab by remember { mutableIntStateOf(0) } // 0 = Chapters, 1 = Audio, 2 = Notes
    var showSettingsSheet by remember { mutableStateOf(false) }
    var followAudio by remember { mutableStateOf(true) }
    var activeSelection by remember { mutableStateOf<ActivePassageSelection?>(null) }
    var noteEditorSelection by remember { mutableStateOf<ActivePassageSelection?>(null) }

    LaunchedEffect(state.edition?.editionId, state.currentSectionIndex) {
        activeSelection = null
    }

    val editionBookmarks = remember(cloudBookmarks, state.edition?.editionId) {
        val edId = state.edition?.editionId
        if (edId == null) emptyList() else cloudBookmarks.filter { it.editionId == edId }
    }
    val editionHighlights = remember(cloudHighlights, state.edition?.editionId) {
        val edId = state.edition?.editionId
        if (edId == null) emptyList() else cloudHighlights.filter { it.editionId == edId }
    }
    val bookmarkedTextIds = remember(editionBookmarks) {
        editionBookmarks.mapTo(HashSet()) { it.textId }
    }
    val highlightsByTextId = remember(editionHighlights) {
        editionHighlights.groupBy { it.textId }
    }

    LaunchedEffect(state.openTocNonce) {
        if (state.openTocNonce > 0) {
            tocSheetTab = if (state.openAudioTabOnToc && state.allEditionAudioLinks.isNotEmpty()) 1 else 0
            showTocSheet = true
        }
    }

    val edition = state.edition
    val sectionBundle = state.currentSectionBundle
    val contentLanguage = sectionBundle?.language ?: edition?.language ?: "ar"
    val isRtlContent = isRtlLanguageCode(contentLanguage)
    val contentDirection = if (isRtlContent) LayoutDirection.Rtl else LayoutDirection.Ltr
    // Authentic literary typeface: Arabic Naskh/Amiri for RTL, Editorial Serif (or Clean Sans) for Latin/Turkish
    val bodyFont: FontFamily = if (isRtlContent) {
        fontFamilyFor(settings.fontStyle)
    } else {
        if (settings.fontStyle == ReaderFontStyle.MODERN) UiLatinFontFamily else EditorialSerifFontFamily
    }
    val headingFont: FontFamily = if (isRtlContent) LiteraryArabicFontFamily else EditorialSerifFontFamily

    val hasAnyBookAudio = state.allEditionAudioLinks.isNotEmpty() ||
        state.bookLevelAudioLinks.isNotEmpty() ||
        (sectionBundle?.audioLinks?.isNotEmpty() == true)

    // Active reading time tracking
    var isLifecycleResumed by remember { mutableStateOf(true) }
    val latestRecordReading by rememberUpdatedState(onRecordReadingSeconds)
    val trackedBookId by rememberUpdatedState(cloudStatsBookId(edition?.editionId ?: 1L))
    var pendingSeconds by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE -> {
                    isLifecycleResumed = false
                    if (pendingSeconds > 0) {
                        latestRecordReading(trackedBookId, pendingSeconds)
                        pendingSeconds = 0
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (pendingSeconds > 0) {
                latestRecordReading(trackedBookId, pendingSeconds)
                pendingSeconds = 0
            }
        }
    }

    LaunchedEffect(edition?.editionId, sectionBundle != null, isLifecycleResumed) {
        if (!isLifecycleResumed || sectionBundle == null) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            pendingSeconds++
            if (pendingSeconds >= 10) {
                latestRecordReading(trackedBookId, pendingSeconds)
                pendingSeconds = 0
            }
        }
    }

    val chapterLinks = sectionBundle?.audioLinks.orEmpty()
    val liveDurationMap = remember(playbackState.recordingId, playbackState.durationMs) {
        val recId = playbackState.recordingId
        if (recId != null && playbackState.durationMs > 0L) mapOf(recId to playbackState.durationMs) else emptyMap()
    }
    val unifiedChapterAudio = remember(
        sectionBundle?.texts,
        sectionBundle?.audioLinks,
        sectionBundle?.verifiedWindows,
        liveDurationMap,
    ) {
        ChapterAudioTextSyncEngine.buildUnifiedChapterMap(
            texts = sectionBundle?.texts.orEmpty(),
            audioLinks = chapterLinks,
            verifiedWindows = sectionBundle?.verifiedWindows.orEmpty(),
            liveDurationByRecordingId = liveDurationMap,
        )
    }
    val orderedChapterLinks = unifiedChapterAudio.links
    val primaryChapterLink = orderedChapterLinks.firstOrNull()
    val activeChapterAudioLink = remember(orderedChapterLinks, playbackState.recordingId, playbackState.chapterId, sectionBundle?.section?.id) {
        if (playbackState.recordingId == null) null
        else {
            val match = orderedChapterLinks.firstOrNull { it.recordingId == playbackState.recordingId }
            // Guard multi-chapter episodes: only bind when playing THIS chapter (or recording belongs exclusively here)
            if (match != null && (playbackState.chapterId == null || playbackState.chapterId == sectionBundle?.section?.id)) {
                match
            } else {
                null
            }
        }
    }
    val isThisChapterPlaying = activeChapterAudioLink != null && playbackState.isActive
    val isThisBookPlaying = playbackState.isActive &&
        (isThisChapterPlaying || (edition != null && playbackState.editionId == edition.editionId))

    val syncTimeline = remember(unifiedChapterAudio, activeChapterAudioLink?.recordingId) {
        unifiedChapterAudio.timelineFor(activeChapterAudioLink?.recordingId)
    }

    fun playChapterLinkResolved(
        link: BookAudioLink,
        customSeekMs: Long? = null,
        forcePassageJump: Boolean = false,
    ) {
        val tl = unifiedChapterAudio.timelineFor(link.recordingId)
        val sliceStart = if (tl?.isSlicedEpisode == true) tl.chapterStartMs else null
        val sliceEnd = if (tl?.isSlicedEpisode == true) tl.chapterEndMs else null
        val seekTarget = customSeekMs ?: if (forcePassageJump && link.passageTimedToUploadedAudio && link.localStartMs != null) {
            link.localStartMs
        } else {
            tl?.chapterStartMs ?: 0L
        }
        followAudio = true
        onPlayAudioLink(link, forcePassageJump, false, seekTarget, sliceStart, sliceEnd)
    }

    // Zero-lag decoupled active paragraph collector: recomposes reader ONLY when speaker enters a new paragraph (~0.05Hz)!
    val activeParagraphIndex by produceState<Int?>(
        initialValue = null,
        key1 = syncTimeline,
        key2 = isThisChapterPlaying,
    ) {
        if (!isThisChapterPlaying || syncTimeline == null) {
            value = null
            return@produceState
        }
        playbackPositionMs
            .map { pos -> syncTimeline.activeParagraphIndexAt(pos) }
            .distinctUntilChanged()
            .collect { value = it }
    }

    val scrollListState = rememberLazyListState()
    val headerSlotOffset = if (orderedChapterLinks.isNotEmpty()) 2 else 1

    // ONLY real user finger drags turn off followAudio AND gently hide top chrome on downward reading scroll!
    val latestIsThisChapterPlaying by rememberUpdatedState(isThisChapterPlaying)
    LaunchedEffect(scrollListState) {
        scrollListState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start && latestIsThisChapterPlaying) {
                followAudio = false
            }
        }
    }
    LaunchedEffect(scrollListState) {
        var prevIdx = 0
        var prevOff = 0
        snapshotFlow { scrollListState.firstVisibleItemIndex to scrollListState.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (scrollListState.isScrollInProgress) {
                    val scrolledDown = idx > prevIdx || (idx == prevIdx && off > prevOff + 42)
                    val atTop = idx == 0 && off < 24
                    if (scrolledDown && (idx > 0 || off > 90)) {
                        chromeVisible = false
                    } else if (atTop) {
                        chromeVisible = true
                    }
                }
                prevIdx = idx
                prevOff = off
            }
    }

    LaunchedEffect(activeParagraphIndex, followAudio, settings.readingMode) {
        if (settings.readingMode != ReadingMode.SCROLL) return@LaunchedEffect
        val idx = activeParagraphIndex ?: return@LaunchedEffect
        if (followAudio) {
            val itemSlot = (idx + headerSlotOffset).coerceAtLeast(0)
            scrollParagraphIntoComfortableView(scrollListState, itemSlot)
        }
    }

    LaunchedEffect(sectionBundle?.section?.id, state.targetTextPosition, state.targetJumpNonce) {
        val targetPos = state.targetTextPosition
        val texts = sectionBundle?.texts.orEmpty()
        if (targetPos != null && texts.isNotEmpty()) {
            val idx = texts.indexOfFirst { it.position == targetPos }
            if (idx >= 0) {
                scrollListState.scrollToItem((idx + headerSlotOffset).coerceAtLeast(0))
            }
        } else if (sectionBundle != null) {
            scrollListState.scrollToItem(0)
        }
    }

    // Track exact paragraph scroll position & chapter completion (debounced inside ViewModel)
    val latestSaveScroll by rememberUpdatedState(onSaveScrollProgress)
    LaunchedEffect(scrollListState, sectionBundle?.section?.id, settings.readingMode) {
        if (settings.readingMode != ReadingMode.SCROLL) return@LaunchedEffect
        val bundle = sectionBundle ?: return@LaunchedEffect
        val texts = bundle.texts
        if (texts.isEmpty()) return@LaunchedEffect
        val sec = bundle.section
        val secTitle = sec.displayTitle(strings.isEnglish)
        snapshotFlow {
            val firstVis = scrollListState.firstVisibleItemIndex
            val lastVis = scrollListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: firstVis
            firstVis to lastVis
        }.distinctUntilChanged().collect { (firstVis, lastVis) ->
            val paraIdx = (firstVis - headerSlotOffset).coerceIn(0, texts.lastIndex)
            val bottomParaIdx = (lastVis - headerSlotOffset).coerceIn(0, texts.lastIndex)
            val frac = ((bottomParaIdx + 1).toFloat() / texts.size.toFloat()).coerceIn(0f, 1f)
            val textPos = texts[paraIdx].position
            latestSaveScroll(sec.id, sec.position, secTitle, textPos, frac)
        }
    }

    val totalSections = state.sections.size.coerceAtLeast(1)
    val bookProgressFraction = ((state.currentSectionIndex + 1).toFloat() / totalSections.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // 1. Main Reading Canvas (Scroll Mode OR Chapter-Per-Page HorizontalPager Mode)
        when {
            state.isLoadingEdition || (state.isLoadingSection && sectionBundle == null && settings.readingMode == ReadingMode.SCROLL) -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = palette.inkPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            state.error != null && sectionBundle == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = state.error,
                            fontFamily = uiFont,
                            fontSize = 14.sp,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                        QafPrimaryCapsule(
                            label = if (strings.isEnglish) "Retry" else "إعادة المحاولة",
                            onClick = { onSelectSection(state.currentSectionIndex, null) },
                            height = 42.dp,
                        )
                    }
                }
            }

            settings.readingMode == ReadingMode.PAGED && state.sections.isNotEmpty() -> {
                val pagerState = rememberPagerState(
                    initialPage = state.currentSectionIndex.coerceIn(0, state.sections.lastIndex),
                    pageCount = { state.sections.size },
                )
                LaunchedEffect(state.currentSectionIndex) {
                    if (pagerState.currentPage != state.currentSectionIndex &&
                        state.currentSectionIndex in state.sections.indices
                    ) {
                        pagerState.scrollToPage(state.currentSectionIndex)
                    }
                }
                LaunchedEffect(pagerState.settledPage) {
                    val settled = pagerState.settledPage
                    if (settled != state.currentSectionIndex && settled in state.sections.indices) {
                        onSelectSection(settled, null)
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize(),
                    ) { pageIdx ->
                        val sec = state.sections[pageIdx]
                        LaunchedEffect(sec.id) {
                            onEnsureSectionLoaded(pageIdx)
                        }
                        val pageBundle = state.loadedSectionBundles[sec.id]
                            ?: if (pageIdx == state.currentSectionIndex) sectionBundle else null

                        if (pageBundle == null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    color = palette.inkPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        } else {
                            val pageListState = rememberLazyListState()
                            val pageUnified = remember(pageBundle, liveDurationMap) {
                                if (pageIdx == state.currentSectionIndex) unifiedChapterAudio
                                else ChapterAudioTextSyncEngine.buildUnifiedChapterMap(
                                    texts = pageBundle.texts,
                                    audioLinks = pageBundle.audioLinks,
                                    verifiedWindows = pageBundle.verifiedWindows,
                                    liveDurationByRecordingId = liveDurationMap,
                                )
                            }
                            val pageIsPlaying = pageIdx == state.currentSectionIndex && isThisChapterPlaying
                            val pageActivePara = if (pageIsPlaying) activeParagraphIndex else null

                            LaunchedEffect(pageListState) {
                                pageListState.interactionSource.interactions.collect { interaction ->
                                    if (interaction is DragInteraction.Start && pageIsPlaying) {
                                        followAudio = false
                                    }
                                }
                            }
                            LaunchedEffect(pageListState) {
                                var prevIdx = 0
                                var prevOff = 0
                                snapshotFlow { pageListState.firstVisibleItemIndex to pageListState.firstVisibleItemScrollOffset }
                                    .collect { (idx, off) ->
                                        if (pageListState.isScrollInProgress) {
                                            val scrolledDown = idx > prevIdx || (idx == prevIdx && off > prevOff + 42)
                                            val atTop = idx == 0 && off < 24
                                            if (scrolledDown && (idx > 0 || off > 90)) {
                                                chromeVisible = false
                                            } else if (atTop) {
                                                chromeVisible = true
                                            }
                                        }
                                        prevIdx = idx
                                        prevOff = off
                                    }
                            }

                            LaunchedEffect(pageActivePara, followAudio) {
                                val idx = pageActivePara ?: return@LaunchedEffect
                                if (followAudio) {
                                    val offset = if (pageUnified.links.isNotEmpty()) 2 else 1
                                    scrollParagraphIntoComfortableView(pageListState, idx + offset)
                                }
                            }
                            LaunchedEffect(pageListState, pageBundle.section.id, pageIdx == state.currentSectionIndex) {
                                if (pageIdx != state.currentSectionIndex) return@LaunchedEffect
                                val texts = pageBundle.texts
                                if (texts.isEmpty()) return@LaunchedEffect
                                val offset = if (pageUnified.links.isNotEmpty()) 2 else 1
                                val secTitle = pageBundle.section.displayTitle(strings.isEnglish)
                                snapshotFlow {
                                    val firstVis = pageListState.firstVisibleItemIndex
                                    val lastVis = pageListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: firstVis
                                    firstVis to lastVis
                                }.distinctUntilChanged().collect { (firstVis, lastVis) ->
                                    val paraIdx = (firstVis - offset).coerceIn(0, texts.lastIndex)
                                    val bottomParaIdx = (lastVis - offset).coerceIn(0, texts.lastIndex)
                                    val frac = ((bottomParaIdx + 1).toFloat() / texts.size.toFloat()).coerceIn(0f, 1f)
                                    latestSaveScroll(pageBundle.section.id, pageBundle.section.position, secTitle, texts[paraIdx].position, frac)
                                }
                            }

                            ChapterTextColumn(
                                bundle = pageBundle,
                                chapterNumber = sec.position,
                                listState = pageListState,
                                settings = settings,
                                isRtlContent = isRtlContent,
                                bodyFont = bodyFont,
                                headingFont = headingFont,
                                activeParagraphIndex = pageActivePara,
                                targetTextPosition = if (pageIdx == state.currentSectionIndex) state.targetTextPosition else null,
                                bookmarkedTextIds = bookmarkedTextIds,
                                highlightsByTextId = highlightsByTextId,
                                activeSelection = activeSelection,
                                unifiedAudio = pageUnified,
                                isThisChapterPlaying = pageIsPlaying,
                                isPlayingAudio = playbackState.isPlaying,
                                activeRecordingId = playbackState.recordingId,
                                showBottomAudioSpace = isThisBookPlaying || activeSelection != null,
                                onToggleChrome = {
                                    if (activeSelection != null) activeSelection = null
                                    else chromeVisible = !chromeVisible
                                },
                                onPlayChapterLink = { link -> playChapterLinkResolved(link) },
                                onTogglePlayPause = onTogglePlayPause,
                                onTapParagraphSeek = { paraIdx ->
                                    val target = pageUnified.bestLinkForParagraph(paraIdx, playbackState.recordingId)
                                    if (target != null) {
                                        val (link, seekMs) = target
                                        followAudio = true
                                        if (pageIsPlaying && playbackState.recordingId == link.recordingId) {
                                            onSeekTo(seekMs)
                                        } else {
                                            playChapterLinkResolved(link, customSeekMs = seekMs)
                                        }
                                    }
                                },
                                onSelectionChanged = { block, startChar, endChar ->
                                    val prev = activeSelection
                                    val keepExisting = prev != null && prev.block.id == block.id
                                    activeSelection = ActivePassageSelection(
                                        block = block,
                                        section = pageBundle.section,
                                        startChar = startChar,
                                        endChar = endChar,
                                        existingHighlightId = if (keepExisting) prev?.existingHighlightId else null,
                                        activeColor = if (keepExisting) prev?.activeColor else null,
                                        note = if (keepExisting) prev?.note.orEmpty() else "",
                                    )
                                },
                                onInspectExistingHighlight = { block, hl ->
                                    val s = hl.startChar.coerceIn(0, block.text.length)
                                    val e = hl.endChar.coerceIn(s, block.text.length)
                                    activeSelection = ActivePassageSelection(
                                        block = block,
                                        section = pageBundle.section,
                                        startChar = s,
                                        endChar = e,
                                        existingHighlightId = hl.id,
                                        activeColor = hl.color,
                                        note = hl.note,
                                    )
                                },
                                onEditHighlightNote = { block, hl ->
                                    val s = hl.startChar.coerceIn(0, block.text.length)
                                    val e = hl.endChar.coerceIn(s, block.text.length)
                                    val sel = ActivePassageSelection(
                                        block = block,
                                        section = pageBundle.section,
                                        startChar = s,
                                        endChar = e,
                                        existingHighlightId = hl.id,
                                        activeColor = hl.color,
                                        note = hl.note,
                                    )
                                    activeSelection = sel
                                    noteEditorSelection = sel
                                },
                                onOpenExternalUrl = { url ->
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                },
                                showChapterNavFooter = false,
                                hasPrevious = false,
                                hasNext = false,
                                onPreviousChapter = {},
                                onNextChapter = {},
                            )
                        }
                    }
                }
            }

            sectionBundle != null -> {
                ChapterTextColumn(
                    bundle = sectionBundle,
                    chapterNumber = sectionBundle.section.position,
                    listState = scrollListState,
                    settings = settings,
                    isRtlContent = isRtlContent,
                    bodyFont = bodyFont,
                    headingFont = headingFont,
                    activeParagraphIndex = activeParagraphIndex,
                    targetTextPosition = state.targetTextPosition,
                    bookmarkedTextIds = bookmarkedTextIds,
                    highlightsByTextId = highlightsByTextId,
                    activeSelection = activeSelection,
                    unifiedAudio = unifiedChapterAudio,
                    isThisChapterPlaying = isThisChapterPlaying,
                    isPlayingAudio = playbackState.isPlaying,
                    activeRecordingId = playbackState.recordingId,
                    showBottomAudioSpace = isThisBookPlaying || activeSelection != null,
                    onToggleChrome = {
                        if (activeSelection != null) activeSelection = null
                        else chromeVisible = !chromeVisible
                    },
                    onPlayChapterLink = { link -> playChapterLinkResolved(link) },
                    onTogglePlayPause = onTogglePlayPause,
                    onTapParagraphSeek = { paraIdx ->
                        val target = unifiedChapterAudio.bestLinkForParagraph(paraIdx, playbackState.recordingId)
                        if (target != null) {
                            val (link, seekMs) = target
                            followAudio = true
                            if (isThisChapterPlaying && playbackState.recordingId == link.recordingId) {
                                onSeekTo(seekMs)
                            } else {
                                playChapterLinkResolved(link, customSeekMs = seekMs)
                            }
                        }
                    },
                    onSelectionChanged = { block, startChar, endChar ->
                        val prev = activeSelection
                        val keepExisting = prev != null && prev.block.id == block.id
                        activeSelection = ActivePassageSelection(
                            block = block,
                            section = sectionBundle.section,
                            startChar = startChar,
                            endChar = endChar,
                            existingHighlightId = if (keepExisting) prev?.existingHighlightId else null,
                            activeColor = if (keepExisting) prev?.activeColor else null,
                            note = if (keepExisting) prev?.note.orEmpty() else "",
                        )
                    },
                    onInspectExistingHighlight = { block, hl ->
                        val s = hl.startChar.coerceIn(0, block.text.length)
                        val e = hl.endChar.coerceIn(s, block.text.length)
                        activeSelection = ActivePassageSelection(
                            block = block,
                            section = sectionBundle.section,
                            startChar = s,
                            endChar = e,
                            existingHighlightId = hl.id,
                            activeColor = hl.color,
                            note = hl.note,
                        )
                    },
                    onEditHighlightNote = { block, hl ->
                        val s = hl.startChar.coerceIn(0, block.text.length)
                        val e = hl.endChar.coerceIn(s, block.text.length)
                        val sel = ActivePassageSelection(
                            block = block,
                            section = sectionBundle.section,
                            startChar = s,
                            endChar = e,
                            existingHighlightId = hl.id,
                            activeColor = hl.color,
                            note = hl.note,
                        )
                        activeSelection = sel
                        noteEditorSelection = sel
                    },
                    onOpenExternalUrl = { url ->
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    },
                    showChapterNavFooter = state.sections.size > 1,
                    hasPrevious = state.currentSectionIndex > 0,
                    hasNext = state.currentSectionIndex < state.sections.lastIndex,
                    onPreviousChapter = { onSelectSection(state.currentSectionIndex - 1, null) },
                    onNextChapter = { onSelectSection(state.currentSectionIndex + 1, null) },
                )
            }
        }

        // 1b. Soft top & bottom atmospheric breathing fades (text dissolves gently like fine paper, zero hard cuts)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .height(26.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.background, Color.Transparent),
                    )
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(34.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, palette.background.copy(alpha = 0.92f)),
                    )
                ),
        )

        // 2. Weightless Auto-Hiding Top Bar (dissolves cleanly — NEVER locked open during audio, zero hard divider!)
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(tween(180)) + slideInVertically { -it / 3 },
            exit = fadeOut(tween(160)) + slideOutVertically { -it / 3 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to palette.background,
                                0.80f to palette.background.copy(alpha = 0.96f),
                                1.0f to Color.Transparent,
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = adaptive.maxReaderChromeWidth)
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    QafCircleButton(
                        icon = BookIcons.BackArrow,
                        contentDescription = if (strings.isEnglish) "Back" else "رجوع",
                        size = 42.dp,
                        iconSize = 19.dp,
                        onClick = onBack,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = if (isRtlContent) Alignment.End else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = edition?.title.orEmpty(),
                            style = TextStyle(
                                fontFamily = headingFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary,
                                textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                                textAlign = if (isRtlContent) TextAlign.Right else TextAlign.Left,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (state.sections.isNotEmpty()) {
                            val secPos = state.currentSection?.position ?: (state.currentSectionIndex + 1)
                            Text(
                                text = if (isRtlContent && !strings.isEnglish) {
                                    "الفصل $secPos من ${state.sections.size}"
                                } else if (strings.isEnglish) {
                                    "Chapter $secPos of ${state.sections.size}"
                                } else {
                                    "الفصل $secPos من ${state.sections.size}"
                                },
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                color = palette.inkMuted,
                                maxLines = 1,
                            )
                        }
                    }

                    if (hasAnyBookAudio) {
                        // Pure bare glyph (no filled circle clutter!) — glows softly Burnished Brass while playing
                        QafCircleButton(
                            icon = if (isThisBookPlaying && playbackState.isPlaying) {
                                BookIcons.PauseFilled
                            } else {
                                BookIcons.Headphones
                            },
                            contentDescription = if (strings.isEnglish) "Listen" else "استمع",
                            size = 40.dp,
                            iconSize = 18.dp,
                            filledDark = false,
                            audioTinted = isThisBookPlaying || primaryChapterLink != null,
                            onClick = {
                                QafHaptics.tick(context, view)
                                if (isThisChapterPlaying) {
                                    onTogglePlayPause()
                                } else if (primaryChapterLink != null) {
                                    playChapterLinkResolved(primaryChapterLink)
                                } else if (isThisBookPlaying) {
                                    onTogglePlayPause()
                                } else {
                                    tocSheetTab = 1
                                    showTocSheet = true
                                }
                            },
                        )
                    }

                    QafCircleButton(
                        icon = BookIcons.Typography,
                        contentDescription = if (strings.isEnglish) "Appearance" else "المظهر والخط",
                        size = 40.dp,
                        iconSize = 18.dp,
                        onClick = {
                            QafHaptics.tick(context, view)
                            showSettingsSheet = true
                        },
                    )

                    QafCircleButton(
                        icon = BookIcons.QafMenu,
                        contentDescription = if (strings.isEnglish) "Contents" else "الفهرس",
                        size = 40.dp,
                        iconSize = 18.dp,
                        onClick = {
                            QafHaptics.tick(context, view)
                            tocSheetTab = 0
                            showTocSheet = true
                        },
                    )
                }
            }
        }

        // 3. Unified Floating Audio Capsule (Expanded Controls <-> Distraction-Free Whisper Pill!)
        AnimatedVisibility(
            visible = isThisBookPlaying && activeSelection == null,
            enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = adaptive.maxFloatingCapsuleWidth)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            FloatingReaderAudioCapsule(
                state = playbackState,
                positionMsFlow = playbackPositionMs,
                expanded = chromeVisible,
                showResync = isThisChapterPlaying && !followAudio && activeParagraphIndex != null,
                onExpand = { chromeVisible = true },
                onResync = {
                    followAudio = true
                    activeParagraphIndex?.let { idx ->
                        scope.launch {
                            val slot = (idx + headerSlotOffset).coerceAtLeast(0)
                            scrollParagraphIntoComfortableView(scrollListState, slot, force = true)
                        }
                    }
                },
                onTogglePlayPause = onTogglePlayPause,
                onSeekTo = { targetMs ->
                    followAudio = true
                    onSeekTo(targetMs)
                },
                onSeekBy = { deltaMs ->
                    followAudio = true
                    onSeekBy(deltaMs)
                },
                onTogglePassageOnly = { onSetPassageOnlyMode(!playbackState.passageOnlyMode) },
                onJumpToPassage = {
                    followAudio = true
                    onJumpToPassage()
                },
                onCycleSpeed = onCycleSpeed,
                onRetry = onRefreshSignedUrl,
                onClose = onStopAudio,
            )
        }

        // 4a. Whisper-Quiet Reading Progress Hairline (when reading silently & chrome is hidden!)
        AnimatedVisibility(
            visible = !chromeVisible && !isThisBookPlaying && activeSelection == null && state.sections.isNotEmpty(),
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = adaptive.maxFloatingCapsuleWidth)
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 8.dp),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(palette.divider.copy(alpha = 0.65f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(bookProgressFraction)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.55f)),
                    )
                }
            }
        }

        // 4b. Unified Floating Reading Capsule (matches QafFloatingPillDock's exact calm visual essence!)
        AnimatedVisibility(
            visible = chromeVisible && !isThisBookPlaying && activeSelection == null && state.sections.isNotEmpty(),
            enter = fadeIn(tween(170)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = adaptive.maxFloatingCapsuleWidth)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                val pillShape = CircleShape
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .shadow(
                            elevation = if (palette.isDark) 8.dp else 12.dp,
                            shape = pillShape,
                            ambientColor = Color.Black.copy(alpha = 0.14f),
                            spotColor = Color.Black.copy(alpha = 0.18f),
                        )
                        .clip(pillShape)
                        .background(palette.surfaceElevated)
                        .border(0.7.dp, palette.cardBorder, pillShape)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val canPrev = state.currentSectionIndex > 0
                    val canNext = state.currentSectionIndex < state.sections.lastIndex

                    QafCircleButton(
                        icon = BookIcons.ChevronBack,
                        contentDescription = strings.previous,
                        size = 38.dp,
                        iconSize = 16.dp,
                        enabled = canPrev,
                        onClick = {
                            QafHaptics.tick(context, view)
                            onSelectSection(state.currentSectionIndex - 1, null)
                        },
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .qafBounceClick(pressedScale = 0.98f) {
                                QafHaptics.tick(context, view)
                                tocSheetTab = 0
                                showTocSheet = true
                            }
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = state.currentSection?.displayTitle(strings.isEnglish).orEmpty(),
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = palette.inkPrimary,
                                textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${(bookProgressFraction * 100f).toInt().coerceAtLeast(1)}%",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = palette.accent,
                        )
                    }

                    QafCircleButton(
                        icon = BookIcons.ChevronForward,
                        contentDescription = strings.next,
                        size = 38.dp,
                        iconSize = 16.dp,
                        enabled = canNext,
                        onClick = {
                            QafHaptics.tick(context, view)
                            onSelectSection(state.currentSectionIndex + 1, null)
                        },
                    )
                }
            }
        }

        // 4c. Precision Floating Highlight & Note Capsule (appears smoothly when selecting text or tapping a highlight!)
        FloatingHighlightCapsule(
            selection = activeSelection,
            isBookmarked = activeSelection?.block?.id in bookmarkedTextIds,
            onApplyColor = { color ->
                val sel = activeSelection ?: return@FloatingHighlightCapsule
                val secTitle = sel.section.displayTitle(strings.isEnglish)
                activeSelection = sel.copy(activeColor = color)
                onSaveHighlight(
                    sel.block,
                    secTitle,
                    sel.section.position,
                    sel.startChar,
                    sel.endChar,
                    sel.selectedText,
                    color,
                    sel.note,
                    sel.existingHighlightId,
                ) { savedId ->
                    activeSelection = activeSelection?.let { cur ->
                        if (cur.block.id == sel.block.id && cur.startChar == sel.startChar && cur.endChar == sel.endChar) {
                            cur.copy(existingHighlightId = savedId, activeColor = color)
                        } else cur
                    }
                }
            },
            onExpandSentence = {
                val sel = activeSelection ?: return@FloatingHighlightCapsule
                val expanded = TextSpanSelectionEngine.sentenceSpanFor(sel.block.text, sel.startChar, sel.endChar)
                val updated = sel.copy(startChar = expanded.start, endChar = expanded.end)
                activeSelection = updated
                if (updated.existingHighlightId != null && updated.activeColor != null) {
                    onSaveHighlight(
                        updated.block,
                        updated.section.displayTitle(strings.isEnglish),
                        updated.section.position,
                        updated.startChar,
                        updated.endChar,
                        updated.selectedText,
                        updated.activeColor,
                        updated.note,
                        updated.existingHighlightId,
                        null,
                    )
                }
            },
            onExpandParagraph = {
                val sel = activeSelection ?: return@FloatingHighlightCapsule
                val updated = sel.copy(startChar = 0, endChar = sel.block.text.length)
                activeSelection = updated
                if (updated.existingHighlightId != null && updated.activeColor != null) {
                    onSaveHighlight(
                        updated.block,
                        updated.section.displayTitle(strings.isEnglish),
                        updated.section.position,
                        updated.startChar,
                        updated.endChar,
                        updated.selectedText,
                        updated.activeColor,
                        updated.note,
                        updated.existingHighlightId,
                        null,
                    )
                }
            },
            onOpenNoteEditor = {
                noteEditorSelection = activeSelection
            },
            onToggleBookmark = {
                val sel = activeSelection ?: return@FloatingHighlightCapsule
                onToggleBookmark(sel.block, sel.section.displayTitle(strings.isEnglish), sel.section.position)
            },
            onCopy = {
                val sel = activeSelection ?: return@FloatingHighlightCapsule
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText(edition?.title ?: "Passage", sel.selectedText))
                Toast.makeText(
                    context,
                    if (strings.isEnglish) "Copied text" else "تم نسخ النص",
                    Toast.LENGTH_SHORT,
                ).show()
                activeSelection = null
            },
            onShare = {
                val sel = activeSelection ?: return@FloatingHighlightCapsule
                val secTitle = sel.section.displayTitle(strings.isEnglish)
                val shareBody = buildString {
                    append("«").append(sel.selectedText).append("»")
                    edition?.title?.takeIf { it.isNotBlank() }?.let {
                        append("\n\n— ").append(it)
                        if (secTitle.isNotBlank()) append(" · ").append(secTitle)
                    }
                }
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareBody)
                }
                runCatching {
                    context.startActivity(
                        Intent.createChooser(
                            send,
                            if (strings.isEnglish) "Share quote" else "مشاركة الاقتباس",
                        )
                    )
                }
                activeSelection = null
            },
            onDeleteHighlight = {
                val hlId = activeSelection?.existingHighlightId
                if (hlId != null) {
                    onDeleteHighlight(hlId)
                }
                activeSelection = null
            },
            onDismiss = { activeSelection = null },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    // 5. Typography & Reading Mode Sheet (`Aa`)
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = adaptive.sheetMaxWidth,
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ReaderTheme.entries.forEach { theme ->
                        val swatch = paletteFor(theme)
                        val selected = settings.theme == theme
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .qafBounceClick(pressedScale = 0.97f, onClick = { onSetTheme(theme) }),
                            shape = RoundedCornerShape(16.dp),
                            color = swatch.background,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 0.85.dp,
                                color = if (selected) palette.accent else palette.cardBorder,
                            ),
                        ) {
                            Text(
                                text = strings.themeLabel(theme),
                                fontFamily = uiFont,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 13.sp,
                                color = swatch.inkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                }

                QafSlidingSegmentedControl(
                    items = listOf(
                        SegmentedItem(ReadingMode.SCROLL, strings.modeLabel(ReadingMode.SCROLL), BookIcons.ScrollVertical),
                        SegmentedItem(ReadingMode.PAGED, strings.modeLabel(ReadingMode.PAGED), BookIcons.PagesHorizontal),
                    ),
                    selected = settings.readingMode,
                    onSelect = onSetReadingMode,
                )

                // Typeface selector (Arabic Naskh/Amiri/Modern OR Latin Serif/Sans)
                if (isRtlContent) {
                    QafSlidingSegmentedControl(
                        items = ReaderFontStyle.entries.map { SegmentedItem(it, strings.fontLabel(it)) },
                        selected = settings.fontStyle,
                        onSelect = onSetFontStyle,
                    )
                } else {
                    val latinChoice = if (settings.fontStyle == ReaderFontStyle.MODERN) ReaderFontStyle.MODERN else ReaderFontStyle.NASKH
                    QafSlidingSegmentedControl(
                        items = listOf(
                            SegmentedItem(ReaderFontStyle.NASKH, if (strings.isEnglish) "Book Serif" else "كلاسيكي"),
                            SegmentedItem(ReaderFontStyle.MODERN, if (strings.isEnglish) "Clean Sans" else "حديث"),
                        ),
                        selected = latinChoice,
                        onSelect = onSetFontStyle,
                    )
                }

                val startAlignLabel = if (isRtlContent) {
                    strings.alignLabel(ReaderTextAlign.START)
                } else {
                    if (strings.isEnglish) "Left" else "محاذاة لليسار"
                }
                QafSlidingSegmentedControl(
                    items = listOf(
                        SegmentedItem(ReaderTextAlign.START, startAlignLabel),
                        SegmentedItem(ReaderTextAlign.JUSTIFY, strings.alignLabel(ReaderTextAlign.JUSTIFY)),
                    ),
                    selected = settings.textAlign,
                    onSelect = onSetTextAlign,
                )

                QafSmoothSliderRow(
                    label = strings.fontSize,
                    valueText = "${settings.fontSizeSp.toInt()} sp",
                    value = settings.fontSizeSp,
                    valueRange = 15f..28f,
                    stepSize = 1f,
                    onPreviewValue = onSetFontSize,
                    onCommitValue = onSetFontSize,
                )

                QafSmoothSliderRow(
                    label = strings.lineSpacing,
                    valueText = String.format(Locale.US, "%.2f×", settings.lineHeightMultiplier),
                    value = settings.lineHeightMultiplier,
                    valueRange = 1.50f..2.30f,
                    stepSize = 0.05f,
                    onPreviewValue = onSetLineHeight,
                    onCommitValue = onSetLineHeight,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.keepScreenOn,
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        color = palette.inkPrimary,
                    )
                    QafToggleSwitch(
                        checked = settings.keepScreenOn,
                        onCheckedChange = onSetKeepScreenOn,
                    )
                }
            }
        }
    }

    // 6. Flat Hairline-Separated Contents & Audio Sheet (strictly respects book RTL/LTR direction even in English UI!)
    if (showTocSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTocSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = adaptive.sheetMaxWidth,
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.84f)
                        .navigationBarsPadding(),
                ) {
                    Text(
                        text = edition?.title.orEmpty(),
                        style = TextStyle(
                            fontFamily = headingFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.inkPrimary,
                            textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                            textAlign = TextAlign.Start,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 6.dp),
                    )

                    // Quiet one-tap Offline Book Download pill
                    edition?.let { currentEd ->
                        val dl = offlineDownloadProgress
                        val isDownloading = dl?.isDownloading == true
                        val savedOffline = isOfflineDownloaded || dl?.isComplete == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (savedOffline) palette.accentSoft else palette.surfaceSubtle)
                                    .qafBounceClick(pressedScale = 0.96f) {
                                        if (!isDownloading) {
                                            QafHaptics.tick(context, view)
                                            onDownloadOffline(currentEd.editionId)
                                        }
                                    }
                                    .padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        color = palette.accent,
                                        strokeWidth = 1.8.dp,
                                        modifier = Modifier.size(13.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (savedOffline) BookIcons.Check else BookIcons.Download,
                                        contentDescription = null,
                                        tint = if (savedOffline) palette.accent else palette.inkSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Text(
                                    text = when {
                                        isDownloading && (dl?.totalChapters ?: 0) > 0 ->
                                            if (strings.isEnglish) "Saving ${dl!!.downloadedChapters}/${dl.totalChapters}…"
                                            else "جاري الحفظ ${dl!!.downloadedChapters}/${dl.totalChapters}…"
                                        isDownloading ->
                                            if (strings.isEnglish) "Saving offline…" else "جاري الحفظ…"
                                        savedOffline ->
                                            if (strings.isEnglish) "Saved offline" else "محفوظ دون إنترنت"
                                        else ->
                                            if (strings.isEnglish) "Save book offline" else "حفظ الكتاب دون إنترنت"
                                    },
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = if (savedOffline) palette.accent else palette.inkPrimary,
                                )
                            }
                            if (isDownloading && (dl?.totalChapters ?: 0) > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(palette.divider),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(dl!!.fraction)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                    )
                                }
                            }
                        }
                    }

                    // Clean Editorial Underline Tab Bar (Chapters | Audio | Notes)
                    val bookNotesCount = editionHighlights.size + editionBookmarks.size
                    val tocTabs = buildList {
                        add(0 to (if (strings.isEnglish) "Chapters (${state.sections.size})" else "الفصول (${state.sections.size})"))
                        if (hasAnyBookAudio) {
                            add(1 to (if (strings.isEnglish) "Audio (${state.allEditionAudioLinks.size})" else "الصوتيات (${state.allEditionAudioLinks.size})"))
                        }
                        if (bookNotesCount > 0) {
                            add(2 to (if (strings.isEnglish) "Notes ($bookNotesCount)" else "ملاحظات ($bookNotesCount)"))
                        }
                    }
                    if (tocTabs.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                        ) {
                            tocTabs.forEach { (tabIdx, label) ->
                                val sel = tocSheetTab == tabIdx
                                val tabTint = if (tabIdx == 1) palette.audioAccent else palette.accent
                                Column(
                                    modifier = Modifier
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { tocSheetTab = tabIdx },
                                        )
                                        .padding(top = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 13.5.sp,
                                            color = if (sel) tabTint else palette.inkMuted,
                                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                        ),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                            .background(if (sel) tabTint else Color.Transparent),
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider, thickness = 0.65.dp)

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        if (tocSheetTab == 0) {
                            itemsIndexed(state.sections, key = { _, s -> s.id }) { idx, sec ->
                                val isCurrent = idx == state.currentSectionIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isCurrent) palette.accentSoft else Color.Transparent)
                                        .clickable {
                                            showTocSheet = false
                                            onSelectSection(idx, null)
                                        }
                                        .padding(horizontal = 24.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = sec.position.toString(),
                                        fontFamily = uiFont,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp,
                                        color = if (isCurrent) palette.accent else palette.inkMuted,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier.width(26.dp),
                                    )
                                    Text(
                                        text = sec.displayTitle(strings.isEnglish),
                                        style = TextStyle(
                                            fontFamily = bodyFont,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 14.5.sp,
                                            color = if (isCurrent) palette.accent else palette.inkPrimary,
                                            textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                                            textAlign = TextAlign.Start,
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (sec.audioCount > 0) {
                                        Icon(
                                            imageVector = BookIcons.Headphones,
                                            contentDescription = null,
                                            tint = palette.audioAccent,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                if (idx < state.sections.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 24.dp),
                                        color = palette.divider.copy(alpha = 0.7f),
                                        thickness = 0.5.dp,
                                    )
                                }
                            }
                        } else if (tocSheetTab == 1) {
                            itemsIndexed(
                                items = state.allEditionAudioLinks,
                                key = { _, it -> "ed_audio_${it.recordingId}_${it.chapterId}_${it.localStartMs}" },
                            ) { idx, link ->
                                val isPlayingThis = playbackState.recordingId == link.recordingId &&
                                    playbackState.isPlaying &&
                                    (link.chapterId == null || playbackState.chapterId == link.chapterId)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isPlayingThis) palette.audioSurface else Color.Transparent)
                                        .clickable {
                                            showTocSheet = false
                                            val targetChId = link.chapterId
                                            if (targetChId != null) {
                                                val targetIdx = state.sections.indexOfFirst { it.id == targetChId }
                                                if (targetIdx >= 0 && targetIdx != state.currentSectionIndex) {
                                                    onSelectSection(targetIdx, null)
                                                }
                                            }
                                            if (targetChId != null && targetChId == sectionBundle?.section?.id) {
                                                playChapterLinkResolved(link)
                                            } else {
                                                followAudio = true
                                                onPlayAudioLink(link, link.passageTimedToUploadedAudio, false, null, null, null)
                                            }
                                        }
                                        .padding(horizontal = 24.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) BookIcons.PauseFilled else BookIcons.PlayFilled,
                                        contentDescription = null,
                                        tint = palette.audioAccent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = link.chapterTitle?.takeIf { it.isNotBlank() } ?: link.recordingTitle,
                                            style = TextStyle(
                                                fontFamily = bodyFont,
                                                fontWeight = if (isPlayingThis) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 14.5.sp,
                                                color = palette.inkPrimary,
                                                textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                                                textAlign = TextAlign.Start,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        val sub = buildList {
                                            link.chapterPosition?.let { add(if (strings.isEnglish) "Chapter $it" else "الفصل $it") }
                                            if (link.passageTimedToUploadedAudio && link.localStartMs != null) {
                                                add(
                                                    if (strings.isEnglish) "Starts ${formatDurationMs(link.localStartMs)}"
                                                    else "يبدأ ${formatDurationMs(link.localStartMs)}"
                                                )
                                            } else {
                                                link.audioDurationMs?.let { add(formatDurationMs(it)) }
                                            }
                                        }.joinToString(", ")
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 12.sp,
                                                    color = palette.inkSecondary,
                                                    textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                                ),
                                            )
                                        }
                                    }
                                }
                                if (idx < state.allEditionAudioLinks.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 24.dp),
                                        color = palette.divider.copy(alpha = 0.7f),
                                        thickness = 0.5.dp,
                                    )
                                }
                            }

                            if (state.editionExternalReferences.isNotEmpty()) {
                                item(key = "sheet_ext_refs") {
                                    Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                                        ExternalAudioReferenceSection(
                                            refs = state.editionExternalReferences,
                                            onOpenUrl = { url ->
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                            },
                                        )
                                    }
                                }
                            }
                        } else if (tocSheetTab == 2) {
                            items(editionHighlights, key = { "toc_hl_${it.id}" }) { hl ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showTocSheet = false
                                            val targetIdx = state.sections.indexOfFirst { it.id == hl.sectionId }
                                            if (targetIdx >= 0) {
                                                onSelectSection(targetIdx, hl.textPosition)
                                            }
                                        }
                                        .padding(horizontal = 24.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(palette.highlightSwatch(hl.color)),
                                        )
                                        Text(
                                            text = hl.sectionTitle.ifBlank {
                                                if (strings.isEnglish) "Chapter ${hl.sectionPosition}" else "الفصل ${hl.sectionPosition}"
                                            },
                                            fontFamily = uiFont,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.5.sp,
                                            color = palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = hl.excerpt,
                                        style = TextStyle(
                                            fontFamily = bodyFont,
                                            fontSize = 14.sp,
                                            lineHeight = 22.sp,
                                            color = palette.inkPrimary,
                                            textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                                            textAlign = TextAlign.Start,
                                        ),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.highlightFill(hl.color))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                    )
                                    if (hl.note.isNotBlank()) {
                                        Text(
                                            text = hl.note,
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 12.5.sp,
                                                lineHeight = 18.sp,
                                                color = palette.inkSecondary,
                                                textDirection = TextDirection.Content,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    color = palette.divider.copy(alpha = 0.65f),
                                    thickness = 0.5.dp,
                                )
                            }
                            items(editionBookmarks, key = { "toc_bm_${it.textId}" }) { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showTocSheet = false
                                            val targetIdx = state.sections.indexOfFirst { it.id == bm.sectionId }
                                            if (targetIdx >= 0) {
                                                onSelectSection(targetIdx, bm.textPosition)
                                            }
                                        }
                                        .padding(horizontal = 24.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = BookIcons.BookmarkFilled,
                                        contentDescription = null,
                                        tint = palette.audioAccent,
                                        modifier = Modifier
                                            .padding(top = 3.dp)
                                            .size(14.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = bm.sectionTitle.ifBlank {
                                                if (strings.isEnglish) "Chapter ${bm.sectionPosition}" else "الفصل ${bm.sectionPosition}"
                                            },
                                            fontFamily = uiFont,
                                            fontSize = 11.5.sp,
                                            color = palette.inkMuted,
                                        )
                                        Text(
                                            text = bm.excerpt,
                                            style = TextStyle(
                                                fontFamily = bodyFont,
                                                fontSize = 13.5.sp,
                                                lineHeight = 21.sp,
                                                color = palette.inkPrimary,
                                                textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                                                textAlign = TextAlign.Start,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    color = palette.divider.copy(alpha = 0.65f),
                                    thickness = 0.5.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 7. Focused Distraction-Free Note Sheet (opened only when tapping Note icon or an existing note chip)
    noteEditorSelection?.let { sel ->
        HighlightNoteEditorSheet(
            selection = sel,
            isRtlContent = isRtlContent,
            bodyFont = bodyFont,
            onDismiss = { noteEditorSelection = null },
            onSave = { color, note ->
                val secTitle = sel.section.displayTitle(strings.isEnglish)
                onSaveHighlight(
                    sel.block,
                    secTitle,
                    sel.section.position,
                    sel.startChar,
                    sel.endChar,
                    sel.selectedText,
                    color,
                    note,
                    sel.existingHighlightId,
                ) { savedId ->
                    activeSelection = activeSelection?.let { cur ->
                        if (cur.block.id == sel.block.id) {
                            cur.copy(existingHighlightId = savedId, activeColor = color, note = note)
                        } else cur
                    }
                }
                noteEditorSelection = null
                activeSelection = null
            },
            onDelete = if (sel.existingHighlightId != null) {
                {
                    onDeleteHighlight(sel.existingHighlightId)
                    noteEditorSelection = null
                    activeSelection = null
                }
            } else null,
        )
    }
}

private suspend fun scrollParagraphIntoComfortableView(
    listState: androidx.compose.foundation.lazy.LazyListState,
    itemSlot: Int,
    force: Boolean = false,
) {
    val layoutInfo = listState.layoutInfo
    val vpHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
    if (!force) {
        val visible = layoutInfo.visibleItemsInfo.firstOrNull { it.index == itemSlot }
        val minComfortTop = (vpHeight * 0.04f).toInt()
        val maxComfortTop = (vpHeight * 0.56f).toInt()
        val maxComfortBottom = (vpHeight - layoutInfo.afterContentPadding - (vpHeight * 0.08f).toInt())
        if (visible != null &&
            visible.offset >= minComfortTop &&
            visible.offset <= maxComfortTop &&
            (visible.offset + visible.size) <= maxComfortBottom
        ) {
            return
        }
    }
    // Place paragraph calmly ~10% below top contentPadding (safely clear of top header!)
    val desiredOffset = -(vpHeight * 0.10f).toInt()
    runCatching { listState.animateScrollToItem(index = itemSlot, scrollOffset = desiredOffset) }
}

@Composable
private fun ChapterTextColumn(
    bundle: CloudSectionTextsBundle,
    chapterNumber: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    settings: ReaderSettings,
    isRtlContent: Boolean,
    bodyFont: FontFamily,
    headingFont: FontFamily,
    activeParagraphIndex: Int?,
    targetTextPosition: Int?,
    bookmarkedTextIds: Set<Long>,
    highlightsByTextId: Map<Long, List<CloudHighlight>>,
    activeSelection: ActivePassageSelection?,
    unifiedAudio: ChapterUnifiedAudioMap,
    isThisChapterPlaying: Boolean,
    isPlayingAudio: Boolean,
    activeRecordingId: String?,
    showBottomAudioSpace: Boolean,
    onToggleChrome: () -> Unit,
    onPlayChapterLink: (BookAudioLink) -> Unit,
    onTogglePlayPause: () -> Unit,
    onTapParagraphSeek: (paragraphIndex: Int) -> Unit,
    onSelectionChanged: (block: CloudTextBlock, startChar: Int, endChar: Int) -> Unit,
    onInspectExistingHighlight: (block: CloudTextBlock, highlight: CloudHighlight) -> Unit,
    onEditHighlightNote: (block: CloudTextBlock, highlight: CloudHighlight) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    showChapterNavFooter: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current
    val contentDirection = if (isRtlContent) LayoutDirection.Rtl else LayoutDirection.Ltr
    val chapterLinks = unifiedAudio.links

    // Natural book rag for Latin/Turkish unless explicitly justified; honors user preference for Arabic
    val textAlignment = when {
        !isRtlContent && settings.textAlign == ReaderTextAlign.JUSTIFY -> TextAlign.Start
        settings.textAlign == ReaderTextAlign.JUSTIFY -> TextAlign.Justify
        else -> TextAlign.Start
    }

    // Optical typography scaling so Latin Serif & Arabic Naskh carry the exact same print weight
    val adaptive = LocalAdaptiveLayout.current
    val effectiveBodySp = if (isRtlContent) settings.fontSizeSp else (settings.fontSizeSp - 3.5f).coerceAtLeast(15f)
    val effectiveLineMult = if (isRtlContent) settings.lineHeightMultiplier else (settings.lineHeightMultiplier - 0.35f).coerceAtLeast(1.52f)
    // Symmetric editorial side margins keep book prose at a calm ~65-72 char measure on foldables & tablets
    // while keeping the entire glass surface scrollable with either thumb!
    val symmetricHorizontalPad = if (adaptive.maxReaderProseWidth.isSpecified && adaptive.maxReaderProseWidth != Dp.Infinity) {
        ((adaptive.windowWidthDp - adaptive.maxReaderProseWidth) / 2f).coerceAtLeast(adaptive.readerHorizontalMargin)
    } else {
        adaptive.readerHorizontalMargin
    }

    // Constant inner 10dp paragraph padding + symmetric outer margin with ZERO reflow on highlight changes!
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleChrome,
            ),
        contentPadding = PaddingValues(
            start = symmetricHorizontalPad,
            end = symmetricHorizontalPad,
            top = 76.dp,
            bottom = if (showBottomAudioSpace) 172.dp else 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Editorial Print-Edition Chapter Opening
        item(key = "sec_hdr_${bundle.section.id}") {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = bundle.section.partTitle?.takeIf { it.isNotBlank() }
                            ?: if (isRtlContent) "الفصل $chapterNumber" else "Chapter $chapterNumber",
                        style = TextStyle(
                            fontFamily = if (isRtlContent) UiArabicFontFamily else uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.accent,
                            textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                            textAlign = TextAlign.Start,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = bundle.section.displayTitle(strings.isEnglish),
                        style = TextStyle(
                            fontFamily = headingFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (effectiveBodySp + 8f).sp,
                            lineHeight = ((effectiveBodySp + 8f) * 1.28f).sp,
                            color = palette.inkPrimary,
                            textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                            textAlign = TextAlign.Start,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .width(32.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(palette.audioAccent.copy(alpha = 0.72f)),
                    )
                }
            }
        }

        // Quiet Borderless Inline Listen Pill (zero loud bordered card walls interrupting the book page!)
        if (chapterLinks.isNotEmpty()) {
            item(key = "sec_audio_${bundle.section.id}") {
                val activeLink = chapterLinks.firstOrNull { it.recordingId == activeRecordingId } ?: chapterLinks.first()
                val activeTl = unifiedAudio.timelineFor(activeLink.recordingId)
                val playingThis = isThisChapterPlaying && activeRecordingId == activeLink.recordingId && isPlayingAudio
                val isCrossLang = activeLink.isCrossLanguageAudio
                val audioLangLabel = activeLink.audioLanguage?.let { languageDisplayName(it, strings.isEnglish) }
                val syncTag = when {
                    isCrossLang && activeTl?.isVerificationBacked == true -> if (strings.isEnglish) "$audioLangLabel · Synced" else "$audioLangLabel · متزامن"
                    isCrossLang && !audioLangLabel.isNullOrBlank() -> if (strings.isEnglish) "$audioLangLabel audio" else "صوت $audioLangLabel"
                    activeLink.isExcerpt && activeTl?.isVerificationBacked == true -> if (strings.isEnglish) "Synced excerpt" else "مقطع متزامن"
                    activeTl?.isVerificationBacked == true -> if (strings.isEnglish) "Synced" else "متزامن"
                    else -> null
                }

                val durationDisplayMs = when {
                    activeTl != null && activeTl.isSlicedEpisode -> activeTl.chapterDurationMs
                    activeLink.audioDurationMs != null && activeLink.audioDurationMs > 0L -> activeLink.audioDurationMs
                    else -> null
                }

                CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (playingThis) palette.accentSoft else palette.surfaceSubtle)
                                    .qafBounceClick(pressedScale = 0.96f) {
                                        QafHaptics.tick(context, view)
                                        if (playingThis) onTogglePlayPause()
                                        else onPlayChapterLink(activeLink)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (playingThis) BookIcons.PauseFilled else BookIcons.PlayFilled,
                                    contentDescription = null,
                                    tint = if (playingThis) palette.accent else palette.audioAccent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = buildString {
                                        append(
                                            if (playingThis) {
                                                if (strings.isEnglish) "Listening" else "جاري الاستماع"
                                            } else {
                                                if (strings.isEnglish) "Listen" else "استمع"
                                            }
                                        )
                                        if (durationDisplayMs != null) {
                                            append(" · ")
                                            append(formatDurationMs(durationDisplayMs))
                                        }
                                    },
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = if (playingThis) palette.accent else palette.inkPrimary,
                                        textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                    ),
                                )
                            }

                            if (!syncTag.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (activeTl?.isVerificationBacked == true) {
                                        Icon(
                                            imageVector = BookIcons.Check,
                                            contentDescription = null,
                                            tint = palette.accent.copy(alpha = 0.85f),
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                    Text(
                                        text = syncTag,
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 11.5.sp,
                                            color = palette.inkMuted,
                                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Multi-part chapter selector (e.g. Part 1 / Part 2 in Turuq al-Irshad)
                        if (chapterLinks.size > 1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                chapterLinks.forEachIndexed { partIdx, partLink ->
                                    val isPartActive = isThisChapterPlaying && activeRecordingId == partLink.recordingId
                                    val partLabel = if (strings.isEnglish) "Part ${partIdx + 1}" else "الجزء ${partIdx + 1}"
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isPartActive) palette.ctaContainer
                                                else palette.surfaceSubtle
                                            )
                                            .qafBounceClick(pressedScale = 0.95f) {
                                                QafHaptics.tick(context, view)
                                                onPlayChapterLink(partLink)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = partLabel,
                                            fontFamily = uiFont,
                                            fontWeight = if (isPartActive) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 11.5.sp,
                                            color = if (isPartActive) palette.ctaContent else palette.inkSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calm Optical-Focus Prose Paragraphs: whisper wash + gentle non-active ink softening + 0px layout shift!
        itemsIndexed(
            items = bundle.texts,
            key = { _, block -> block.id },
        ) { idx, block ->
            val isHeading = block.kind.contains("head", ignoreCase = true) ||
                block.kind.contains("title", ignoreCase = true)
            val isQuote = block.kind.contains("quote", ignoreCase = true) ||
                block.kind.contains("quran", ignoreCase = true) ||
                block.kind.contains("verse", ignoreCase = true)
            val isSpokenNow = activeParagraphIndex == idx
            val isTarget = targetTextPosition != null && block.position == targetTextPosition
            val isBookmarked = block.id in bookmarkedTextIds
            val paraHighlights = highlightsByTextId[block.id].orEmpty()
            val paraSelection = activeSelection?.takeIf { it.block.id == block.id }
            val hasActiveAudioFocus = isThisChapterPlaying && activeParagraphIndex != null
            val canSeekThisParagraph = chapterLinks.isNotEmpty() &&
                unifiedAudio.bestLinkForParagraph(idx, activeRecordingId) != null

            val bgColor by animateColorAsState(
                targetValue = when {
                    isSpokenNow -> palette.audioFocusFill
                    isTarget -> palette.highlightGold
                    else -> Color.Transparent
                },
                animationSpec = tween(240),
                label = "para_bg_$idx",
            )
            val barColor by animateColorAsState(
                targetValue = when {
                    isSpokenNow -> palette.accent
                    isBookmarked -> palette.audioAccent
                    isQuote -> palette.accent.copy(alpha = 0.42f)
                    else -> Color.Transparent
                },
                animationSpec = tween(240),
                label = "para_bar_$idx",
            )
            val textFocusAlpha by animateFloatAsState(
                targetValue = if (hasActiveAudioFocus && !isSpokenNow) 0.68f else 1f,
                animationSpec = tween(260),
                label = "para_alpha_$idx",
            )

            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .drawBehind {
                            if (barColor.alpha > 0.01f) {
                                val barW = 2.4.dp.toPx()
                                val insetV = 9.dp.toPx()
                                val barH = (size.height - insetV * 2f).coerceAtLeast(18.dp.toPx())
                                val x = if (isRtlContent) size.width - barW - 2.dp.toPx() else 2.dp.toPx()
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, insetV),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                )
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PrecisionHighlightableParagraphText(
                        block = block,
                        textStyle = TextStyle(
                            fontFamily = if (isHeading) headingFont else bodyFont,
                            fontWeight = if (isHeading) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (isQuote && !isRtlContent) FontStyle.Italic else FontStyle.Normal,
                            fontSize = if (isHeading) (effectiveBodySp + 3f).sp else effectiveBodySp.sp,
                            lineHeight = (effectiveBodySp * effectiveLineMult).sp,
                            color = palette.inkPrimary,
                            textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                            textAlign = if (isHeading) TextAlign.Start else textAlignment,
                        ),
                        textFocusAlpha = textFocusAlpha,
                        highlights = paraHighlights,
                        activeSelection = paraSelection,
                        allowTapExistingHighlight = !isThisChapterPlaying,
                        onTapNonHighlight = {
                            if (activeSelection != null) {
                                onToggleChrome()
                            } else if (isThisChapterPlaying && canSeekThisParagraph) {
                                if (isSpokenNow) {
                                    onToggleChrome()
                                } else {
                                    QafHaptics.tick(context, view)
                                    onTapParagraphSeek(idx)
                                }
                            } else {
                                onToggleChrome()
                            }
                        },
                        onTapExistingHighlight = { hl ->
                            onInspectExistingHighlight(block, hl)
                        },
                        onUpdateSelection = { startChar, endChar ->
                            onSelectionChanged(block, startChar, endChar)
                        },
                    )

                    paraHighlights.filter { it.note.isNotBlank() }.forEach { notedHl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surfaceSubtle.copy(alpha = 0.85f))
                                .qafBounceClick(pressedScale = 0.99f) {
                                    QafHaptics.tick(context, view)
                                    onEditHighlightNote(block, notedHl)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(palette.highlightSwatch(notedHl.color)),
                            )
                            Text(
                                text = notedHl.note,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = palette.inkSecondary,
                                    textDirection = TextDirection.Content,
                                ),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        if (bundle.externalAudioLinks.isNotEmpty()) {
            item(key = "sec_ext_${bundle.section.id}") {
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    ExternalAudioReferenceSection(
                        refs = bundle.externalAudioLinks,
                        onOpenUrl = onOpenExternalUrl,
                    )
                }
            }
        }

        if (showChapterNavFooter) {
            item(key = "sec_nav_${bundle.section.id}") {
                CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .padding(top = 18.dp),
                    ) {
                        HorizontalDivider(color = palette.divider, thickness = 0.65.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hasPrevious) {
                                Text(
                                    text = if (strings.isEnglish) "Previous chapter" else "الفصل السابق",
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    color = palette.inkSecondary,
                                    modifier = Modifier
                                        .clickable(onClick = onPreviousChapter)
                                        .padding(vertical = 8.dp),
                                )
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            if (hasNext) {
                                Text(
                                    text = if (strings.isEnglish) "Next chapter" else "الفصل التالي",
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = palette.accent,
                                    modifier = Modifier
                                        .clickable(onClick = onNextChapter)
                                        .padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Unified Floating Audio Capsule (matches QafFloatingPillDock's exact calm visual DNA):
 * - Smoothly morphs between an airy Expanded Floating Audio Capsule and a tiny Distraction-Free
 *   Whisper Pill when the reader hides chrome / scrolls to read.
 * - Collects high-frequency [positionMsFlow] strictly inside this composable (zero parent recomposition!).
 */
@Composable
private fun FloatingReaderAudioCapsule(
    state: StudioPlaybackState,
    positionMsFlow: StateFlow<Long>,
    expanded: Boolean,
    showResync: Boolean,
    onExpand: () -> Unit,
    onResync: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onTogglePassageOnly: () -> Unit,
    onJumpToPassage: () -> Unit,
    onCycleSpeed: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current

    val rawPositionMs by positionMsFlow.collectAsStateWithLifecycle()
    val rangeStart = state.effectiveStartMs
    val rangeDur = state.effectiveDurationMs
    val liveRelPos = (rawPositionMs - rangeStart).coerceIn(0L, rangeDur)
    val liveFrac = (liveRelPos.toFloat() / rangeDur.toFloat()).coerceIn(0f, 1f)

    var previewFrac by remember(state.recordingId, state.sliceStartMs) { mutableStateOf<Float?>(null) }
    val displayRelPos = previewFrac?.let { (it * rangeDur).toLong() } ?: liveRelPos

    val passageMarkerFrac = state.passageStartMs?.let { pStart ->
        if (state.hasTimedPassage && pStart in rangeStart..(rangeStart + rangeDur)) {
            ((pStart - rangeStart).toFloat() / rangeDur.toFloat()).coerceIn(0.02f, 0.98f)
        } else null
    }

    val showExpanded = expanded || !state.errorMessage.isNullOrBlank()

    AnimatedContent(
        targetState = showExpanded,
        transitionSpec = {
            (fadeIn(tween(180)) togetherWith fadeOut(tween(140)))
        },
        contentAlignment = Alignment.BottomCenter,
        label = "floating_audio_morph",
    ) { isFull ->
        if (!isFull) {
            // Distraction-free serene Whisper Pill: ~42dp tall, leaves >90% of screen pure prose!
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .shadow(
                        elevation = if (palette.isDark) 8.dp else 12.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.18f),
                    )
                    .clip(CircleShape)
                    .background(palette.surfaceElevated)
                    .border(0.7.dp, palette.cardBorder, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            QafHaptics.tick(context, view)
                            onExpand()
                        },
                    )
                    .padding(start = 7.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(palette.ctaContainer)
                        .qafBounceClick(pressedScale = 0.90f) {
                            QafHaptics.tick(context, view)
                            onTogglePlayPause()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            color = palette.ctaContent,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(13.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) BookIcons.PauseFilled else BookIcons.PlayFilled,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = palette.ctaContent,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                Text(
                    text = "${formatDurationMs(liveRelPos)} / ${formatDurationMs(rangeDur)}",
                    fontFamily = uiFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = palette.inkSecondary,
                )

                if (showResync) {
                    Text(
                        text = if (strings.isEnglish) "Resync" else "مزامنة",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = palette.accent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .qafBounceClick(pressedScale = 0.94f) {
                                QafHaptics.tick(context, view)
                                onResync()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        } else {
            // Compact Expanded Floating Audio Capsule (~88dp total — matches Home Dock geometry!)
            val capsuleShape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (palette.isDark) 10.dp else 16.dp,
                        shape = capsuleShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.20f),
                    )
                    .clip(capsuleShape)
                    .background(palette.surfaceElevated)
                    .border(0.75.dp, palette.cardBorder, capsuleShape)
                    .padding(top = 6.dp, bottom = 10.dp, start = 14.dp, end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!state.errorMessage.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = state.errorMessage,
                            fontFamily = uiFont,
                            fontSize = 11.5.sp,
                            color = palette.danger,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (strings.isEnglish) "Retry" else "إعادة",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.accent,
                            modifier = Modifier
                                .clickable(onClick = onRetry)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                // Scrubber + live time readout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MinimalAudioScrubber(
                        fraction = liveFrac,
                        onSeekFraction = { f ->
                            previewFrac = null
                            onSeekTo(rangeStart + (f * rangeDur).toLong())
                        },
                        onPreviewFraction = { previewFrac = it },
                        markerFraction = passageMarkerFrac,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${formatDurationMs(displayRelPos)} / ${formatDurationMs(rangeDur)}",
                        fontFamily = uiFont,
                        fontWeight = if (previewFrac != null) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 11.sp,
                        color = if (previewFrac != null) palette.audioAccent else palette.inkMuted,
                    )
                    QafCircleButton(
                        icon = BookIcons.Close,
                        contentDescription = "Close",
                        size = 28.dp,
                        iconSize = 14.dp,
                        onClick = onClose,
                    )
                }

                // Single serene transport row: Speed | -15s | Emerald Play | +15s | Resync or Passage
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.2g", state.playbackSpeed)}×",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = palette.inkSecondary,
                        modifier = Modifier
                            .clickable {
                                QafHaptics.tick(context, view)
                                onCycleSpeed()
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "-15s",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = palette.inkSecondary,
                            modifier = Modifier
                                .clickable {
                                    QafHaptics.tick(context, view)
                                    onSeekBy(-15_000L)
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                        )

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.ctaContainer)
                                .qafBounceClick(pressedScale = 0.90f) {
                                    QafHaptics.tick(context, view)
                                    onTogglePlayPause()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    color = palette.ctaContent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.isPlaying) BookIcons.PauseFilled else BookIcons.PlayFilled,
                                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                                    tint = palette.ctaContent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        Text(
                            text = "+15s",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = palette.inkSecondary,
                            modifier = Modifier
                                .clickable {
                                    QafHaptics.tick(context, view)
                                    onSeekBy(15_000L)
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                        )
                    }

                    when {
                        showResync -> {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .qafBounceClick(pressedScale = 0.94f) {
                                        QafHaptics.tick(context, view)
                                        onResync()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Resync" else "مزامنة",
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    color = palette.accent,
                                )
                            }
                        }
                        state.hasTimedPassage -> {
                            val passageRelMs = ((state.passageStartMs ?: 0L) - rangeStart).coerceAtLeast(0L)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = formatDurationMs(passageRelMs),
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    color = palette.accent,
                                    modifier = Modifier
                                        .clickable {
                                            QafHaptics.tick(context, view)
                                            onJumpToPassage()
                                        }
                                        .padding(vertical = 6.dp),
                                )
                                Text(
                                    text = if (strings.isEnglish) "Clip" else "مقطع",
                                    fontFamily = uiFont,
                                    fontWeight = if (state.passageOnlyMode) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    color = if (state.passageOnlyMode) palette.audioAccent else palette.inkMuted,
                                    modifier = Modifier
                                        .clickable {
                                            QafHaptics.tick(context, view)
                                            onTogglePassageOnly()
                                        }
                                        .padding(vertical = 6.dp),
                                )
                            }
                        }
                        else -> Spacer(Modifier.width(36.dp))
                    }
                }
            }
        }
    }
}

/**
 * Precision single-pointer audio scrubber:
 * - Uses `rememberUpdatedState` inside a single `awaitPointerEventScope` so callbacks NEVER capture
 *   stale `durationMs = 0L` closures (eliminating accidental 0:00 resets).
 * - Always runs LTR (`0:00` left -> end right) even inside RTL Arabic UI.
 * - Reports live scrub previews while dragging and commits exact seek on pointer release.
 */
@Composable
fun MinimalAudioScrubber(
    fraction: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onPreviewFraction: ((Float?) -> Unit)? = null,
    markerFraction: Float? = null,
) {
    val palette = LocalEditorialPalette.current
    val context = LocalContext.current
    val view = LocalView.current

    val onSeekState by rememberUpdatedState(onSeekFraction)
    val onPreviewState by rememberUpdatedState(onPreviewFraction)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val displayFrac = (dragFraction ?: fraction).coerceIn(0f, 1f)
    val isDragging = dragFraction != null

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .height(28.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val pointerId = down.id
                            val padPx = 6.dp.toPx()
                            val usableW = (widthPx - padPx * 2f).coerceAtLeast(1f)

                            fun xToFrac(x: Float): Float =
                                ((x - padPx) / usableW).coerceIn(0f, 1f)

                            var latestFrac = xToFrac(down.position.x)
                            dragFraction = latestFrac
                            onPreviewState?.invoke(latestFrac)
                            QafHaptics.tick(context, view)

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    latestFrac = xToFrac(change.position.x)
                                    if (!change.pressed) {
                                        change.consume()
                                        dragFraction = null
                                        onPreviewState?.invoke(null)
                                        onSeekState(latestFrac)
                                        QafHaptics.tick(context, view)
                                        break
                                    }
                                    change.consume()
                                    dragFraction = latestFrac
                                    onPreviewState?.invoke(latestFrac)
                                }
                            } finally {
                                if (dragFraction != null) {
                                    dragFraction = null
                                    onPreviewState?.invoke(null)
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp),
            ) {
                val cy = size.height / 2f
                val pad = 6.dp.toPx()
                val startX = pad
                val endX = (size.width - pad).coerceAtLeast(startX + 1f)
                val activeX = startX + (endX - startX) * displayFrac
                val trackStroke = if (isDragging) 3.5.dp.toPx() else 2.6.dp.toPx()

                drawLine(
                    color = palette.divider,
                    start = Offset(startX, cy),
                    end = Offset(endX, cy),
                    strokeWidth = trackStroke,
                    cap = StrokeCap.Round,
                )
                if (markerFraction != null) {
                    val mx = startX + (endX - startX) * markerFraction.coerceIn(0f, 1f)
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.72f),
                        radius = 3.dp.toPx(),
                        center = Offset(mx, cy),
                    )
                }
                drawLine(
                    color = palette.audioAccent,
                    start = Offset(startX, cy),
                    end = Offset(activeX, cy),
                    strokeWidth = trackStroke,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = palette.audioAccent,
                    radius = if (isDragging) 6.5.dp.toPx() else 4.8.dp.toPx(),
                    center = Offset(activeX, cy),
                )
            }
        }
    }
}

@Composable
fun ExternalAudioReferenceSection(
    refs: List<ExternalAudioReference>,
    onOpenUrl: (String) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(color = palette.divider, thickness = 0.65.dp)
        Text(
            text = if (strings.isEnglish) "External references" else "مراجع صوتية خارجية",
            fontFamily = uiFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = palette.inkSecondary,
        )
        refs.forEach { ref ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = ref.recordingTitle,
                    fontFamily = uiFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    color = palette.inkPrimary,
                )
                val info = listOfNotNull(
                    ref.publisher,
                    ref.mediaCoverage?.let { formatMediaCoverageLabel(it, strings.isEnglish) },
                ).joinToString(", ")
                if (info.isNotBlank()) {
                    Text(
                        text = info,
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        color = palette.inkMuted,
                    )
                }
                ref.recordingSourceUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    Text(
                        text = if (strings.isEnglish) "Open external source" else "فتح المصدر الخارجي",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = palette.inkPrimary,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable { onOpenUrl(url) }
                            .padding(vertical = 2.dp),
                    )
                }
            }
        }
    }
}
