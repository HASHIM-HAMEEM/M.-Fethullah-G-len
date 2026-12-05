package com.alnoor.bookapp.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.ArabicNormalizer
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.PartWithChapters
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

/**
 * Editorial Book Overview & Fast Chapter Index:
 * - Copperplate book cover header with description, reading progress, and instant Continue/Start CTA
 * - Diacritic-insensitive inline chapter filter (essential for 170–210 chapter volumes)
 * - Part filter pills (auto-hidden on single-part books) and crisp 24dp-aligned RTL chapter rows
 */
@Composable
fun IndexScreen(
    book: BookSummary,
    partsWithChapters: List<PartWithChapters>,
    progress: ReadingProgress,
    onBack: () -> Unit,
    onOpenChapter: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    var selectedPartId by remember(book.id) { mutableStateOf<Int?>(null) }
    var chapterFilter by remember(book.id) { mutableStateOf("") }

    val hasStarted = progress.updatedAt > 0L
    val allChapters = remember(partsWithChapters) { partsWithChapters.flatMap { it.chapters } }
    val targetContinueChapterId = remember(allChapters, progress.chapterId, hasStarted) {
        if (hasStarted && allChapters.any { it.id == progress.chapterId }) progress.chapterId
        else allChapters.firstOrNull()?.id ?: 1
    }
    val progressFrac = remember(progress, book.totalChapters) {
        if (book.totalChapters <= 0) 0f
        else {
            val done = progress.completedChapterIds.size
            val partial = if (progress.chapterId in progress.completedChapterIds) 0f else progress.chapterProgressFraction
            ((done + partial) / book.totalChapters.toFloat()).coerceIn(0f, 1f)
        }
    }

    val normalizedFilter = remember(chapterFilter) { ArabicNormalizer.normalizeForSearch(chapterFilter).trim() }

    val visibleParts = remember(partsWithChapters, selectedPartId, normalizedFilter) {
        val base = if (selectedPartId == null) partsWithChapters
        else partsWithChapters.filter { it.part.id == selectedPartId }

        if (normalizedFilter.isEmpty()) base
        else base.mapNotNull { pwc ->
            val matched = pwc.chapters.filter { ch ->
                ArabicNormalizer.normalizeForSearch(ch.title).contains(normalizedFilter) ||
                    ch.sortOrder.toString().contains(normalizedFilter)
            }
            if (matched.isEmpty()) null else pwc.copy(chapters = matched)
        }
    }

    Box(
        modifier = modifier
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
        // 1. Minimal Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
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
                text = strings.chapters,
                fontFamily = uiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = palette.inkPrimary,
            )

            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    BookIcons.Search,
                    contentDescription = strings.searchPlaceholder,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            // 2. Editorial Copperplate Book Overview Header
            item(key = "book_overview_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 8.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        QafBookCoverThumbnail(
                            book = book,
                            progressFraction = progressFrac,
                            modifier = Modifier.width(96.dp),
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (strings.isEnglish) book.titleEn else book.titleAr,
                                style = TextStyle(
                                    fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    lineHeight = 25.sp,
                                    color = palette.inkPrimary,
                                    textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (strings.isEnglish) {
                                Text(
                                    text = book.titleAr,
                                    style = TextStyle(
                                        fontFamily = UiArabicFontFamily,
                                        fontSize = 13.sp,
                                        color = palette.inkSecondary,
                                        textDirection = TextDirection.Rtl,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Text(
                                text = strings.bookStatsLabel(
                                    book.totalParts,
                                    book.totalChapters,
                                    book.totalReadingMinutes,
                                ),
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                color = palette.inkMuted,
                            )

                            if (progressFrac > 0.005f) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(palette.surface),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progressFrac)
                                                .height(3.dp)
                                                .clip(CircleShape)
                                                .background(palette.inkPrimary),
                                        )
                                    }
                                    Text(
                                        text = "${(progressFrac * 100).toInt()}%",
                                        fontFamily = uiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.5.sp,
                                        color = palette.inkSecondary,
                                    )
                                }
                            }

                            Spacer(Modifier.height(2.dp))
                            QafPrimaryCapsule(
                                label = if (hasStarted) strings.continueReading else strings.startReading,
                                onClick = { onOpenChapter(targetContinueChapterId) },
                                height = 40.dp,
                            )
                        }
                    }

                    val desc = if (strings.isEnglish) book.descriptionEn else book.descriptionAr
                    if (desc.isNotBlank()) {
                        Text(
                            text = desc,
                            style = TextStyle(
                                fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = palette.inkSecondary,
                                textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                            ),
                        )
                    }

                    // 3. Inline Chapter Filter (shown when a book has 10+ chapters)
                    if (allChapters.size >= 10) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(palette.surface)
                                .padding(horizontal = 14.dp),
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
                                if (chapterFilter.isEmpty()) {
                                    Text(
                                        text = if (strings.isEnglish) "Filter ${allChapters.size} chapters…" else "تصفية الفصول (${allChapters.size})…",
                                        fontFamily = uiFont,
                                        fontSize = 13.sp,
                                        color = palette.inkMuted,
                                    )
                                }
                                BasicTextField(
                                    value = chapterFilter,
                                    onValueChange = { chapterFilter = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = UiArabicFontFamily,
                                        fontSize = 13.5.sp,
                                        color = palette.inkPrimary,
                                        textDirection = if (chapterFilter.isEmpty() && strings.isEnglish) {
                                            TextDirection.Ltr
                                        } else {
                                            TextDirection.ContentOrRtl
                                        },
                                    ),
                                    cursorBrush = SolidColor(palette.inkPrimary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (chapterFilter.isNotEmpty()) {
                                IconButton(
                                    onClick = { chapterFilter = "" },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = BookIcons.Close,
                                        contentDescription = "Clear",
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Part Filter Pills (only when the book actually has multiple parts)
            if (partsWithChapters.size > 1) {
                item(key = "part_filter_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "filter_all") {
                            QafFilterPill(
                                label = strings.all,
                                fontFamily = uiFont,
                                isArabicText = !strings.isEnglish,
                                selected = selectedPartId == null,
                                onClick = { selectedPartId = null },
                            )
                        }
                        items(items = partsWithChapters, key = { "chip_${it.part.id}" }) { pwc ->
                            QafFilterPill(
                                label = pwc.part.label,
                                fontFamily = UiArabicFontFamily,
                                isArabicText = true,
                                selected = selectedPartId == pwc.part.id,
                                onClick = {
                                    selectedPartId = if (selectedPartId == pwc.part.id) null else pwc.part.id
                                },
                            )
                        }
                    }
                }
            }

            item(key = "toc_top_divider") {
                HorizontalDivider(
                    modifier = Modifier.padding(top = 6.dp),
                    color = palette.divider,
                    thickness = 0.8.dp,
                )
            }

            if (visibleParts.isEmpty()) {
                item(key = "no_chapters_match") {
                    Text(
                        text = if (strings.isEnglish) "No matching chapters" else "لا توجد فصول مطابقة",
                        fontFamily = uiFont,
                        fontSize = 13.5.sp,
                        color = palette.inkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                    )
                }
            } else {
                visibleParts.forEach { pwc ->
                    if (partsWithChapters.size > 1) {
                        item(key = "sec_hdr_${pwc.part.id}") {
                            Text(
                                text = pwc.part.title,
                                style = TextStyle(
                                    fontFamily = UiArabicFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = palette.inkMuted,
                                    textDirection = TextDirection.Rtl,
                                    textAlign = TextAlign.Right,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .padding(top = 20.dp, bottom = 6.dp),
                            )
                        }
                    }

                    items(items = pwc.chapters, key = { "idx_ch_${it.id}" }) { ch ->
                        val isCurrent = hasStarted && ch.id == progress.chapterId
                        val isDone = ch.id in progress.completedChapterIds
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isCurrent) palette.surfaceSubtle else Color.Transparent)
                                        .qafBounceClick(pressedScale = 0.99f, onClick = { onOpenChapter(ch.id) })
                                        .padding(horizontal = 24.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${ch.sortOrder}",
                                        fontFamily = uiFont,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 12.sp,
                                        color = if (isCurrent) palette.inkPrimary else palette.inkMuted,
                                        modifier = Modifier.width(30.dp),
                                    )
                                    Text(
                                        text = ch.title,
                                        style = TextStyle(
                                            fontFamily = UiArabicFontFamily,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 15.sp,
                                            lineHeight = 23.sp,
                                            color = palette.inkPrimary,
                                            textDirection = TextDirection.Rtl,
                                            textAlign = TextAlign.Start,
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    if (isDone && !isCurrent) {
                                        Icon(
                                            BookIcons.Check,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(13.dp),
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
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    thickness = 0.6.dp,
                                    color = palette.divider,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun QafFilterPill(
    label: String,
    fontFamily: FontFamily,
    isArabicText: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) palette.ctaContainer else palette.surface)
            .qafBounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = fontFamily,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                fontSize = 12.sp,
                color = if (selected) palette.ctaContent else palette.inkPrimary,
                textDirection = if (isArabicText) TextDirection.Rtl else TextDirection.Ltr,
            ),
        )
    }
}
