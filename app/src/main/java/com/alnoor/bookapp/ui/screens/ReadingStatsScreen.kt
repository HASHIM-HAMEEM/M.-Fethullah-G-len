package com.alnoor.bookapp.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.ReadingAnalyticsEngine
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.CloudEdition
import com.alnoor.bookapp.domain.model.CloudReadingProgress
import com.alnoor.bookapp.domain.model.DailyReadingStat
import com.alnoor.bookapp.domain.model.ReadingAnalyticsSummary
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.domain.model.cloudEditionIdFromStatsBookId
import com.alnoor.bookapp.domain.model.isRtlLanguageCode
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.CloudEditionCoverThumbnail
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafHaptics
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily
import kotlin.math.max

private val GOAL_PRESETS = listOf(10, 15, 20, 30, 45, 60)

/**
 * Monochrome Editorial Reading Analytics & Daily Goal Screen:
 * - Animated hero Daily Goal Ring with live today's reading duration & preset selector
 * - Key reading metrics strip (Current Streak, Total Time, Completed Chapters)
 * - 7-day architectural bar chart with dashed daily-goal threshold line
 * - Per-book reading time breakdown with miniature copperplate covers
 */
@Composable
fun ReadingStatsScreen(
    analytics: ReadingAnalyticsSummary,
    books: List<BookSummary>,
    progressByBook: Map<Int, ReadingProgress>,
    cloudEditions: List<CloudEdition>,
    cloudProgressByEdition: Map<Long, CloudReadingProgress>,
    onBack: () -> Unit,
    onSetDailyGoalMinutes: (Int) -> Unit,
    onOpenBook: (bookId: Int) -> Unit,
    onOpenCloudEdition: (editionId: Long) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current

    val bookById = remember(books) { books.associateBy { it.id } }
    val cloudEditionById = remember(cloudEditions) { cloudEditions.associateBy { it.editionId } }
    val totalCompletedChapters = remember(progressByBook, cloudProgressByEdition) {
        progressByBook.values.sumOf { it.completedChapterIds.size } +
            cloudProgressByEdition.values.sumOf { it.completedSectionIds.size }
    }
    val trackedBooksCount = remember(progressByBook, cloudProgressByEdition, analytics.topBooksByTime) {
        val fromProgress = cloudProgressByEdition.size + progressByBook.size
        maxOf(fromProgress, analytics.topBooksByTime.size)
    }
    val maxBookSeconds = remember(analytics.topBooksByTime) {
        analytics.topBooksByTime.maxOfOrNull { it.totalSeconds }?.coerceAtLeast(1) ?: 1
    }

    val animatedProgress by animateFloatAsState(
        targetValue = analytics.dailyGoalProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "goal_ring_sweep",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = adaptive.maxFeedWidth)
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // 1. Harmonized Editorial Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QafCircleButton(
                icon = BookIcons.BackArrow,
                contentDescription = if (strings.isEnglish) "Back" else "رجوع",
                size = 40.dp,
                iconSize = 19.dp,
                onClick = onBack,
            )

            Text(
                text = strings.readingInsights,
                fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else uiFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = palette.inkPrimary,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
        ) {
            // 2. Hero Animated Daily Goal Ring
            item(key = "stats_goal_ring") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Box(
                        modifier = Modifier.size(196.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val trackColor = palette.surface
                        val arcColor = if (analytics.goalReachedToday) palette.audioAccent else palette.accent
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 11.dp.toPx()
                            val inset = strokeW / 2f + 2.dp.toPx()
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                            if (animatedProgress > 0.002f) {
                                drawArc(
                                    color = arcColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = strings.todayLabel,
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                letterSpacing = if (strings.isEnglish) 0.7.sp else 0.sp,
                                color = palette.inkMuted,
                            )
                            Text(
                                text = ReadingAnalyticsEngine.formatDuration(
                                    analytics.todaySeconds,
                                    strings.isEnglish,
                                ),
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                                letterSpacing = (-0.8).sp,
                                color = palette.inkPrimary,
                            )
                            Text(
                                text = if (strings.isEnglish) {
                                    "of ${analytics.dailyGoalMinutes}m goal"
                                } else {
                                    "من هدف ${analytics.dailyGoalMinutes} د"
                                },
                                fontFamily = uiFont,
                                fontSize = 12.sp,
                                color = palette.inkSecondary,
                            )
                            if (analytics.goalReachedToday) {
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.ctaContainer)
                                        .padding(horizontal = 8.dp, vertical = 2.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = BookIcons.Check,
                                        contentDescription = null,
                                        tint = palette.ctaContent,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = strings.goalReached,
                                        fontFamily = uiFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                        color = palette.ctaContent,
                                    )
                                }
                            }
                        }
                    }

                    // Daily Goal Presets Row
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.dailyGoal,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = if (strings.isEnglish) 0.8.sp else 0.sp,
                            color = palette.inkMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GOAL_PRESETS.forEach { presetMin ->
                                val selected = analytics.dailyGoalMinutes == presetMin
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) palette.ctaContainer else palette.accentSoft)
                                        .qafBounceClick(pressedScale = 0.94f) {
                                            QafHaptics.tick(context, view)
                                            onSetDailyGoalMinutes(presetMin)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (strings.isEnglish) "${presetMin}m" else "$presetMin د",
                                        fontFamily = uiFont,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = if (selected) palette.ctaContent else palette.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Key Metrics Strip (Streak · Total Read · Chapters Done)
            item(key = "stats_metrics_strip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTile(
                        modifier = Modifier.weight(1f),
                        label = strings.streakLabel,
                        value = if (strings.isEnglish) "${analytics.currentStreakDays}d" else "${analytics.currentStreakDays} ي",
                        sub = if (strings.isEnglish) "Best ${analytics.longestStreakDays}d" else "الأطول ${analytics.longestStreakDays}",
                    )
                    val daysSub = if (strings.isEnglish) {
                        if (analytics.totalActiveDays == 1) "1 day" else "${analytics.totalActiveDays} days"
                    } else {
                        when (analytics.totalActiveDays) {
                            1 -> "يوم واحد"
                            2 -> "يومان"
                            else -> "${analytics.totalActiveDays} أيام"
                        }
                    }
                    val booksSub = if (strings.isEnglish) {
                        if (trackedBooksCount == 1) "1 book" else "$trackedBooksCount books"
                    } else {
                        when (trackedBooksCount) {
                            1 -> "كتاب واحد"
                            2 -> "كتابان"
                            else -> "$trackedBooksCount كتب"
                        }
                    }
                    MetricTile(
                        modifier = Modifier.weight(1f),
                        label = strings.totalTimeLabel,
                        value = ReadingAnalyticsEngine.formatDuration(
                            analytics.totalSecondsAllTime,
                            strings.isEnglish,
                        ),
                        sub = daysSub,
                    )
                    MetricTile(
                        modifier = Modifier.weight(1f),
                        label = strings.chaptersDoneLabel,
                        value = "$totalCompletedChapters",
                        sub = booksSub,
                    )
                }
            }

            // 4. Borderless Tonal 7-Day Editorial Bar Chart
            item(key = "stats_7day_chart") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.surfaceSubtle)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.last7DaysLabel,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.inkPrimary,
                        )
                        val weekTotal = analytics.last7Days.sumOf { it.totalSeconds }
                        Text(
                            text = ReadingAnalyticsEngine.formatDuration(weekTotal, strings.isEnglish),
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = palette.inkSecondary,
                        )
                    }

                    WeeklyReadingBarChart(
                        days = analytics.last7Days,
                        goalSeconds = analytics.dailyGoalMinutes * 60,
                        isEnglish = strings.isEnglish,
                    )
                }
            }

            // 5. Time Spent by Book (Cloud Editions + Legacy Local Books)
            item(key = "stats_books_header") {
                Text(
                    text = strings.timeByBookLabel,
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = if (strings.isEnglish) 0.8.sp else 0.sp,
                    color = palette.inkMuted,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
                )
            }

            if (analytics.topBooksByTime.isEmpty()) {
                item(key = "stats_empty_books") {
                    Text(
                        text = strings.noReadingActivityYet,
                        fontFamily = uiFont,
                        fontSize = 13.5.sp,
                        color = palette.inkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 28.dp),
                    )
                }
            } else {
                items(
                    items = analytics.topBooksByTime,
                    key = { "stat_book_${it.bookId}" },
                ) { entry ->
                    val namespacedEditionId = cloudEditionIdFromStatsBookId(entry.bookId)
                    val cloudEdition = namespacedEditionId?.let { cloudEditionById[it] }
                        ?: if (namespacedEditionId == null && bookById[entry.bookId] == null) {
                            cloudEditionById[entry.bookId.toLong()]
                        } else null
                    val cloudFallbackProgress = (namespacedEditionId ?: entry.bookId.toLong())
                        .let { cloudProgressByEdition[it] }
                    val localBook = if (namespacedEditionId == null) bookById[entry.bookId] else null

                    if (cloudEdition == null && cloudFallbackProgress == null && localBook == null) {
                        return@items
                    }

                    val frac = (entry.totalSeconds.toFloat() / maxBookSeconds.toFloat()).coerceIn(0.06f, 1f)
                    val isRtlTitle = when {
                        cloudEdition != null -> isRtlLanguageCode(cloudEdition.language)
                        cloudFallbackProgress != null -> isRtlLanguageCode(cloudFallbackProgress.editionLanguage)
                        else -> !strings.isEnglish
                    }
                    val displayTitle = when {
                        cloudEdition != null -> cloudEdition.title
                        cloudFallbackProgress != null -> cloudFallbackProgress.editionTitle
                        localBook != null -> if (strings.isEnglish) localBook.titleEn else localBook.titleAr
                        else -> ""
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .qafBounceClick(pressedScale = 0.99f) {
                                when {
                                    cloudEdition != null -> onOpenCloudEdition(cloudEdition.editionId)
                                    cloudFallbackProgress != null -> onOpenCloudEdition(cloudFallbackProgress.editionId)
                                    localBook != null -> onOpenBook(localBook.id)
                                }
                            }
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when {
                            cloudEdition != null -> CloudEditionCoverThumbnail(
                                edition = cloudEdition,
                                compact = true,
                                modifier = Modifier.width(36.dp),
                            )
                            localBook != null -> QafBookCoverThumbnail(
                                book = localBook,
                                compact = true,
                                modifier = Modifier.width(36.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = displayTitle,
                                    style = TextStyle(
                                        fontFamily = if (isRtlTitle) UiArabicFontFamily else uiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        color = palette.inkPrimary,
                                        textDirection = if (isRtlTitle) TextDirection.Rtl else TextDirection.Ltr,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = ReadingAnalyticsEngine.formatDuration(
                                        entry.totalSeconds,
                                        strings.isEnglish,
                                    ),
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = palette.inkSecondary,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceSubtle),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .height(3.5.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                )
                            }
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(14.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.background, Color.Transparent),
                    )
                ),
        )
        }
    }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier,
    label: String,
    value: String,
    sub: String,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceSubtle)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            fontFamily = uiFont,
            fontSize = 10.5.sp,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            fontFamily = uiFont,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            color = palette.inkPrimary,
            maxLines = 1,
        )
        Text(
            text = sub,
            fontFamily = uiFont,
            fontSize = 10.5.sp,
            color = palette.inkSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun WeeklyReadingBarChart(
    days: List<DailyReadingStat>,
    goalSeconds: Int,
    isEnglish: Boolean,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    if (days.isEmpty()) return

    val maxSec = max(goalSeconds, days.maxOf { it.totalSeconds }).coerceAtLeast(60)
    val goalRatio = (goalSeconds.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
        ) {
            val barFill = palette.accent
            val barMuted = palette.accent.copy(alpha = 0.42f)
            val trackColor = palette.surface
            val dashColor = palette.audioAccent.copy(alpha = 0.65f)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val goalY = size.height * (1f - goalRatio)
                drawLine(
                    color = dashColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                )

                val slotW = size.width / days.size
                val barW = (slotW * 0.46f).coerceIn(10.dp.toPx(), 24.dp.toPx())
                val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                days.forEachIndexed { idx, stat ->
                    // Match Row's LTR/RTL slot ordering 1:1 so today's bar aligns directly above today's label
                    val visualIdx = if (isRtl) (days.lastIndex - idx) else idx
                    val cx = slotW * visualIdx + slotW / 2f
                    val left = cx - barW / 2f
                    // Quiet background bar track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = radius,
                    )
                    if (stat.totalSeconds > 0) {
                        val frac = (stat.totalSeconds.toFloat() / maxSec.toFloat()).coerceIn(0.06f, 1f)
                        val barH = size.height * frac
                        val metGoal = stat.totalSeconds >= goalSeconds
                        drawRoundRect(
                            color = if (metGoal) palette.audioAccent else barFill,
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = radius,
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEachIndexed { idx, stat ->
                val isToday = idx == days.lastIndex
                Text(
                    text = ReadingAnalyticsEngine.shortWeekday(stat.dayOfWeek, isEnglish),
                    fontFamily = uiFont,
                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 10.5.sp,
                    color = if (isToday) palette.accent else palette.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
