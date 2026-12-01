package com.alnoor.bookapp.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.SolidColor
import com.alnoor.bookapp.domain.ArabicNormalizer
import com.alnoor.bookapp.ui.components.QuoteCardSharer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.alnoor.bookapp.domain.PaginationEngine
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
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafDottedUnderline
import com.alnoor.bookapp.ui.components.QafMedallionBanner
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.QafSlidingSegmentedControl
import com.alnoor.bookapp.ui.components.QafSmoothSliderRow
import com.alnoor.bookapp.ui.components.QafTagPill
import com.alnoor.bookapp.ui.components.QafToggleSwitch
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Symmetrical, uncluttered Qaf Book Reader (exact 1:1 balance of qaf_gp_2.png):
 * - Top: circular back button | centered "1 / 34" | plain script/Aa button (3 balanced items)
 * - Body: always RTL for Arabic book text, strict 24dp margins, soft top/bottom dissolve fades
 * - Bottom: < | Copy | [ 35% · 5 min ] | Share | >
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    book: BookSummary,
    readerState: ReaderUiState,
    partsWithChapters: List<PartWithChapters>,
    settings: ReaderSettings,
    bookmarks: List<Bookmark>,
    highlights: List<Highlight>,
    completedChapterIds: Set<Int>,
    onBack: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onNextChapter: () -> Unit,
    onPreviousChapter: () -> Unit,
    onReportProgress: (bookId: Int, chapterId: Int, paragraphId: Int, paragraphOrder: Int, fraction: Float) -> Unit,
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
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var chromeVisible by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var selectedParagraph by remember { mutableStateOf<Paragraph?>(null) }
    var currentVisibleParagraph by remember { mutableStateOf<Paragraph?>(null) }
    var currentFraction by remember { mutableStateOf(0f) }
    var pageLabel by remember { mutableStateOf("") }

    val bookmarkIds = remember(bookmarks) { bookmarks.map { it.paragraphId }.toSet() }
    val highlightsByParagraph = remember(highlights) { highlights.associateBy { it.paragraphId } }

    val chapter = readerState.chapter
    val remainingMinutes = remember(chapter, currentFraction) {
        if (chapter == null) 0
        else ((1f - currentFraction) * chapter.readingMinutes).toInt().coerceAtLeast(1)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        if (readerState.isLoadingChapter || chapter == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = palette.inkPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            // Arabic book prose always flows naturally Right-to-Left regardless of UI language
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                when (settings.readingMode) {
                    ReadingMode.SCROLL -> VerticalScrollReader(
                        chapter = chapter,
                        partLabel = readerState.partLabel,
                        paragraphs = readerState.paragraphs,
                        targetParagraphId = readerState.targetParagraphId,
                        targetJumpNonce = readerState.targetJumpNonce,
                        pulseParagraphId = readerState.highlightedPulseParagraphId,
                        settings = settings,
                        bookmarkIds = bookmarkIds,
                        highlightsByParagraph = highlightsByParagraph,
                        hasPreviousChapter = readerState.hasPreviousChapter,
                        hasNextChapter = readerState.hasNextChapter,
                        onToggleChrome = { chromeVisible = !chromeVisible },
                        onParagraphLongPress = { p ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedParagraph = p
                        },
                        onProgressChanged = { para, fraction ->
                            currentVisibleParagraph = para
                            currentFraction = fraction
                            pageLabel = "${(fraction * 100).toInt()}%"
                            onReportProgress(book.id, chapter.id, para.id, para.orderInChapter, fraction)
                        },
                        onPreviousChapter = onPreviousChapter,
                        onNextChapter = onNextChapter,
                    )

                    ReadingMode.PAGED -> HorizontalPagedReader(
                        chapter = chapter,
                        partLabel = readerState.partLabel,
                        paragraphs = readerState.paragraphs,
                        targetParagraphId = readerState.targetParagraphId,
                        targetJumpNonce = readerState.targetJumpNonce,
                        pulseParagraphId = readerState.highlightedPulseParagraphId,
                        settings = settings,
                        bookmarkIds = bookmarkIds,
                        highlightsByParagraph = highlightsByParagraph,
                        hasPreviousChapter = readerState.hasPreviousChapter,
                        hasNextChapter = readerState.hasNextChapter,
                        onToggleChrome = { chromeVisible = !chromeVisible },
                        onParagraphLongPress = { p ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedParagraph = p
                        },
                        onPageChanged = { pageIdx, totalPages, firstPara ->
                            currentVisibleParagraph = firstPara
                            val fraction = if (totalPages <= 1) 1f else (pageIdx + 1f) / totalPages.toFloat()
                            currentFraction = fraction
                            pageLabel = "\u2066${pageIdx + 1} / $totalPages\u2069"
                            if (firstPara != null) {
                                onReportProgress(book.id, chapter.id, firstPara.id, firstPara.orderInChapter, fraction)
                            }
                        },
                        onPreviousChapter = onPreviousChapter,
                        onNextChapter = onNextChapter,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(palette.background)
                    .statusBarsPadding(),
            )

            if (!chromeVisible) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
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
                            progress = { currentFraction.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp),
                            color = palette.inkPrimary.copy(alpha = 0.4f),
                            trackColor = palette.divider,
                        )
                    }
                }
            }
        }

        // Symmetrical 3-item Qaf Top Bar (qaf_gp_2.png)
        AnimatedVisibility(
            visible = chromeVisible,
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    QafCircleButton(
                        icon = BookIcons.BackArrow,
                        contentDescription = "Back",
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = onBack,
                    )

                    Text(
                        text = if (chapter != null) "\u2066${chapter.sortOrder} / ${book.totalChapters}\u2069" else "",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = palette.inkPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .qafBounceClick(pressedScale = 0.94f, onClick = { showChaptersSheet = true })
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )

                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = BookIcons.Typography,
                            contentDescription = strings.settings,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(palette.background, Color.Transparent)
                            )
                        ),
                )
            }
        }

        // Symmetrical Qaf Bottom Bar (<   ❐   [ 35% · 5 min ]   ↑   >)
        AnimatedVisibility(
            visible = chromeVisible && chapter != null,
            enter = fadeIn(tween(150)) + slideInVertically(spring(stiffness = 500f, dampingRatio = 0.85f)) { it },
            exit = fadeOut(tween(130)) + slideOutVertically(tween(150)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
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
                        onClick = onPreviousChapter,
                        enabled = readerState.hasPreviousChapter,
                    ) {
                        Icon(
                            BookIcons.ChevronBack,
                            contentDescription = strings.previous,
                            tint = if (readerState.hasPreviousChapter) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.3f),
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = currentVisibleParagraph ?: readerState.paragraphs.firstOrNull()
                            if (target != null) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val quote = "«${target.text}»\n— ${book.titleAr}، ${book.authorAr}"
                                clipboard.setPrimaryClip(ClipData.newPlainText("quote", quote))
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
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${pageLabel.ifEmpty { "0%" }}  ·  ${strings.durationLabel(remainingMinutes)}",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = palette.inkPrimary,
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = currentVisibleParagraph ?: readerState.paragraphs.firstOrNull()
                            if (target != null) {
                                val quote = "«${target.text}»\n— ${book.titleAr} (${chapter?.title.orEmpty()})، ${book.authorAr}"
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
                        onClick = onNextChapter,
                        enabled = readerState.hasNextChapter,
                    ) {
                        Icon(
                            BookIcons.ChevronForward,
                            contentDescription = strings.next,
                            tint = if (readerState.hasNextChapter) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.3f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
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
                partsWithChapters = partsWithChapters,
                currentChapterId = chapter?.id ?: -1,
                completedChapterIds = completedChapterIds,
                onSelectChapter = { cid ->
                    showChaptersSheet = false
                    onSelectChapter(cid)
                },
            )
        }
    }

    selectedParagraph?.let { para ->
        val chapterTitle = chapter?.title.orEmpty()
        val isBookmarked = para.id in bookmarkIds
        val existingHighlight = highlightsByParagraph[para.id]
        ModalBottomSheet(
            onDismissRequest = { selectedParagraph = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            ParagraphActionSheetContent(
                isBookmarked = isBookmarked,
                existingHighlight = existingHighlight,
                onToggleBookmark = {
                    onToggleBookmark(book.id, book.titleAr, para, chapterTitle)
                    selectedParagraph = null
                },
                onSaveHighlight = { color, note ->
                    onSaveHighlight(book.id, book.titleAr, para, chapterTitle, color, note)
                    selectedParagraph = null
                },
                onDeleteHighlight = {
                    onDeleteHighlight(para.id)
                    selectedParagraph = null
                },
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val quote = "«${para.text}»\n— ${book.titleAr}، ${book.authorAr}"
                    clipboard.setPrimaryClip(ClipData.newPlainText("quote", quote))
                    selectedParagraph = null
                },
                onShare = {
                    val quote = "«${para.text}»\n— ${book.titleAr} ($chapterTitle)، ${book.authorAr}"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, quote)
                    }
                    context.startActivity(Intent.createChooser(intent, strings.share))
                    selectedParagraph = null
                },
                onShareCard = {
                    QuoteCardSharer.shareQuoteCard(
                        context = context,
                        book = book,
                        chapterTitle = chapterTitle,
                        quoteText = para.text,
                        isDark = palette.isDark,
                    )
                    selectedParagraph = null
                },
            )
        }
    }
}

