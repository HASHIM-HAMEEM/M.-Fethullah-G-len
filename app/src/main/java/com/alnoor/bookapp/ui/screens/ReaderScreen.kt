package com.alnoor.bookapp.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alnoor.bookapp.audio.AndroidTtsAudioController
import com.alnoor.bookapp.audio.AudioPlaybackState
import com.alnoor.bookapp.domain.ArabicNormalizer
import com.alnoor.bookapp.domain.BookStreamBuilder
import com.alnoor.bookapp.domain.BookStreamItem
import com.alnoor.bookapp.domain.ChapterMatch
import com.alnoor.bookapp.domain.FullBookStream
import com.alnoor.bookapp.domain.InChapterSearchEngine
import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Bookmark
import com.alnoor.bookapp.domain.model.Chapter
import com.alnoor.bookapp.domain.model.Highlight
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.Paragraph
import com.alnoor.bookapp.domain.model.PartWithChapters
import com.alnoor.bookapp.domain.model.ReaderFontStyle
import com.alnoor.bookapp.domain.model.ReaderSettings
import com.alnoor.bookapp.domain.model.ReaderTextAlign
import com.alnoor.bookapp.domain.model.ReaderTheme
import com.alnoor.bookapp.domain.model.ReadingMode
import com.alnoor.bookapp.ui.ReaderUiState
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.MinimalSectionBreak
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafDottedUnderline
import com.alnoor.bookapp.ui.components.QafMedallionBanner
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.QafSlidingSegmentedControl
import com.alnoor.bookapp.ui.components.QafSmoothSliderRow
import com.alnoor.bookapp.ui.components.QafToggleSwitch
import com.alnoor.bookapp.ui.components.QuoteCardSharer
import com.alnoor.bookapp.ui.components.SegmentedItem
import com.alnoor.bookapp.ui.components.buildEditorialParagraphText
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily
import com.alnoor.bookapp.ui.theme.fontFamilyFor
import com.alnoor.bookapp.ui.theme.paletteFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

private data class SelectedParagraphContext(
    val book: BookSummary,
    val chapter: Chapter,
    val paragraph: Paragraph,
)

