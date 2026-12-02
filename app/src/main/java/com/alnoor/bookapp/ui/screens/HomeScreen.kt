package com.alnoor.bookapp.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.alnoor.bookapp.domain.ReadingAnalyticsEngine
import com.alnoor.bookapp.domain.model.ReadingAnalyticsSummary
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.alnoor.bookapp.domain.model.BookCategory
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.PartWithChapters
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily
import kotlin.math.absoluteValue

/**
 * Interactive 3D Coverflow Gallery Home:
 * - Minimalist editorial masthead (clean menu circle only — no noisy book count pills)
 * - 120Hz 3D-perspective HorizontalPager Coverflow Stage with sculptural monochrome art covers
 * - Live crossfading spotlight metadata & instant Continue Reading / Chapters actions
 * - Curated horizontal Collection Shelves grouped cleanly by theme below
 * (Sidebar drawer & persistent swipeable floating bottom dock are hosted at the root in MainActivity)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    categories: List<BookCategory>,
    books: List<BookSummary>,
    activeBook: BookSummary,
    activeBookParts: List<PartWithChapters>,
    progressByBook: Map<Int, ReadingProgress>,
    analytics: ReadingAnalyticsSummary,
    onOpenDrawer: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAuthor: () -> Unit,
    onContinueReading: () -> Unit,
    onSelectBook: (bookId: Int, openIndex: Boolean) -> Unit,
    onOpenIndex: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val haptic = LocalHapticFeedback.current

    var inspectedBook by remember { mutableStateOf<BookSummary?>(null) }

    val activeProgress = progressByBook[activeBook.id] ?: ReadingProgress(bookId = activeBook.id)
    val allActiveChapters = remember(activeBookParts) { activeBookParts.flatMap { it.chapters } }
    val activeChapter = remember(allActiveChapters, activeProgress.chapterId) {
        allActiveChapters.firstOrNull { it.id == activeProgress.chapterId } ?: allActiveChapters.firstOrNull()
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val stageBooks = remember(books, activeBook.id) {
        val picked = mutableListOf<BookSummary>()
        picked.add(activeBook)
        val highlightSlugs = listOf(
            "al_noor_al_khalid",
            "emerald_hills_1",
            "adwa_quraniyya",
            "al_mawshur_1",
            "nabni_hadaratana",
            "al_qadar",
            "al_jarra_al_mashrukha",
            "shadd_al_rihal",
        )
        highlightSlugs.forEach { slug ->
            if (picked.size < 8) {
                books.firstOrNull { it.slug == slug && it.isAvailable && it !in picked }?.let { picked.add(it) }
            }
        }
        if (picked.size < 8) {
            books.filter { it.isAvailable && it !in picked }.take(8 - picked.size).forEach { picked.add(it) }
        }
        picked
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { stageBooks.size })

    val shelves = remember(categories, books) {
        categories.mapNotNull { cat ->
            val catBooks = books.filter { it.categoryId == cat.id }
                .sortedWith(compareByDescending<BookSummary> { it.isAvailable }.thenBy { it.sortOrder })
            if (catBooks.isEmpty()) null else cat to catBooks
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 116.dp),
    ) {
        // 1. Serene Editorial Masthead (clean menu icon only — no cluttered stats pill)
        item(key = "gallery_masthead") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 12.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .qafBounceClick(pressedScale = 0.92f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenDrawer()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = BookIcons.QafMenu,
                            contentDescription = if (strings.isEnglish) "Menu" else "القائمة",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    // Subtle Daily Reading Goal Ring Pill -> opens Reading Insights
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.surface)
                            .border(0.75.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                            .qafBounceClick(pressedScale = 0.94f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenStats()
                            }
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        val ringTrack = palette.cardBorder
                        val ringArc = palette.inkPrimary
                        val goalFrac = analytics.dailyGoalProgress.coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier.size(17.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 2.2.dp.toPx()
                                val inset = sw / 2f
                                val sz = Size(size.width - sw, size.height - sw)
                                drawArc(
                                    color = ringTrack,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = sz,
                                    style = Stroke(width = sw, cap = StrokeCap.Round),
                                )
                                if (goalFrac > 0.01f) {
                                    drawArc(
                                        color = ringArc,
                                        startAngle = -90f,
                                        sweepAngle = 360f * goalFrac,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = sz,
                                        style = Stroke(width = sw, cap = StrokeCap.Round),
                                    )
                                }
                            }
                            if (analytics.goalReachedToday) {
                                Icon(
                                    imageVector = BookIcons.Check,
                                    contentDescription = null,
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(9.dp),
                                )
                            }
                        }
                        val todayFmt = ReadingAnalyticsEngine.formatDuration(
                            analytics.todaySeconds,
                            strings.isEnglish,
                        )
                        val goalFmt = if (strings.isEnglish) "${analytics.dailyGoalMinutes}m" else "${analytics.dailyGoalMinutes} د"
                        Text(
                            text = "$todayFmt / $goalFmt",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = palette.inkPrimary,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.authorDisplay,
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (strings.isEnglish) 28.sp else 27.sp,
                        letterSpacing = if (strings.isEnglish) (-0.8).sp else 0.sp,
                        color = palette.inkPrimary,
                        modifier = Modifier.qafBounceClick(pressedScale = 0.99f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenAuthor()
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (strings.isEnglish) "Collected Works" else "الأعمال الكاملة",
                            fontFamily = uiFont,
                            fontSize = 13.sp,
                            color = palette.inkMuted,
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .qafBounceClick(pressedScale = 0.94f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenAuthor()
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = strings.biographyShort,
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = palette.inkSecondary,
                            )
                            Icon(
                                imageVector = BookIcons.ChevronForward,
                                contentDescription = strings.aboutAuthor,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }

        // 2. Interactive 3D Coverflow Stage
        item(key = "coverflow_stage") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cardWidth = 216.dp
                    val sidePadding = ((maxWidth - cardWidth) / 2f).coerceAtLeast(24.dp)
                    HorizontalPager(
                        state = pagerState,
                        pageSize = PageSize.Fixed(cardWidth),
                        contentPadding = PaddingValues(horizontal = sidePadding),
                        pageSpacing = 12.dp,
                        beyondViewportPageCount = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(334.dp),
                    ) { page ->
                        val book = stageBooks[page]
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)

                        val scale = lerp(1f, 0.84f, absOffset)
                        val alpha = lerp(1f, 0.48f, absOffset)
                        val yShift = lerp(0f, 18f, absOffset)
                        val rotY = (pageOffset * -15f).coerceIn(-18f, 18f)

                        val bProg = progressByBook[book.id]
                        val frac = if (book.isAvailable && bProg != null && book.totalChapters > 0) {
                            val done = bProg.completedChapterIds.size
                            val partial = if (bProg.chapterId in bProg.completedChapterIds) 0f else bProg.chapterProgressFraction
                            ((done + partial) / book.totalChapters.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                    translationY = yShift
                                    rotationY = rotY
                                    cameraDistance = 14f * density
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            QafBookCoverThumbnail(
                                book = book,
                                progressFraction = frac,
                                heroMode = true,
                                modifier = Modifier
                                    .width(214.dp)
                                    .qafBounceClick(pressedScale = 0.96f) {
                                        if (book.isAvailable) {
                                            if (book.id == activeBook.id) onContinueReading()
                                            else onSelectBook(book.id, false)
                                        } else {
                                            inspectedBook = book
                                        }
                                    },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Minimal Sculptural Pager Bar Indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(stageBooks.size) { idx ->
                        val isCur = pagerState.currentPage == idx
                        val dotW by animateFloatAsState(
                            targetValue = if (isCur) 18f else 5f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
                            label = "dot_w",
                        )
                        Box(
                            modifier = Modifier
                                .width(dotW.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(if (isCur) palette.inkPrimary else palette.cardBorder),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Live Crossfading Spotlight Info & Actions for the centered Coverflow book
                val focusedBook = stageBooks[pagerState.currentPage.coerceIn(0, stageBooks.lastIndex)]
                AnimatedContent(
                    targetState = focusedBook,
                    transitionSpec = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(140))
                    },
                    label = "stage_meta",
                ) { book ->
                    val cat = categoryMap[book.categoryId]
                    val bProg = progressByBook[book.id]
                    val started = (bProg?.updatedAt ?: 0L) > 0L
                    val frac = if (book.isAvailable && bProg != null && book.totalChapters > 0) {
                        val done = bProg.completedChapterIds.size
                        val partial = if (bProg.chapterId in bProg.completedChapterIds) 0f else bProg.chapterProgressFraction
                        ((done + partial) / book.totalChapters.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (cat != null) {
                            Text(
                                text = if (strings.isEnglish) cat.titleEn.uppercase() else cat.titleAr,
                                fontFamily = uiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                letterSpacing = if (strings.isEnglish) 0.9.sp else 0.sp,
                                color = palette.inkMuted,
                            )
                        }

                        Text(
                            text = if (strings.isEnglish) book.titleEn else book.titleAr,
                            style = TextStyle(
                                fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 19.sp,
                                letterSpacing = if (strings.isEnglish) (-0.3).sp else 0.sp,
                                color = palette.inkPrimary,
                                textAlign = TextAlign.Center,
                                textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (book.isAvailable) {
                            val subLine = if (book.id == activeBook.id && activeChapter != null) {
                                "${activeChapter.title}  ·  \u2066${activeChapter.sortOrder}/${book.totalChapters}\u2069"
                            } else {
                                strings.bookStatsLabel(book.totalParts, book.totalChapters, book.totalReadingMinutes)
                            }
                            Text(
                                text = subLine,
                                style = TextStyle(
                                    fontFamily = UiArabicFontFamily,
                                    fontSize = 12.sp,
                                    color = palette.inkSecondary,
                                    textAlign = TextAlign.Center,
                                    textDirection = TextDirection.Rtl,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (frac > 0.005f) {
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.56f)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(palette.surface),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(palette.inkPrimary),
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                QafPrimaryCapsule(
                                    label = if (started) strings.continueReading else strings.startReading,
                                    onClick = {
                                        if (book.id == activeBook.id) onContinueReading()
                                        else onSelectBook(book.id, false)
                                    },
                                    height = 46.dp,
                                )
                                Box(
                                    modifier = Modifier
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(23.dp))
                                        .background(palette.surface)
                                        .qafBounceClick(pressedScale = 0.95f) {
                                            if (book.id == activeBook.id) onOpenIndex()
                                            else onSelectBook(book.id, true)
                                        }
                                        .padding(horizontal = 18.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = strings.openChapters,
                                        fontFamily = uiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = palette.inkPrimary,
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = if (strings.isEnglish) book.descriptionEn else book.descriptionAr,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = palette.inkSecondary,
                                    textAlign = TextAlign.Center,
                                    textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )

                            Spacer(Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(palette.surface)
                                    .qafBounceClick(pressedScale = 0.95f) { inspectedBook = book }
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.comingSoon,
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = palette.inkSecondary,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    color = palette.divider,
                    thickness = 0.8.dp,
                )
            }
        }

        // 3. Curated Horizontal Collection Shelves
        items(
            items = shelves,
            key = { (cat, _) -> "shelf_${cat.id}" },
        ) { (category, catBooks) ->
            CollectionBookShelf(
                indexNumber = category.sortOrder,
                title = if (strings.isEnglish) category.titleEn else category.titleAr,
                books = catBooks,
                progressByBook = progressByBook,
                onBookClick = { book -> inspectedBook = book },
            )
        }
    }

    // Book Inspector Sheet
    inspectedBook?.let { target ->
        val cat = categoryMap[target.categoryId]
        val bProg = progressByBook[target.id]
        val hasStartedBook = (bProg?.updatedAt ?: 0L) > 0L
        val bookFrac = if (target.isAvailable && bProg != null && target.totalChapters > 0) {
            val done = bProg.completedChapterIds.size
            val partial = if (bProg.chapterId in bProg.completedChapterIds) 0f else bProg.chapterProgressFraction
            ((done + partial) / target.totalChapters.toFloat()).coerceIn(0f, 1f)
        } else 0f

        ModalBottomSheet(
            onDismissRequest = { inspectedBook = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QafBookCoverThumbnail(
                        book = target,
                        progressFraction = bookFrac,
                        compact = true,
                        modifier = Modifier.width(72.dp),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (cat != null) {
                            Text(
                                text = if (strings.isEnglish) cat.titleEn else cat.titleAr,
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = palette.inkMuted,
                            )
                        }
                        Text(
                            text = target.titleAr,
                            style = TextStyle(
                                fontFamily = UiArabicFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                lineHeight = 26.sp,
                                color = palette.inkPrimary,
                                textDirection = TextDirection.Rtl,
                                textAlign = TextAlign.Right,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (strings.isEnglish && target.titleEn.isNotBlank()) {
                            Text(
                                text = target.titleEn,
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                color = palette.inkSecondary,
                            )
                        }
                        if (target.isAvailable) {
                            Text(
                                text = strings.bookStatsLabel(target.totalParts, target.totalChapters, target.totalReadingMinutes),
                                fontFamily = uiFont,
                                fontSize = 11.sp,
                                color = palette.inkMuted,
                            )
                        }
                    }
                }

                val desc = if (strings.isEnglish) target.descriptionEn else target.descriptionAr
                if (desc.isNotBlank()) {
                    Text(
                        text = desc,
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 13.sp,
                            lineHeight = 21.sp,
                            color = palette.inkSecondary,
                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (target.isAvailable) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(palette.surface)
                                .qafBounceClick(pressedScale = 0.96f) {
                                    inspectedBook = null
                                    onSelectBook(target.id, true)
                                }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.openChapters,
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = palette.inkPrimary,
                            )
                        }
                        QafPrimaryCapsule(
                            label = if (hasStartedBook) strings.continueReading else strings.startReading,
                            onClick = {
                                inspectedBook = null
                                onSelectBook(target.id, false)
                            },
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    HorizontalDivider(color = palette.divider, thickness = 0.8.dp)
                    Text(
                        text = strings.comingSoonMessage,
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        color = palette.inkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionBookShelf(
    indexNumber: Int,
    title: String,
    books: List<BookSummary>,
    progressByBook: Map<Int, ReadingProgress>,
    onBookClick: (BookSummary) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "\u20660$indexNumber\u2069",
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = palette.inkMuted,
                )
                Text(
                    text = title,
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    letterSpacing = if (strings.isEnglish) (-0.2).sp else 0.sp,
                    color = palette.inkPrimary,
                )
            }
            Text(
                text = "${books.size}",
                fontFamily = uiFont,
                fontSize = 12.sp,
                color = palette.inkMuted,
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(items = books, key = { "shelf_bk_${it.id}" }) { book ->
                val bProg = progressByBook[book.id]
                val frac = if (book.isAvailable && bProg != null && book.totalChapters > 0) {
                    val done = bProg.completedChapterIds.size
                    val partial = if (bProg.chapterId in bProg.completedChapterIds) 0f else bProg.chapterProgressFraction
                    ((done + partial) / book.totalChapters.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .qafBounceClick(pressedScale = 0.95f) { onBookClick(book) },
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    QafBookCoverThumbnail(
                        book = book,
                        progressFraction = frac,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = if (strings.isEnglish) book.titleEn else book.titleAr,
                        style = TextStyle(
                            fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                            fontWeight = if (book.isAvailable) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = if (book.isAvailable) palette.inkPrimary else palette.inkSecondary,
                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                            textAlign = if (strings.isEnglish) TextAlign.Start else TextAlign.Right,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