@Composable
private fun VerticalScrollReader(
    chapter: Chapter,
    partLabel: String,
    paragraphs: List<Paragraph>,
    targetParagraphId: Int?,
    targetJumpNonce: Int,
    pulseParagraphId: Int?,
    settings: ReaderSettings,
    bookmarkIds: Set<Int>,
    highlightsByParagraph: Map<Int, Highlight>,
    hasPreviousChapter: Boolean,
    hasNextChapter: Boolean,
    onToggleChrome: () -> Unit,
    onParagraphLongPress: (Paragraph) -> Unit,
    onProgressChanged: (Paragraph, Float) -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val listState = rememberLazyListState()

    LaunchedEffect(chapter.id, targetJumpNonce) {
        if (paragraphs.isNotEmpty()) {
            val idx = targetParagraphId?.let { tid -> paragraphs.indexOfFirst { it.id == tid } } ?: 0
            val scrollIndex = if (idx <= 0) 0 else idx + 1
            listState.scrollToItem(scrollIndex)
        }
    }

    LaunchedEffect(chapter.id, paragraphs) {
        snapshotFlow {
            val firstVisible = listState.firstVisibleItemIndex
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: firstVisible
            Triple(firstVisible, lastVisible, totalItems)
        }
            .distinctUntilChanged()
            .collect { (firstVisible, lastVisible, totalItems) ->
                if (paragraphs.isEmpty()) return@collect
                val paraIndex = (firstVisible - 1).coerceIn(0, paragraphs.lastIndex)
                val fraction = when {
                    totalItems <= 2 || lastVisible >= totalItems - 1 -> 1f
                    else -> (paraIndex.toFloat() / paragraphs.lastIndex.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                }
                onProgressChanged(paragraphs[paraIndex], fraction)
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
            bottom = 114.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "chapter_header_${chapter.id}") {
            QafMedallionBanner(
                title = chapter.title,
                subtitle = partLabel,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        items(
            items = paragraphs,
            key = { it.id },
        ) { paragraph ->
            EditorialParagraphBlock(
                paragraph = paragraph,
                displayText = paragraph.text,
                settings = settings,
                isBookmarked = paragraph.id in bookmarkIds,
                highlight = highlightsByParagraph[paragraph.id],
                isPulsing = paragraph.id == pulseParagraphId,
                onTap = onToggleChrome,
                onLongPress = { onParagraphLongPress(paragraph) },
            )
        }

        item(key = "chapter_footer_${chapter.id}") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                MinimalSectionBreak()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (hasPreviousChapter) {
                        OutlinedButton(
                            onClick = onPreviousChapter,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, palette.cardBorder),
                        ) {
                            Text(
                                text = strings.previous,
                                fontFamily = uiFont,
                                color = palette.inkPrimary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    if (hasNextChapter) {
                        QafPrimaryCapsule(
                            label = strings.nextChapter,
                            onClick = onNextChapter,
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalPagedReader(
    chapter: Chapter,
    partLabel: String,
    paragraphs: List<Paragraph>,
    targetParagraphId: Int?,
    targetJumpNonce: Int,
    pulseParagraphId: Int?,
    settings: ReaderSettings,
    bookmarkIds: Set<Int>,
    highlightsByParagraph: Map<Int, Highlight>,
    hasPreviousChapter: Boolean,
    hasNextChapter: Boolean,
    onToggleChrome: () -> Unit,
    onParagraphLongPress: (Paragraph) -> Unit,
    onPageChanged: (pageIndex: Int, totalPages: Int, firstParagraph: Paragraph?) -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth.value
        val heightDp = maxHeight.value

        val pages = remember(
            chapter.id,
            paragraphs,
            settings.fontSizeSp,
            settings.lineHeightMultiplier,
            widthDp.toInt(),
            heightDp.toInt(),
        ) {
            PaginationEngine.paginate(
                paragraphs = paragraphs,
                fontSizeSp = settings.fontSizeSp,
                lineHeightMultiplier = settings.lineHeightMultiplier,
                viewportWidthDp = widthDp,
                viewportHeightDp = heightDp,
            )
        }

        if (pages.isEmpty()) return@BoxWithConstraints

        val initialPage = remember(chapter.id, targetJumpNonce, pages) {
            targetParagraphId?.let { PaginationEngine.findPageIndexForParagraph(pages, it) } ?: 0
        }
        val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })

        LaunchedEffect(chapter.id, targetJumpNonce, pages) {
            val target = targetParagraphId?.let { PaginationEngine.findPageIndexForParagraph(pages, it) } ?: 0
            if (target in pages.indices && pagerState.currentPage != target) {
                pagerState.scrollToPage(target)
            }
        }

        LaunchedEffect(pagerState, pages) {
            snapshotFlow { pagerState.currentPage }
                .distinctUntilChanged()
                .collect { idx ->
                    val page = pages.getOrNull(idx)
                    onPageChanged(idx, pages.size, page?.slices?.firstOrNull()?.paragraph)
                }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { pageIdx ->
            val page = pages[pageIdx]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleChrome,
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 74.dp, bottom = 84.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (page.isChapterOpening) {
                        QafMedallionBanner(
                            title = chapter.title,
                            subtitle = partLabel,
                        )
                    }
                    page.slices.forEach { slice ->
                        EditorialParagraphBlock(
                            paragraph = slice.paragraph,
                            displayText = slice.displayText,
                            settings = settings,
                            isBookmarked = slice.paragraph.id in bookmarkIds,
                            highlight = highlightsByParagraph[slice.paragraph.id],
                            isPulsing = slice.paragraph.id == pulseParagraphId,
                            onTap = onToggleChrome,
                            onLongPress = { onParagraphLongPress(slice.paragraph) },
                        )
                    }
                }

                if (pageIdx == pages.lastIndex && hasNextChapter) {
                    QafPrimaryCapsule(
                        label = strings.nextChapter,
                        onClick = onNextChapter,
                        height = 46.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    )
                } else if (pageIdx == 0 && hasPreviousChapter && pages.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = onPreviousChapter) {
                            Text(strings.previous, fontFamily = uiFont, fontSize = 12.sp, color = palette.inkSecondary)
                        }
                        TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(1) } }) {
                            Text(strings.next, fontFamily = uiFont, fontSize = 12.sp, color = palette.inkPrimary)
                        }
                    }
                }
            }
        }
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
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val fontFamily = fontFamilyFor(settings.fontStyle)
    val baseBg = when {
        isPulsing -> palette.surface
        highlight != null -> palette.highlightFill(highlight.color)
        else -> Color.Transparent
    }
    val animatedBg by animateColorAsState(
        targetValue = baseBg,
        animationSpec = tween(260),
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

    Column(modifier = containerModifier) {
        when (paragraph.blockType) {
            BlockType.SUBHEADING -> {
                Text(
                    text = displayText,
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
                        text = displayText,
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
                    text = displayText,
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
                val annotated = remember(displayText, palette.quranInk) {
                    buildEditorialParagraphText(
                        text = displayText,
                        quranColor = palette.quranInk,
                    )
                }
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
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isBookmarked) {
                    Icon(
                        BookIcons.BookmarkFilled,
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (highlight != null && highlight.note.isNotBlank()) {
                    QafTagPill(text = highlight.note)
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

        // Sliding Reading Mode control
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
            valueText = String.format("%.2f×", settings.lineHeightMultiplier),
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

    // Automatically jump to the active chapter when opening the sheet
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
            Text(
                text = strings.chapters,
                fontFamily = uiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = palette.inkPrimary,
            )
            Text(
                text = "$totalChapters",
                fontFamily = uiFont,
                fontSize = 12.sp,
                color = palette.inkMuted,
            )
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
                                textAlign = TextAlign.Right,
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) palette.ctaContent else palette.inkPrimary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = uiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = if (active) palette.ctaContent else palette.inkPrimary,
        )
    }
}