/**
 * Single-Book Full-Stream Editorial Reader supporting BOTH Reading Modes seamlessly:
 * - Strictly stays inside the opened book (swiping left/right NEVER jumps to another book!)
 * - Scroll Mode: All chapters of this book flow seamlessly on one uninterrupted continuous page.
 * - Pages Mode: All chapters of this book are paginated together into full, evenly balanced
 *   pages (short subchapters flow together on full pages instead of sparse 2-line chunks),
 *   and swiping left/right turns pages smoothly within this book only.
 * - Synchronized Arabic audio with live word highlighting & exact-word resume on speed change.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    book: BookSummary,
    readerState: ReaderUiState,
    bookStream: FullBookStream?,
    partsWithChapters: List<PartWithChapters>,
    completedChapterIds: Set<Int>,
    settings: ReaderSettings,
    bookmarks: List<Bookmark>,
    highlights: List<Highlight>,
    onBack: () -> Unit,
    onEnsureBookLoaded: (bookId: Int) -> Unit,
    onSelectChapter: (bookId: Int, chapterId: Int) -> Unit,
    onUpdateActiveChapter: (bookId: Int, chapter: Chapter) -> Unit,
    onReportProgress: (bookId: Int, chapterId: Int, paragraphId: Int, paragraphOrder: Int, fraction: Float) -> Unit,
    onRecordReadingSeconds: (bookId: Int, deltaSeconds: Int) -> Unit,
    onToggleBookmark: (bookId: Int, bookTitle: String, Paragraph, String) -> Unit,
    onSaveHighlight: (bookId: Int, bookTitle: String, Paragraph, String, HighlightColor, String) -> Unit,
    onDeleteHighlight: (Int) -> Unit,
    onSetTheme: (ReaderTheme) -> Unit,
    onSetReadingMode: (ReadingMode) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onSetFontStyle: (ReaderFontStyle) -> Unit,
    onSetTextAlign: (ReaderTextAlign) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetAudioSpeed: (Float) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(book.id) {
        onEnsureBookLoaded(book.id)
    }

    var chromeVisible by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var selectedParagraphCtx by remember { mutableStateOf<SelectedParagraphContext?>(null) }

    // Live position tracking inside this book
    var currentVisibleChapter by remember(book.id) { mutableStateOf<Chapter?>(null) }
    var currentVisibleParagraph by remember(book.id) { mutableStateOf<Paragraph?>(null) }
    var currentBookFraction by remember(book.id) { mutableFloatStateOf(0f) }
    var pageLabel by remember(book.id) { mutableStateOf("0%") }
    var remainingBookMinutes by remember(book.id) {
        mutableIntStateOf(book.totalReadingMinutes.coerceAtLeast(1))
    }

    // Local jump triggers (chapter jump from Chapters sheet, or < > page/chapter turn)
    var localJumpChapterId by remember(book.id) { mutableStateOf<Int?>(null) }
    var localJumpNonce by remember(book.id) { mutableIntStateOf(0) }
    var pagedDeltaStep by remember(book.id) { mutableIntStateOf(0) }
    var pagedStepNonce by remember(book.id) { mutableIntStateOf(0) }
    var canStepBackPaged by remember(book.id) { mutableStateOf(false) }
    var canStepForwardPaged by remember(book.id) { mutableStateOf(false) }

    // Tactile feedback confirmation toast pill
    var toastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(1_800L)
            toastMessage = null
        }
    }

    // 1. In-Book Search (searches ALL chapters of this book seamlessly!)
    var inPageSearchOpen by remember { mutableStateOf(false) }
    var inPageQuery by remember { mutableStateOf("") }
    var activeMatchIndex by remember { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }

    BackHandler(enabled = inPageSearchOpen) {
        inPageSearchOpen = false
    }

    LaunchedEffect(book.id) {
        inPageQuery = ""
        activeMatchIndex = 0
    }
    LaunchedEffect(inPageSearchOpen) {
        if (inPageSearchOpen) {
            chromeVisible = true
            runCatching { searchFocusRequester.requestFocus() }
        } else {
            inPageQuery = ""
            activeMatchIndex = 0
        }
    }

    val bookSearchResult = remember(bookStream?.paragraphs, inPageQuery) {
        InChapterSearchEngine.findMatches(bookStream?.paragraphs.orEmpty(), inPageQuery)
    }
    LaunchedEffect(bookSearchResult.matches.size, inPageQuery) {
        activeMatchIndex = 0
    }
    val activeSearchMatch: ChapterMatch? = remember(bookSearchResult, activeMatchIndex) {
        bookSearchResult.matches.getOrNull(
            activeMatchIndex.coerceIn(0, (bookSearchResult.matches.size - 1).coerceAtLeast(0))
        )
    }

    // 2. Synchronized Arabic Audio Narration Controller (stays inside this book, exact-word speed resume!)
    val audioController = remember(context) {
        AndroidTtsAudioController(
            context = context,
            initialRate = settings.audioSpeed,
        )
    }
    val audioState by audioController.state.collectAsStateWithLifecycle()

    LaunchedEffect(book.id, bookStream?.paragraphs) {
        val paras = bookStream?.paragraphs
        if (paras != null) {
            audioController.bindChapter(book.id, paras)
        }
    }
    LaunchedEffect(settings.audioSpeed) {
        audioController.setSpeechRate(settings.audioSpeed)
    }
    DisposableEffect(audioController) {
        onDispose {
            audioController.release()
        }
    }

    // 3. Lifecycle-aware Active Reading Time Tracker (flushes every 10s + on pause/exit)
    var isLifecycleResumed by remember { mutableStateOf(true) }
    val latestRecordReading by rememberUpdatedState(onRecordReadingSeconds)
    val latestBookId by rememberUpdatedState(book.id)
    var pendingSeconds by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE -> {
                    isLifecycleResumed = false
                    if (pendingSeconds > 0) {
                        latestRecordReading(latestBookId, pendingSeconds)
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
                latestRecordReading(latestBookId, pendingSeconds)
                pendingSeconds = 0
            }
        }
    }

    LaunchedEffect(book.id, bookStream != null, isLifecycleResumed) {
        if (!isLifecycleResumed || bookStream == null) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            pendingSeconds++
            if (pendingSeconds >= 10) {
                latestRecordReading(book.id, pendingSeconds)
                pendingSeconds = 0
            }
        }
    }

    val bookmarkIds = remember(bookmarks) { bookmarks.map { it.paragraphId }.toSet() }
    val highlightsByParagraph = remember(highlights) { highlights.associateBy { it.paragraphId } }
    val activeParts = bookStream?.partsWithChapters ?: partsWithChapters

    val displayedChapter = currentVisibleChapter
        ?: readerState.chapter?.takeIf { it.bookId == book.id }
        ?: bookStream?.chapters?.firstOrNull()

    val currentChapterIdx = remember(bookStream, displayedChapter?.id) {
        val chs = bookStream?.chapters ?: return@remember 0
        val id = displayedChapter?.id ?: return@remember 0
        chs.indexOfFirst { it.id == id }.coerceAtLeast(0)
    }

    val canGoBack = when (settings.readingMode) {
        ReadingMode.PAGED -> canStepBackPaged
        ReadingMode.SCROLL -> currentChapterIdx > 0
    }
    val canGoForward = when (settings.readingMode) {
        ReadingMode.PAGED -> canStepForwardPaged
        ReadingMode.SCROLL -> bookStream != null && currentChapterIdx < bookStream.chapters.lastIndex
    }

    fun stepNavigation(delta: Int) {
        when (settings.readingMode) {
            ReadingMode.PAGED -> {
                pagedDeltaStep = delta
                pagedStepNonce++
            }
            ReadingMode.SCROLL -> {
                val chs = bookStream?.chapters ?: return
                val nextIdx = (currentChapterIdx + delta).coerceIn(0, chs.lastIndex)
                if (nextIdx != currentChapterIdx) {
                    val targetCh = chs[nextIdx]
                    localJumpChapterId = targetCh.id
                    localJumpNonce++
                    onUpdateActiveChapter(book.id, targetCh)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        if (bookStream == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = palette.inkPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            // Arabic book prose always flows Right-to-Left strictly within THIS ONE BOOK
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                when (settings.readingMode) {
                    ReadingMode.SCROLL -> ContinuousFullBookScrollReader(
                        stream = bookStream,
                        initialParagraphId = currentVisibleParagraph?.id ?: readerState.targetParagraphId,
                        externalTargetChapterId = readerState.targetChapterId,
                        externalTargetParagraphId = readerState.targetParagraphId,
                        externalJumpNonce = readerState.targetJumpNonce,
                        localJumpChapterId = localJumpChapterId,
                        localJumpNonce = localJumpNonce,
                        pulseParagraphId = readerState.highlightedPulseParagraphId,
                        searchRangesByParagraph = bookSearchResult.rangesByParagraph,
                        activeSearchMatch = activeSearchMatch,
                        activeSpokenParagraphId = if (audioState.isBarVisible) audioState.currentParagraphId else null,
                        spokenCharRange = if (audioState.isBarVisible) audioState.spokenCharRange else null,
                        audioBarVisible = audioState.isBarVisible,
                        settings = settings,
                        bookmarkIds = bookmarkIds,
                        highlightsByParagraph = highlightsByParagraph,
                        onToggleChrome = { chromeVisible = !chromeVisible },
                        onOpenParagraphActions = { ch, p ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedParagraphCtx = SelectedParagraphContext(book, ch, p)
                        },
                        onScrollSnapshot = { snap ->
                            currentVisibleChapter = snap.chapter
                            currentVisibleParagraph = snap.paragraph
                            currentBookFraction = snap.bookProgressFraction
                            remainingBookMinutes = snap.remainingBookMinutes
                            pageLabel = "${(snap.bookProgressFraction * 100).toInt()}%"
                            onUpdateActiveChapter(book.id, snap.chapter)
                            onReportProgress(
                                book.id,
                                snap.chapter.id,
                                snap.paragraph.id,
                                snap.paragraph.orderInChapter,
                                snap.chapterProgressFraction,
                            )
                        },
                    )

                    ReadingMode.PAGED -> ChapterPerPageReader(
                        stream = bookStream,
                        initialChapterId = displayedChapter?.id ?: readerState.targetChapterId,
                        initialParagraphId = currentVisibleParagraph?.id ?: readerState.targetParagraphId,
                        externalTargetChapterId = readerState.targetChapterId,
                        externalTargetParagraphId = readerState.targetParagraphId,
                        externalJumpNonce = readerState.targetJumpNonce,
                        localJumpChapterId = localJumpChapterId,
                        localJumpNonce = localJumpNonce,
                        pagedDeltaStep = pagedDeltaStep,
                        pagedStepNonce = pagedStepNonce,
                        pulseParagraphId = readerState.highlightedPulseParagraphId,
                        searchRangesByParagraph = bookSearchResult.rangesByParagraph,
                        activeSearchMatch = activeSearchMatch,
                        activeSpokenParagraphId = if (audioState.isBarVisible) audioState.currentParagraphId else null,
                        spokenCharRange = if (audioState.isBarVisible) audioState.spokenCharRange else null,
                        audioBarVisible = audioState.isBarVisible,
                        settings = settings,
                        bookmarkIds = bookmarkIds,
                        highlightsByParagraph = highlightsByParagraph,
                        onToggleChrome = { chromeVisible = !chromeVisible },
                        onOpenParagraphActions = { ch, p ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedParagraphCtx = SelectedParagraphContext(book, ch, p)
                        },
                        onChapterPageProgress = { chapterIdx, totalChapters, ch, visiblePara, chFraction ->
                            currentVisibleChapter = ch
                            if (visiblePara != null) currentVisibleParagraph = visiblePara
                            canStepBackPaged = chapterIdx > 0
                            canStepForwardPaged = chapterIdx < totalChapters - 1
                            val bookFrac = if (totalChapters <= 1) chFraction else ((chapterIdx + chFraction) / totalChapters.toFloat())
                            currentBookFraction = bookFrac.coerceIn(0f, 1f)
                            pageLabel = "\u2066${chapterIdx + 1} / $totalChapters\u2069"
                            remainingBookMinutes = ((1f - chFraction) * ch.readingMinutes).toInt().coerceAtLeast(1)
                            onUpdateActiveChapter(book.id, ch)
                            if (visiblePara != null) {
                                onReportProgress(book.id, ch.id, visiblePara.id, visiblePara.orderInChapter, chFraction)
                            }
                        },
                    )
                }
            }
        }

        // Status-bar background cover when chrome is hidden
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(palette.background)
                .statusBarsPadding(),
        )

        // Minimal bottom reading progress hairline when chrome is hidden
        if (!chromeVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, palette.background)
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.background)
                        .navigationBarsPadding(),
                ) {
                    LinearProgressIndicator(
                        progress = { currentBookFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp),
                        color = palette.inkPrimary.copy(alpha = 0.4f),
                        trackColor = palette.divider,
                    )
                }
            }
        }

        // Top Bar: mathematically centered Book Title & Chapter counter + Search + Synced Audio + Typography
        AnimatedVisibility(
            visible = chromeVisible || inPageSearchOpen,
            enter = fadeIn(tween(150)) + slideInVertically(spring(stiffness = 500f, dampingRatio = 0.85f)) { -it },
            exit = fadeOut(tween(130)) + slideOutVertically(tween(150)) { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .statusBarsPadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(palette.cardBorder),
                    )
                }

                AnimatedContent(
                    targetState = inPageSearchOpen,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                    label = "reader_topbar_mode",
                ) { searching ->
                    if (!searching) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .padding(horizontal = 20.dp),
                        ) {
                            QafCircleButton(
                                icon = BookIcons.BackArrow,
                                contentDescription = "Back",
                                size = 36.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.align(Alignment.CenterStart),
                                onClick = {
                                    audioController.stopAndDismiss()
                                    onBack()
                                },
                            )

                            // Mathematically dead-center Book Title + Live Chapter Counter
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .widthIn(max = 172.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .qafBounceClick(pressedScale = 0.94f, onClick = { showChaptersSheet = true })
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = if (strings.isEnglish) book.titleEn else book.titleAr,
                                    style = TextStyle(
                                        fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = palette.inkPrimary,
                                        textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (displayedChapter != null) {
                                    Text(
                                        text = "\u2066${displayedChapter.sortOrder} / ${book.totalChapters}\u2069",
                                        fontFamily = uiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                        color = palette.inkMuted,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.align(Alignment.CenterEnd),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        inPageSearchOpen = true
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = BookIcons.Search,
                                        contentDescription = strings.findInChapter,
                                        tint = palette.inkPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (audioState.isBarVisible) palette.ctaContainer else Color.Transparent)
                                        .qafBounceClick(pressedScale = 0.92f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (audioState.isBarVisible) {
                                                audioController.togglePlayPause(currentVisibleParagraph?.id)
                                            } else {
                                                audioController.playFromParagraph(currentVisibleParagraph?.id)
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = BookIcons.Headphones,
                                        contentDescription = strings.listenAudio,
                                        tint = if (audioState.isBarVisible) palette.ctaContent else palette.inkPrimary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }

                                IconButton(
                                    onClick = { showSettingsSheet = true },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = BookIcons.Typography,
                                        contentDescription = strings.settings,
                                        tint = palette.inkPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        // Crisp In-Book Search Bar (searches across ALL chapters of this book!)
                        val matchTotal = bookSearchResult.matches.size
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(palette.surface)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = BookIcons.Search,
                                    contentDescription = null,
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (inPageQuery.isEmpty()) {
                                        Text(
                                            text = strings.findInChapter,
                                            fontFamily = uiFont,
                                            fontSize = 13.sp,
                                            color = palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        value = inPageQuery,
                                        onValueChange = { inPageQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = UiArabicFontFamily,
                                            fontSize = 14.sp,
                                            color = palette.inkPrimary,
                                            textDirection = if (inPageQuery.isEmpty() && strings.isEnglish) {
                                                TextDirection.Ltr
                                            } else {
                                                TextDirection.ContentOrRtl
                                            },
                                        ),
                                        cursorBrush = SolidColor(palette.inkPrimary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocusRequester),
                                    )
                                }
                                if (inPageQuery.isNotBlank()) {
                                    Text(
                                        text = if (matchTotal > 0) "\u2066${activeMatchIndex + 1}/$matchTotal\u2069" else "0",
                                        fontFamily = uiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                        color = if (matchTotal > 0) palette.inkPrimary else palette.inkMuted,
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    if (matchTotal > 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        activeMatchIndex = (activeMatchIndex - 1 + matchTotal) % matchTotal
                                    }
                                },
                                enabled = matchTotal > 1,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = BookIcons.ChevronUp,
                                    contentDescription = strings.previous,
                                    tint = if (matchTotal > 1) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.35f),
                                    modifier = Modifier.size(17.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (matchTotal > 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        activeMatchIndex = (activeMatchIndex + 1) % matchTotal
                                    }
                                },
                                enabled = matchTotal > 1,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = BookIcons.ChevronDown,
                                    contentDescription = strings.next,
                                    tint = if (matchTotal > 1) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.35f),
                                    modifier = Modifier.size(17.dp),
                                )
                            }

                            IconButton(
                                onClick = { inPageSearchOpen = false },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = BookIcons.Close,
                                    contentDescription = "Close",
                                    tint = palette.inkSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(palette.background, Color.Transparent)
                            )
                        ),
                )
            }
        }

        // Symmetrical Qaf Bottom Bar (<   ❐   [ 12 / 192 · 42 min ]   ↑   >)
        // Rendered BEFORE SynchronizedAudioDock so top fade gradient never washes out Play/Pause!
        AnimatedVisibility(
            visible = chromeVisible && bookStream != null,
            enter = fadeIn(tween(150)) + slideInVertically(spring(stiffness = 500f, dampingRatio = 0.85f)) { it },
            exit = fadeOut(tween(130)) + slideOutVertically(tween(150)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, palette.background)
                            )
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.background)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            stepNavigation(-1)
                        },
                        enabled = canGoBack,
                    ) {
                        Icon(
                            BookIcons.ChevronBack,
                            contentDescription = strings.previous,
                            tint = if (canGoBack) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.3f),
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = currentVisibleParagraph ?: bookStream?.paragraphs?.firstOrNull()
                            if (target != null) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val quote = "«${target.text}»\n— ${book.titleAr}، ${book.authorAr}"
                                clipboard.setPrimaryClip(ClipData.newPlainText("quote", quote))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                toastMessage = if (strings.isEnglish) "Quote copied" else "تم نسخ الاقتباس"
                            }
                        }
                    ) {
                        Icon(
                            BookIcons.Copy,
                            contentDescription = strings.copy,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(palette.surface)
                            .qafBounceClick(pressedScale = 0.95f, onClick = { showChaptersSheet = true })
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${pageLabel.ifEmpty { "0%" }}  ·  ${strings.durationLabel(remainingBookMinutes)}",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = palette.inkPrimary,
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = currentVisibleParagraph ?: bookStream?.paragraphs?.firstOrNull()
                            if (target != null) {
                                val chTitle = displayedChapter?.title.orEmpty()
                                val quote = "«${target.text}»\n— ${book.titleAr} ($chTitle)، ${book.authorAr}"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, quote)
                                }
                                context.startActivity(Intent.createChooser(intent, strings.share))
                            }
                        }
                    ) {
                        Icon(
                            BookIcons.Share,
                            contentDescription = strings.share,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            stepNavigation(+1)
                        },
                        enabled = canGoForward,
                    ) {
                        Icon(
                            BookIcons.ChevronForward,
                            contentDescription = strings.next,
                            tint = if (canGoForward) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.3f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // Floating Synchronized Audio Player Dock — cleanly above Bottom Bar fade gradient!
        AnimatedVisibility(
            visible = audioState.isBarVisible && bookStream != null,
            enter = fadeIn(tween(170)) + slideInVertically(spring(dampingRatio = 0.82f, stiffness = 460f)) { it },
            exit = fadeOut(tween(130)) + slideOutVertically(tween(150)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (chromeVisible) 74.dp else 20.dp)
                .padding(horizontal = 20.dp),
        ) {
            SynchronizedAudioDock(
                audioState = audioState,
                onTogglePlayPause = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioController.togglePlayPause(currentVisibleParagraph?.id)
                },
                onPrevious = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioController.skipPreviousParagraph()
                },
                onNext = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioController.skipNextParagraph()
                },
                onCycleSpeed = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val speeds = listOf(0.8f, 1.0f, 1.15f, 1.3f, 1.5f)
                    val curIdx = speeds.indexOfFirst { kotlin.math.abs(it - audioState.speechRate) < 0.08f }
                    val nextSpeed = speeds[(curIdx + 1) % speeds.size]
                    onSetAudioSpeed(nextSpeed)
                },
                onClose = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioController.stopAndDismiss()
                },
            )
        }

        // Crisp confirmation toast pill (Copy / Bookmark / Highlight / Note)
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(tween(140)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp),
        ) {
            toastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .shadow(8.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.ctaContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = msg,
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = palette.ctaContent,
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            ReaderSettingsSheetContent(
                settings = settings,
                onSetTheme = onSetTheme,
                onSetReadingMode = onSetReadingMode,
                onSetFontSize = onSetFontSize,
                onSetLineHeight = onSetLineHeight,
                onSetFontStyle = onSetFontStyle,
                onSetTextAlign = onSetTextAlign,
                onSetKeepScreenOn = onSetKeepScreenOn,
            )
        }
    }

    if (showChaptersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showChaptersSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            ChaptersSheetContent(
                book = book,
                partsWithChapters = activeParts,
                currentChapterId = displayedChapter?.id ?: -1,
                completedChapterIds = completedChapterIds,
                onSelectChapter = { cid ->
                    showChaptersSheet = false
                    localJumpChapterId = cid
                    localJumpNonce++
                },
            )
        }
    }

    selectedParagraphCtx?.let { ctx ->
        val para = ctx.paragraph
        val chTitle = ctx.chapter.title
        val isBookmarked = para.id in bookmarkIds
        val existingHighlight = highlightsByParagraph[para.id]
        ModalBottomSheet(
            onDismissRequest = { selectedParagraphCtx = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            ParagraphActionSheetContent(
                isBookmarked = isBookmarked,
                existingHighlight = existingHighlight,
                onToggleBookmark = {
                    onToggleBookmark(ctx.book.id, ctx.book.titleAr, para, chTitle)
                    toastMessage = if (isBookmarked) {
                        if (strings.isEnglish) "Bookmark removed" else "تمت إزالة الإشارة"
                    } else {
                        if (strings.isEnglish) "Bookmarked" else "تم حفظ الإشارة"
                    }
                    selectedParagraphCtx = null
                },
                onSaveHighlight = { color, note ->
                    onSaveHighlight(ctx.book.id, ctx.book.titleAr, para, chTitle, color, note)
                    toastMessage = if (note.isNotBlank()) {
                        if (strings.isEnglish) "Highlight & note saved" else "تم حفظ التظليل والملاحظة"
                    } else {
                        if (strings.isEnglish) "Highlight saved" else "تم حفظ التظليل"
                    }
                    selectedParagraphCtx = null
                },
                onDeleteHighlight = {
                    onDeleteHighlight(para.id)
                    toastMessage = if (strings.isEnglish) "Highlight removed" else "تم حذف التظليل"
                    selectedParagraphCtx = null
                },
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val quote = "«${para.text}»\n— ${ctx.book.titleAr}، ${ctx.book.authorAr}"
                    clipboard.setPrimaryClip(ClipData.newPlainText("quote", quote))
                    toastMessage = if (strings.isEnglish) "Quote copied" else "تم نسخ الاقتباس"
                    selectedParagraphCtx = null
                },
                onShare = {
                    val quote = "«${para.text}»\n— ${ctx.book.titleAr} ($chTitle)، ${ctx.book.authorAr}"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, quote)
                    }
                    context.startActivity(Intent.createChooser(intent, strings.share))
                    selectedParagraphCtx = null
                },
                onShareCard = {
                    QuoteCardSharer.shareQuoteCard(
                        context = context,
                        book = ctx.book,
                        chapterTitle = chTitle,
                        quoteText = para.text,
                        isDark = palette.isDark,
                    )
                    selectedParagraphCtx = null
                },
                onListenFromHere = {
                    audioController.playFromParagraph(para.id)
                    selectedParagraphCtx = null
                },
            )
        }
    }
}

/**
 * Full-Book Scroll Mode: all chapters of THIS opened book flow seamlessly on one uninterrupted scroll.
 */
@Composable
private fun ContinuousFullBookScrollReader(
    stream: FullBookStream,
    initialParagraphId: Int?,
    externalTargetChapterId: Int?,
    externalTargetParagraphId: Int?,
    externalJumpNonce: Int,
    localJumpChapterId: Int?,
    localJumpNonce: Int,
    pulseParagraphId: Int?,
    searchRangesByParagraph: Map<Int, List<IntRange>>,
    activeSearchMatch: ChapterMatch?,
    activeSpokenParagraphId: Int?,
    spokenCharRange: IntRange?,
    audioBarVisible: Boolean,
    settings: ReaderSettings,
    bookmarkIds: Set<Int>,
    highlightsByParagraph: Map<Int, Highlight>,
    onToggleChrome: () -> Unit,
    onOpenParagraphActions: (Chapter, Paragraph) -> Unit,
    onScrollSnapshot: (com.alnoor.bookapp.domain.BookScrollSnapshot) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    val initialScrollIndex = remember(stream.book.id) {
        BookStreamBuilder.resolveTargetItemIndex(
            stream = stream,
            chapterId = externalTargetChapterId,
            paragraphId = initialParagraphId,
        )
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
    var lastHandledJumpNonce by remember(stream.book.id) { mutableIntStateOf(externalJumpNonce) }

    LaunchedEffect(stream.book.id, externalJumpNonce) {
        if (externalJumpNonce != lastHandledJumpNonce) {
            lastHandledJumpNonce = externalJumpNonce
            val targetIdx = BookStreamBuilder.resolveTargetItemIndex(
                stream = stream,
                chapterId = externalTargetChapterId,
                paragraphId = externalTargetParagraphId,
            )
            listState.scrollToItem(targetIdx)
        }
    }

    LaunchedEffect(localJumpNonce) {
        if (localJumpNonce > 0 && localJumpChapterId != null) {
            val targetIdx = BookStreamBuilder.resolveTargetItemIndex(
                stream = stream,
                chapterId = localJumpChapterId,
                paragraphId = null,
            )
            listState.animateScrollToItem(targetIdx)
        }
    }

    LaunchedEffect(activeSearchMatch) {
        val match = activeSearchMatch ?: return@LaunchedEffect
        val targetIdx = stream.itemIndexByParagraphId[match.paragraphId] ?: return@LaunchedEffect
        listState.animateScrollToItem(targetIdx)
    }

    LaunchedEffect(activeSpokenParagraphId) {
        val pid = activeSpokenParagraphId ?: return@LaunchedEffect
        val targetIdx = stream.itemIndexByParagraphId[pid] ?: return@LaunchedEffect
        val visible = listState.layoutInfo.visibleItemsInfo.map { it.index }
        if (targetIdx !in visible) {
            listState.animateScrollToItem(targetIdx)
        }
    }

    LaunchedEffect(stream.book.id) {
        snapshotFlow {
            val first = listState.firstVisibleItemIndex
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: first
            first to last
        }
            .distinctUntilChanged()
            .collect { (first, last) ->
                val snap = BookStreamBuilder.resolveScrollSnapshot(stream, first, last)
                if (snap != null) onScrollSnapshot(snap)
            }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleChrome,
            ),
        contentPadding = PaddingValues(
            start = 24.dp,
            end = 24.dp,
            top = 78.dp,
            bottom = if (audioBarVisible) 172.dp else 118.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(
            items = stream.items,
            key = { it.stableKey },
            contentType = { item ->
                when (item) {
                    is BookStreamItem.BookMasthead -> 0
                    is BookStreamItem.ChapterBanner -> 1
                    is BookStreamItem.ParagraphItem -> 2
                    is BookStreamItem.BookFooter -> 3
                }
            },
        ) { item ->
            when (item) {
                is BookStreamItem.BookMasthead -> BookMastheadBlock(book = item.book)

                is BookStreamItem.ChapterBanner -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (item.chapterIndex == 0) 0.dp else 26.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (item.chapterIndex > 0) {
                            MinimalSectionBreak(modifier = Modifier.padding(bottom = 6.dp))
                        }
                        val sub = if (item.partLabel.isNotBlank()) {
                            "${item.partLabel}  ·  \u2066${item.chapterIndex + 1} / ${item.totalChapters}\u2069"
                        } else {
                            "\u2066${item.chapterIndex + 1} / ${item.totalChapters}\u2069"
                        }
                        QafMedallionBanner(title = item.chapter.title, subtitle = sub)
                    }
                }

                is BookStreamItem.ParagraphItem -> {
                    val paragraph = item.paragraph
                    val isSpeaking = paragraph.id == activeSpokenParagraphId
                    EditorialParagraphBlock(
                        paragraph = paragraph,
                        displayText = paragraph.text,
                        settings = settings,
                        isBookmarked = paragraph.id in bookmarkIds,
                        highlight = highlightsByParagraph[paragraph.id],
                        isPulsing = paragraph.id == pulseParagraphId,
                        isActiveAudio = isSpeaking,
                        searchRanges = searchRangesByParagraph[paragraph.id].orEmpty(),
                        activeSearchRange = if (activeSearchMatch?.paragraphId == paragraph.id) activeSearchMatch.range else null,
                        spokenRange = if (isSpeaking) spokenCharRange else null,
                        onTap = onToggleChrome,
                        onLongPress = { onOpenParagraphActions(item.chapter, paragraph) },
                        onTapNote = { onOpenParagraphActions(item.chapter, paragraph) },
                    )
                }

                is BookStreamItem.BookFooter -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp, bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MinimalSectionBreak()
                        Text(
                            text = if (strings.isEnglish) {
                                "End of ${item.book.titleEn}"
                            } else {
                                "نهاية كتاب ${item.book.titleAr}"
                            },
                            fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Chapter-Per-Page Reader (Pages Mode):
 * - Strictly 1 swipeable page = 1 COMPLETE chapter (including ALL its subheadings & paragraphs
 *   on that single vertically scrollable page — never splits a chapter into tiny micro-pages
 *   and never mixes the next chapter onto the same page).
 * - Swiping left/right turns cleanly from Chapter 1 -> Chapter 2 -> ... -> Chapter N strictly
 *   inside THIS SAME BOOK (never opens another book).
 */
@Composable
private fun ChapterPerPageReader(
    stream: FullBookStream,
    initialChapterId: Int?,
    initialParagraphId: Int?,
    externalTargetChapterId: Int?,
    externalTargetParagraphId: Int?,
    externalJumpNonce: Int,
    localJumpChapterId: Int?,
    localJumpNonce: Int,
    pagedDeltaStep: Int,
    pagedStepNonce: Int,
    pulseParagraphId: Int?,
    searchRangesByParagraph: Map<Int, List<IntRange>>,
    activeSearchMatch: ChapterMatch?,
    activeSpokenParagraphId: Int?,
    spokenCharRange: IntRange?,
    audioBarVisible: Boolean,
    settings: ReaderSettings,
    bookmarkIds: Set<Int>,
    highlightsByParagraph: Map<Int, Highlight>,
    onToggleChrome: () -> Unit,
    onOpenParagraphActions: (Chapter, Paragraph) -> Unit,
    onChapterPageProgress: (
        chapterIndex: Int,
        totalChapters: Int,
        chapter: Chapter,
        visibleParagraph: Paragraph?,
        chapterFraction: Float,
    ) -> Unit,
) {
    val chapters = stream.chapters
    if (chapters.isEmpty()) return

    val paragraphsByChapterId = remember(stream.book.id, stream.paragraphs.size) {
        stream.paragraphs.groupBy { it.chapterId }
    }
    val chapterIndexById = remember(stream.book.id, chapters.size) {
        chapters.withIndex().associate { (idx, ch) -> ch.id to idx }
    }
    val chapterIndexByParagraphId = remember(stream.book.id, stream.paragraphs.size) {
        val map = HashMap<Int, Int>(stream.paragraphs.size * 2)
        for (p in stream.paragraphs) {
            chapterIndexById[p.chapterId]?.let { map[p.id] = it }
        }
        map
    }
    val partLabelByChapterId = remember(stream.book.id, stream.partsWithChapters.size) {
        val map = HashMap<Int, String>(chapters.size * 2)
        for (pwc in stream.partsWithChapters) {
            for (ch in pwc.chapters) {
                map[ch.id] = pwc.part.label
            }
        }
        map
    }

    val initialPage = remember(stream.book.id, chapters.size) {
        when {
            initialParagraphId != null -> chapterIndexByParagraphId[initialParagraphId]
                ?: initialChapterId?.let { chapterIndexById[it] } ?: 0
            initialChapterId != null -> chapterIndexById[initialChapterId] ?: 0
            else -> 0
        }.coerceIn(0, chapters.lastIndex)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { chapters.size })
    var lastHandledJumpNonce by remember(stream.book.id) { mutableIntStateOf(externalJumpNonce) }

    // External jump (from Search hit, Bookmark, Highlight, Book Index)
    LaunchedEffect(stream.book.id, externalJumpNonce) {
        if (externalJumpNonce != lastHandledJumpNonce) {
            lastHandledJumpNonce = externalJumpNonce
            val targetPage = when {
                externalTargetParagraphId != null -> chapterIndexByParagraphId[externalTargetParagraphId]
                    ?: externalTargetChapterId?.let { chapterIndexById[it] } ?: 0
                externalTargetChapterId != null -> chapterIndexById[externalTargetChapterId] ?: 0
                else -> 0
            }.coerceIn(0, chapters.lastIndex)
            if (pagerState.currentPage != targetPage) {
                pagerState.scrollToPage(targetPage)
            }
        }
    }

    // Instant chapter jump from Chapters sheet
    LaunchedEffect(localJumpNonce) {
        if (localJumpNonce > 0 && localJumpChapterId != null) {
            val targetPage = chapterIndexById[localJumpChapterId] ?: return@LaunchedEffect
            if (pagerState.currentPage != targetPage) {
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    // Bottom bar < and > turn to Previous / Next chapter page
    LaunchedEffect(pagedStepNonce) {
        if (pagedStepNonce > 0 && pagedDeltaStep != 0) {
            val next = (pagerState.currentPage + pagedDeltaStep).coerceIn(0, chapters.lastIndex)
            if (next != pagerState.currentPage) {
                pagerState.animateScrollToPage(next)
            }
        }
    }

    // Flip directly to the chapter page containing the active full-book search match
    LaunchedEffect(activeSearchMatch) {
        val match = activeSearchMatch ?: return@LaunchedEffect
        val targetPage = chapterIndexByParagraphId[match.paragraphId] ?: return@LaunchedEffect
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    // Auto-flip seamlessly when synchronized Arabic audio moves into the next chapter
    LaunchedEffect(activeSpokenParagraphId) {
        val pid = activeSpokenParagraphId ?: return@LaunchedEffect
        val targetPage = chapterIndexByParagraphId[pid] ?: return@LaunchedEffect
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 1,
        key = { idx -> chapters[idx].id },
    ) { pageIdx ->
        val chapter = chapters[pageIdx]
        val chapterParagraphs = paragraphsByChapterId[chapter.id].orEmpty()
        val partLabel = partLabelByChapterId[chapter.id].orEmpty()
        val isCurrentPage = pageIdx == pagerState.currentPage

        val initialListIdx = remember(chapter.id) {
            val pid = if (pageIdx == initialPage) initialParagraphId else null
            if (pid != null) {
                val pIdx = chapterParagraphs.indexOfFirst { it.id == pid }
                if (pIdx > 0) pIdx + 1 else 0
            } else {
                0
            }
        }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialListIdx)

        // Scroll straight to target paragraph on deep jump (Bookmark / Highlight / Search hit)
        LaunchedEffect(chapter.id, externalJumpNonce) {
            if (isCurrentPage && externalJumpNonce > 0 && externalTargetParagraphId != null) {
                val pIdx = chapterParagraphs.indexOfFirst { it.id == externalTargetParagraphId }
                if (pIdx >= 0) {
                    listState.scrollToItem(if (pIdx == 0) 0 else pIdx + 1)
                }
            }
        }

        // Scroll straight to active in-book search match inside this chapter
        LaunchedEffect(activeSearchMatch, isCurrentPage) {
            val match = activeSearchMatch ?: return@LaunchedEffect
            if (!isCurrentPage) return@LaunchedEffect
            val pIdx = chapterParagraphs.indexOfFirst { it.id == match.paragraphId }
            if (pIdx >= 0) {
                listState.animateScrollToItem(pIdx + 1)
            }
        }

        // Smooth auto-follow active spoken paragraph inside this chapter
        LaunchedEffect(activeSpokenParagraphId, isCurrentPage) {
            val pid = activeSpokenParagraphId ?: return@LaunchedEffect
            if (!isCurrentPage) return@LaunchedEffect
            val pIdx = chapterParagraphs.indexOfFirst { it.id == pid }
            if (pIdx >= 0) {
                val targetItem = pIdx + 1
                val visible = listState.layoutInfo.visibleItemsInfo.map { it.index }
                if (targetItem !in visible) {
                    listState.animateScrollToItem(targetItem)
                }
            }
        }

        // Live chapter scroll progress reporting for the currently visible chapter page
        LaunchedEffect(chapter.id, isCurrentPage) {
            if (!isCurrentPage) return@LaunchedEffect
            snapshotFlow {
                val first = listState.firstVisibleItemIndex
                val total = listState.layoutInfo.totalItemsCount
                val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: first
                Triple(first, last, total)
            }
                .distinctUntilChanged()
                .collect { (first, last, total) ->
                    if (chapterParagraphs.isEmpty()) {
                        onChapterPageProgress(pageIdx, chapters.size, chapter, null, 1f)
                        return@collect
                    }
                    val paraIdx = (first - 1).coerceIn(0, chapterParagraphs.lastIndex)
                    val frac = when {
                        total <= 2 || last >= total - 1 -> 1f
                        else -> (paraIdx.toFloat() / chapterParagraphs.lastIndex.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    }
                    onChapterPageProgress(pageIdx, chapters.size, chapter, chapterParagraphs[paraIdx], frac)
                }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleChrome,
                ),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = 78.dp,
                bottom = if (audioBarVisible) 172.dp else 118.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "ch_page_hdr_${chapter.id}") {
                val sub = if (partLabel.isNotBlank()) {
                    "$partLabel  ·  \u2066${pageIdx + 1} / ${chapters.size}\u2069"
                } else {
                    "\u2066${pageIdx + 1} / ${chapters.size}\u2069"
                }
                QafMedallionBanner(
                    title = chapter.title,
                    subtitle = sub,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            items(
                items = chapterParagraphs,
                key = { it.id },
            ) { paragraph ->
                val isSpeaking = isCurrentPage && paragraph.id == activeSpokenParagraphId
                EditorialParagraphBlock(
                    paragraph = paragraph,
                    displayText = paragraph.text,
                    settings = settings,
                    isBookmarked = paragraph.id in bookmarkIds,
                    highlight = highlightsByParagraph[paragraph.id],
                    isPulsing = isCurrentPage && paragraph.id == pulseParagraphId,
                    isActiveAudio = isSpeaking,
                    searchRanges = if (isCurrentPage) searchRangesByParagraph[paragraph.id].orEmpty() else emptyList(),
                    activeSearchRange = if (isCurrentPage && activeSearchMatch?.paragraphId == paragraph.id) activeSearchMatch.range else null,
                    spokenRange = if (isSpeaking) spokenCharRange else null,
                    onTap = onToggleChrome,
                    onLongPress = { onOpenParagraphActions(chapter, paragraph) },
                    onTapNote = { onOpenParagraphActions(chapter, paragraph) },
                )
            }

            item(key = "ch_page_ftr_${chapter.id}") {
                MinimalSectionBreak(modifier = Modifier.padding(top = 18.dp, bottom = 10.dp))
            }
        }
    }
}

@Composable
private fun BookMastheadBlock(
    book: BookSummary,
    compact: Boolean = false,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (compact) 2.dp else 6.dp, bottom = if (compact) 8.dp else 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
        if (!compact) {
            QafBookCoverThumbnail(
                book = book,
                compact = true,
                modifier = Modifier.width(68.dp),
            )
        }
        Text(
            text = book.titleAr,
            style = TextStyle(
                fontFamily = UiArabicFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 18.sp else 21.sp,
                lineHeight = if (compact) 26.sp else 30.sp,
                color = palette.inkPrimary,
                textDirection = TextDirection.Rtl,
                textAlign = TextAlign.Center,
            ),
        )
        if (strings.isEnglish) {
            Text(
                text = book.titleEn,
                fontFamily = uiFont,
                fontWeight = FontWeight.Medium,
                fontSize = if (compact) 12.sp else 13.sp,
                color = palette.inkSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = "${book.authorAr}  ·  ${strings.bookStatsLabel(book.totalParts, book.totalChapters, book.totalReadingMinutes)}",
            fontFamily = uiFont,
            fontSize = 11.sp,
            color = palette.inkMuted,
            textAlign = TextAlign.Center,
        )
        MinimalSectionBreak(modifier = Modifier.padding(top = 2.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorialParagraphBlock(
    paragraph: Paragraph,
    displayText: String,
    settings: ReaderSettings,
    isBookmarked: Boolean,
    highlight: Highlight?,
    isPulsing: Boolean,
    isActiveAudio: Boolean = false,
    searchRanges: List<IntRange> = emptyList(),
    activeSearchRange: IntRange? = null,
    spokenRange: IntRange? = null,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onTapNote: () -> Unit = onLongPress,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    val fontFamily = fontFamilyFor(settings.fontStyle)
    val baseBg = when {
        isActiveAudio -> palette.surfaceSubtle
        isPulsing -> palette.surface
        highlight != null -> palette.highlightFill(highlight.color)
        else -> Color.Transparent
    }
    val animatedBg by animateColorAsState(
        targetValue = baseBg,
        animationSpec = tween(220),
        label = "paragraph_bg",
    )

    if (paragraph.blockType == BlockType.DIVIDER) {
        HorizontalDivider(
            color = palette.divider,
            thickness = 0.8.dp,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        return
    }

    val textAlign = when (paragraph.blockType) {
        BlockType.SIGNATURE -> TextAlign.Left
        BlockType.SUBHEADING, BlockType.QURAN -> TextAlign.Right
        else -> if (settings.textAlign == ReaderTextAlign.JUSTIFY) TextAlign.Justify else TextAlign.Right
    }

    val hasTintedBox = animatedBg != Color.Transparent
    val containerModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(animatedBg)
        .then(
            if (isActiveAudio) {
                Modifier.border(0.85.dp, palette.cardBorder, RoundedCornerShape(10.dp))
            } else Modifier
        )
        .combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onTap,
            onLongClick = onLongPress,
        )
        .padding(
            horizontal = if (hasTintedBox) 10.dp else 0.dp,
            vertical = if (hasTintedBox) 8.dp else 0.dp,
        )

    val annotated = remember(
        displayText,
        palette.quranInk,
        palette.highlightGold,
        palette.ctaContainer,
        palette.ctaContent,
        searchRanges,
        activeSearchRange,
        spokenRange,
    ) {
        buildEditorialParagraphText(
            text = displayText,
            quranColor = palette.quranInk,
            searchRanges = searchRanges,
            searchHighlightBg = palette.highlightGold,
            activeSearchRange = activeSearchRange,
            activeSearchBg = palette.ctaContainer,
            activeSearchInk = palette.ctaContent,
            spokenRange = spokenRange,
            spokenHighlightBg = palette.ctaContainer,
            spokenInk = palette.ctaContent,
        )
    }

    Column(modifier = containerModifier) {
        when (paragraph.blockType) {
            BlockType.SUBHEADING -> {
                Text(
                    text = annotated,
                    style = TextStyle(
                        fontFamily = UiArabicFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (settings.fontSizeSp + 1f).sp,
                        lineHeight = ((settings.fontSizeSp + 1f) * 1.55f).sp,
                        color = palette.inkPrimary,
                        textDirection = TextDirection.Rtl,
                        textAlign = TextAlign.Right,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 2.dp),
                )
            }

            BlockType.QURAN -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = annotated,
                        style = TextStyle(
                            fontFamily = LiteraryArabicFontFamily,
                            fontSize = (settings.fontSizeSp + 2.5f).sp,
                            lineHeight = ((settings.fontSizeSp + 2.5f) * 1.9f).sp,
                            color = palette.quranInk,
                            textDirection = TextDirection.Rtl,
                            textAlign = TextAlign.Right,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    QafDottedUnderline()
                }
            }

            BlockType.SIGNATURE -> {
                Text(
                    text = annotated,
                    style = TextStyle(
                        fontFamily = UiArabicFontFamily,
                        fontSize = (settings.fontSizeSp - 3f).coerceAtLeast(13f).sp,
                        lineHeight = ((settings.fontSizeSp - 3f).coerceAtLeast(13f) * 1.6f).sp,
                        fontStyle = FontStyle.Italic,
                        color = palette.inkSecondary,
                        textDirection = TextDirection.Rtl,
                        textAlign = textAlign,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            else -> {
                Text(
                    text = annotated,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = settings.fontSizeSp.sp,
                        lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                        color = palette.inkPrimary,
                        textDirection = TextDirection.Rtl,
                        textAlign = textAlign,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (isBookmarked || (highlight != null && highlight.note.isNotBlank())) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceElevated.copy(alpha = 0.72f))
                    .border(0.6.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onTapNote)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isBookmarked) {
                    Icon(
                        BookIcons.BookmarkFilled,
                        contentDescription = null,
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (highlight != null && highlight.note.isNotBlank()) {
                    Text(
                        text = highlight.note,
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.sp,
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

@Composable
private fun ReaderSettingsSheetContent(
    settings: ReaderSettings,
    onSetTheme: (ReaderTheme) -> Unit,
    onSetReadingMode: (ReadingMode) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onSetFontStyle: (ReaderFontStyle) -> Unit,
    onSetTextAlign: (ReaderTextAlign) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 2-Mode Theme swatches (Soft White / Full Dark)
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
                        .clip(RoundedCornerShape(14.dp))
                        .qafBounceClick(pressedScale = 0.96f, onClick = { onSetTheme(theme) }),
                    shape = RoundedCornerShape(14.dp),
                    color = swatch.background,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) palette.inkPrimary else palette.cardBorder,
                    ),
                ) {
                    Text(
                        text = strings.themeLabel(theme),
                        fontFamily = uiFont,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 13.sp,
                        color = swatch.inkPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 13.dp),
                    )
                }
            }
        }

        // Restored Scroll / Pages Reading Mode toggle (both modes span the full book!)
        QafSlidingSegmentedControl(
            items = listOf(
                SegmentedItem(ReadingMode.SCROLL, strings.modeLabel(ReadingMode.SCROLL), BookIcons.ScrollVertical),
                SegmentedItem(ReadingMode.PAGED, strings.modeLabel(ReadingMode.PAGED), BookIcons.PagesHorizontal),
            ),
            selected = settings.readingMode,
            onSelect = onSetReadingMode,
        )

        // Sliding Font Family control
        QafSlidingSegmentedControl(
            items = ReaderFontStyle.entries.map { SegmentedItem(it, strings.fontLabel(it)) },
            selected = settings.fontStyle,
            onSelect = onSetFontStyle,
        )

        // Sliding Text Alignment control
        QafSlidingSegmentedControl(
            items = listOf(
                SegmentedItem(ReaderTextAlign.START, strings.alignLabel(ReaderTextAlign.START)),
                SegmentedItem(ReaderTextAlign.JUSTIFY, strings.alignLabel(ReaderTextAlign.JUSTIFY)),
            ),
            selected = settings.textAlign,
            onSelect = onSetTextAlign,
        )

        // Smooth custom Text Size slider
        QafSmoothSliderRow(
            label = strings.fontSize,
            valueText = "${settings.fontSizeSp.toInt()} sp",
            value = settings.fontSizeSp,
            valueRange = 15f..28f,
            stepSize = 1f,
            onPreviewValue = onSetFontSize,
            onCommitValue = onSetFontSize,
        )

        // Smooth custom Line Spacing slider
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
                fontSize = 13.sp,
                color = palette.inkPrimary,
            )
            QafToggleSwitch(
                checked = settings.keepScreenOn,
                onCheckedChange = onSetKeepScreenOn,
            )
        }
    }
}

@Composable
private fun ChaptersSheetContent(
    book: BookSummary,
    partsWithChapters: List<PartWithChapters>,
    currentChapterId: Int,
    completedChapterIds: Set<Int>,
    onSelectChapter: (Int) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val listState = rememberLazyListState()
    var filterQuery by remember { mutableStateOf("") }

    val totalChapters = remember(partsWithChapters) { partsWithChapters.sumOf { it.chapters.size } }
    val normQuery = remember(filterQuery) { ArabicNormalizer.normalizeForSearch(filterQuery).trim() }

    val filteredParts = remember(partsWithChapters, normQuery) {
        if (normQuery.isEmpty()) partsWithChapters
        else partsWithChapters.mapNotNull { pwc ->
            val matched = pwc.chapters.filter { ch ->
                ArabicNormalizer.normalizeForSearch(ch.title).contains(normQuery) ||
                    ch.sortOrder.toString().contains(normQuery)
            }
            if (matched.isEmpty()) null else pwc.copy(chapters = matched)
        }
    }

    LaunchedEffect(partsWithChapters, currentChapterId) {
        if (filterQuery.isEmpty() && currentChapterId > 0) {
            var idx = 0
            for (pwc in partsWithChapters) {
                if (partsWithChapters.size > 1) idx++
                val localIdx = pwc.chapters.indexOfFirst { it.id == currentChapterId }
                if (localIdx >= 0) {
                    listState.scrollToItem((idx + localIdx - 2).coerceAtLeast(0))
                    break
                }
                idx += pwc.chapters.size
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.82f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isEnglish) book.titleEn else book.titleAr,
                    fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.chapters} · $totalChapters",
                    fontFamily = uiFont,
                    fontSize = 11.5.sp,
                    color = palette.inkMuted,
                )
            }
        }

        if (totalChapters >= 10) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 10.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surface)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    BookIcons.Search,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(15.dp),
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (filterQuery.isEmpty()) {
                        Text(
                            text = if (strings.isEnglish) "Jump to chapter…" else "ابحث في الفصول…",
                            fontFamily = uiFont,
                            fontSize = 13.sp,
                            color = palette.inkMuted,
                        )
                    }
                    BasicTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = UiArabicFontFamily,
                            fontSize = 13.5.sp,
                            color = palette.inkPrimary,
                            textDirection = if (filterQuery.isEmpty() && strings.isEnglish) {
                                TextDirection.Ltr
                            } else {
                                TextDirection.ContentOrRtl
                            },
                        ),
                        cursorBrush = SolidColor(palette.inkPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (filterQuery.isNotEmpty()) {
                    IconButton(onClick = { filterQuery = "" }, modifier = Modifier.size(26.dp)) {
                        Icon(BookIcons.Close, contentDescription = "Clear", tint = palette.inkMuted, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        HorizontalDivider(color = palette.divider, thickness = 0.8.dp)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        ) {
            filteredParts.forEach { pwc ->
                if (partsWithChapters.size > 1) {
                    item(key = "sheet_part_${pwc.part.id}") {
                        Text(
                            text = pwc.part.title,
                            style = TextStyle(
                                fontFamily = UiArabicFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = palette.inkMuted,
                                textDirection = TextDirection.Rtl,
                                textAlign = TextAlign.Right,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                        )
                    }
                }
                items(
                    items = pwc.chapters,
                    key = { "sheet_ch_${it.id}" },
                ) { ch ->
                    val isCurrent = ch.id == currentChapterId
                    val isDone = ch.id in completedChapterIds
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCurrent) palette.surface else Color.Transparent)
                                .qafBounceClick(pressedScale = 0.985f, onClick = { onSelectChapter(ch.id) })
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${ch.sortOrder}",
                                fontFamily = uiFont,
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 11.5.sp,
                                color = if (isCurrent) palette.inkPrimary else palette.inkMuted,
                                modifier = Modifier.width(28.dp),
                            )
                            Text(
                                text = ch.title,
                                style = TextStyle(
                                    fontFamily = UiArabicFontFamily,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                    color = palette.inkPrimary,
                                    textDirection = TextDirection.Rtl,
                                    textAlign = TextAlign.Start,
                                ),
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(10.dp))
                            if (isDone && !isCurrent) {
                                Icon(
                                    BookIcons.Check,
                                    contentDescription = null,
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = strings.durationLabel(ch.readingMinutes),
                                fontFamily = uiFont,
                                fontSize = 11.sp,
                                color = palette.inkMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParagraphActionSheetContent(
    isBookmarked: Boolean,
    existingHighlight: Highlight?,
    onToggleBookmark: () -> Unit,
    onSaveHighlight: (HighlightColor, String) -> Unit,
    onDeleteHighlight: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onShareCard: () -> Unit,
    onListenFromHere: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    var selectedColor by remember { mutableStateOf(existingHighlight?.color ?: HighlightColor.GOLD) }
    var noteText by remember { mutableStateOf(existingHighlight?.note.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SheetIconAction(
                modifier = Modifier.weight(1f),
                icon = if (isBookmarked) BookIcons.BookmarkFilled else BookIcons.BookmarkOutline,
                label = if (isBookmarked) strings.bookmarked else strings.bookmark,
                active = isBookmarked,
                onClick = onToggleBookmark,
            )
            SheetIconAction(
                modifier = Modifier.weight(1f),
                icon = BookIcons.Copy,
                label = strings.copy,
                active = false,
                onClick = onCopy,
            )
            SheetIconAction(
                modifier = Modifier.weight(1f),
                icon = BookIcons.Share,
                label = strings.share,
                active = false,
                onClick = onShare,
            )
            SheetIconAction(
                modifier = Modifier.weight(1f),
                icon = BookIcons.BookOpen,
                label = if (strings.isEnglish) "Card" else "بطاقة",
                active = false,
                onClick = onShareCard,
            )
        }

        SheetIconAction(
            modifier = Modifier.fillMaxWidth(),
            icon = BookIcons.Headphones,
            label = strings.listenFromHere,
            active = false,
            onClick = onListenFromHere,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.highlight,
                fontFamily = uiFont,
                fontSize = 13.sp,
                color = palette.inkSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HighlightColor.entries.forEach { hc ->
                    val isSelected = selectedColor == hc
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.highlightSwatch(hc).copy(alpha = if (isSelected) 1f else 0.45f))
                            .qafBounceClick(pressedScale = 0.9f, onClick = { selectedColor = hc }),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                BookIcons.Check,
                                contentDescription = strings.colorLabel(hc),
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
                fontFamily = uiFont,
                fontSize = 13.sp,
                color = palette.inkPrimary,
                textDirection = TextDirection.Content,
            ),
            placeholder = {
                Text(
                    strings.notePlaceholder,
                    fontFamily = uiFont,
                    fontSize = 13.sp,
                    color = palette.inkMuted,
                )
            },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.inkPrimary,
                unfocusedBorderColor = palette.cardBorder,
                focusedTextColor = palette.inkPrimary,
                unfocusedTextColor = palette.inkPrimary,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (existingHighlight != null) {
                OutlinedButton(
                    onClick = onDeleteHighlight,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, palette.cardBorder),
                ) {
                    Text(strings.delete, fontFamily = uiFont, color = palette.danger, fontSize = 13.sp)
                }
            }
            QafPrimaryCapsule(
                label = strings.save,
                onClick = { onSaveHighlight(selectedColor, noteText) },
                height = 48.dp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SheetIconAction(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (active) palette.ctaContainer else palette.surface)
            .qafBounceClick(pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) palette.ctaContent else palette.inkPrimary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontFamily = uiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (active) palette.ctaContent else palette.inkPrimary,
        )
    }
}

@Composable
private fun SynchronizedAudioDock(
    audioState: AudioPlaybackState,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCycleSpeed: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 10.dp else 14.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Color.Black.copy(alpha = 0.2f),
                spotColor = Color.Black.copy(alpha = 0.25f),
            )
            .clip(RoundedCornerShape(28.dp))
            .background(palette.surfaceElevated)
            .border(0.9.dp, palette.cardBorder, RoundedCornerShape(28.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (audioState.isUnavailable) {
            Text(
                text = strings.audioUnavailable,
                fontFamily = uiFont,
                fontSize = 12.sp,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(BookIcons.Close, contentDescription = "Close", tint = palette.inkSecondary, modifier = Modifier.size(16.dp))
            }
        } else {
            val speedText = when {
                kotlin.math.abs(audioState.speechRate - 0.8f) < 0.03f -> "0.8×"
                kotlin.math.abs(audioState.speechRate - 1.0f) < 0.03f -> "1.0×"
                kotlin.math.abs(audioState.speechRate - 1.15f) < 0.03f -> "1.15×"
                kotlin.math.abs(audioState.speechRate - 1.3f) < 0.03f -> "1.3×"
                kotlin.math.abs(audioState.speechRate - 1.5f) < 0.03f -> "1.5×"
                else -> String.format(Locale.US, "%.2f×", audioState.speechRate).replace(".00×", ".0×")
            }
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .qafBounceClick(pressedScale = 0.92f, onClick = onCycleSpeed)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = speedText,
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    color = palette.inkPrimary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = BookIcons.ChevronBack,
                        contentDescription = strings.previous,
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.ctaContainer)
                        .qafBounceClick(pressedScale = 0.90f, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) BookIcons.PauseFilled else BookIcons.PlayFilled,
                        contentDescription = if (audioState.isPlaying) "Pause" else "Play",
                        tint = palette.ctaContent,
                        modifier = Modifier.size(17.dp),
                    )
                }

                IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = BookIcons.ChevronForward,
                        contentDescription = strings.next,
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (audioState.totalSpeakableCount > 0) {
                    Text(
                        text = "\u2066${audioState.currentSpeakableNumber}/${audioState.totalSpeakableCount}\u2069",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = palette.inkMuted,
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = BookIcons.Close,
                        contentDescription = "Close",
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}
