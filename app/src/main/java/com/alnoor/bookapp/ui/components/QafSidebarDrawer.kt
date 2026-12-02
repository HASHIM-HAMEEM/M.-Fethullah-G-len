package com.alnoor.bookapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.alnoor.bookapp.domain.model.BookCategory
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.ReaderTheme
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

/**
 * Architectural Monochrome Sidebar Drawer matching the 3D Coverflow Gallery:
 * - Strict 24dp alignment grid with zero zig-zag LTR/RTL misalignment
 * - Sculptural miniature book cover showcase for offline-ready books (scales cleanly from 1 to 33+ books)
 * - Numbered 01–05 Collections with crisp vertical guide rails & smooth spring accordions
 * - Minimal compact icon footer (Saved, Search, Settings) — zero heavy stacked bars
 */
@Composable
fun QafSidebarDrawerContent(
    categories: List<BookCategory>,
    books: List<BookSummary>,
    activeBook: BookSummary,
    progressByBook: Map<Int, ReadingProgress>,
    savedCount: Int,
    onClose: () -> Unit,
    onSelectBook: (bookId: Int, openIndex: Boolean) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAuthor: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val haptic = LocalHapticFeedback.current

    val recentBooks = remember(books, activeBook.id, progressByBook) {
        val ready = books.filter { it.isAvailable }
        val ordered = mutableListOf<BookSummary>()
        ready.firstOrNull { it.id == activeBook.id }?.let { ordered.add(it) }
        ready.filter { it.id != activeBook.id }
            .sortedWith(
                compareByDescending<BookSummary> { progressByBook[it.id]?.updatedAt ?: 0L }
                    .thenBy { it.sortOrder }
            )
            .take(5)
            .forEach { ordered.add(it) }
        ordered
    }
    var expandedCategoryId by remember(activeBook.categoryId) { mutableIntStateOf(activeBook.categoryId) }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .background(palette.surfaceElevated)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // 1. Editorial Drawer Masthead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 20.dp, top = 18.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.libraryTitle,
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    letterSpacing = if (strings.isEnglish) (-0.5).sp else 0.sp,
                    color = palette.inkPrimary,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .qafBounceClick(pressedScale = 0.95f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenAuthor()
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.authorDisplay,
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        color = palette.inkSecondary,
                    )
                    Icon(
                        imageVector = BookIcons.ChevronForward,
                        contentDescription = strings.aboutAuthor,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.surface)
                    .qafBounceClick(pressedScale = 0.90f, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = BookIcons.Close,
                    contentDescription = "Close",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        // 2. Scrollable Multi-Book Content
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            // Section A: Sculptural Offline Books Showcase (1 book = sleek feature card; 2+ books = horizontal mini-cover shelf!)
            item(key = "sb_books_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (strings.isEnglish) "READING NOW" else "تقرأ الآن",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = if (strings.isEnglish) 0.9.sp else 0.sp,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )

                    if (recentBooks.size == 1) {
                        val book = recentBooks.first()
                        val bProg = progressByBook[book.id]
                        val frac = if (bProg != null && book.totalChapters > 0) {
                            val done = bProg.completedChapterIds.size
                            val partial = if (bProg.chapterId in bProg.completedChapterIds) 0f else bProg.chapterProgressFraction
                            ((done + partial) / book.totalChapters.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        SidebarActiveBookFeature(
                            book = book,
                            progressFraction = frac,
                            onRead = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectBook(book.id, false)
                            },
                            onChapters = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectBook(book.id, true)
                            },
                        )
                    } else {
                        // Focused horizontal recent & active copperplate cover shelf (up to 6 books)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(items = recentBooks, key = { "sb_mini_${it.id}" }) { book ->
                                val bProg = progressByBook[book.id]
                                val frac = if (bProg != null && book.totalChapters > 0) {
                                    val done = bProg.completedChapterIds.size
                                    val partial = if (bProg.chapterId in bProg.completedChapterIds) 0f else bProg.chapterProgressFraction
                                    ((done + partial) / book.totalChapters.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                val isActive = book.id == activeBook.id

                                Column(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .qafBounceClick(pressedScale = 0.94f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectBook(book.id, false)
                                        },
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isActive) {
                                                    Modifier
                                                        .border(1.5.dp, palette.inkPrimary, RoundedCornerShape(9.dp))
                                                        .padding(2.dp)
                                                } else Modifier
                                            ),
                                    ) {
                                        QafBookCoverThumbnail(
                                            book = book,
                                            progressFraction = frac,
                                            compact = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    Text(
                                        text = if (strings.isEnglish) book.titleEn else book.titleAr,
                                        style = TextStyle(
                                            fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 11.sp,
                                            color = if (isActive) palette.inkPrimary else palette.inkSecondary,
                                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "sb_collections_header") {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    color = palette.divider,
                    thickness = 0.8.dp,
                )
                Text(
                    text = if (strings.isEnglish) "COLLECTIONS" else "المجموعات",
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = if (strings.isEnglish) 0.9.sp else 0.sp,
                    color = palette.inkMuted,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .padding(top = 18.dp, bottom = 8.dp),
                )
            }

            // Section B: Architectural Numbered Collections (01–05) with vertical guide rails
            items(items = categories, key = { "sb_cat_${it.id}" }) { cat ->
                val catBooks = remember(books, cat.id) {
                    books.filter { it.categoryId == cat.id }
                        .sortedWith(compareByDescending<BookSummary> { it.isAvailable }.thenBy { it.sortOrder })
                }
                val isExpanded = expandedCategoryId == cat.id
                val chevronRot by animateFloatAsState(
                    targetValue = if (isExpanded) 90f else 0f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                    label = "cat_chev",
                )
                val rowBg by animateColorAsState(
                    targetValue = if (isExpanded) palette.surfaceSubtle else Color.Transparent,
                    animationSpec = tween(180),
                    label = "cat_bg",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(rowBg)
                            .qafBounceClick(pressedScale = 0.98f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandedCategoryId = if (isExpanded) -1 else cat.id
                            }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "\u20660${cat.sortOrder}\u2069",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = if (isExpanded) palette.inkPrimary else palette.inkMuted,
                            modifier = Modifier.width(24.dp),
                        )
                        Text(
                            text = if (strings.isEnglish) cat.titleEn else cat.titleAr,
                            fontFamily = uiFont,
                            fontWeight = if (isExpanded) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${catBooks.size}",
                            fontFamily = uiFont,
                            fontSize = 11.sp,
                            color = palette.inkMuted,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = BookIcons.ChevronForward,
                            contentDescription = null,
                            tint = if (isExpanded) palette.inkPrimary else palette.inkMuted,
                            modifier = Modifier
                                .size(13.dp)
                                .graphicsLayer { rotationZ = chevronRot },
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(spring(dampingRatio = 0.82f, stiffness = 420f)) + fadeIn(tween(160)),
                        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(tween(120)),
                    ) {
                        // Indented book list with crisp architectural vertical guide line (ZERO zig-zag!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(start = 20.dp, end = 6.dp, top = 4.dp, bottom = 10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(palette.cardBorder),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                catBooks.forEach { bk ->
                                    val isCurrentBook = bk.id == activeBook.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCurrentBook) palette.surface else Color.Transparent)
                                            .qafBounceClick(
                                                enabled = bk.isAvailable,
                                                pressedScale = 0.98f,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelectBook(bk.id, false)
                                                },
                                            )
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        QafBookCoverThumbnail(
                                            book = bk,
                                            compact = true,
                                            modifier = Modifier.width(24.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (strings.isEnglish) bk.titleEn else bk.titleAr,
                                                style = TextStyle(
                                                    fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                                    fontWeight = if (isCurrentBook || bk.isAvailable) FontWeight.SemiBold else FontWeight.Normal,
                                                    fontSize = 12.5.sp,
                                                    color = if (bk.isAvailable) palette.inkPrimary else palette.inkMuted,
                                                    textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                                    textAlign = if (strings.isEnglish) TextAlign.Start else TextAlign.Right,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (bk.isAvailable) {
                                                Text(
                                                    text = if (strings.isEnglish) "${bk.totalChapters} ch." else "${bk.totalChapters} فصلاً",
                                                    fontFamily = uiFont,
                                                    fontSize = 10.sp,
                                                    color = palette.inkMuted,
                                                )
                                            }
                                        }
                                        if (isCurrentBook) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.inkPrimary),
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

        // 3. Balanced Edge-to-Edge Compact Action Footer (zero wasted space, no language/theme pill!)
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            color = palette.divider,
            thickness = 0.8.dp,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SidebarFooterPill(
                modifier = Modifier.weight(1f),
                icon = if (savedCount > 0) BookIcons.BookmarkFilled else BookIcons.BookmarkOutline,
                label = strings.saved,
                contentDescription = strings.saved,
                showDot = savedCount > 0,
                filled = false,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenSaved()
                },
            )

            SidebarFooterPill(
                modifier = Modifier.weight(1f),
                icon = BookIcons.BarChart,
                label = if (strings.isEnglish) "Insights" else "الإحصائيات",
                contentDescription = strings.readingInsights,
                showDot = false,
                filled = false,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenStats()
                },
            )

            SidebarFooterPill(
                modifier = Modifier.weight(1f),
                icon = BookIcons.Settings,
                label = strings.settings,
                contentDescription = strings.settings,
                showDot = false,
                filled = true,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenSettings()
                },
            )
        }
    }
}

@Composable
private fun SidebarFooterPill(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    showDot: Boolean,
    filled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    val tint = if (filled) palette.ctaContent else palette.inkPrimary

    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (filled) palette.ctaContainer else palette.surface)
            .qafBounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
                if (showDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.inkPrimary),
                    )
                }
            }
            Text(
                text = label,
                fontFamily = uiFont,
                fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 10.5.sp,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Clean, zero-zigzag sculptural Active Book tile for the Sidebar.
 */
@Composable
private fun SidebarActiveBookFeature(
    book: BookSummary,
    progressFraction: Float,
    onRead: () -> Unit,
    onChapters: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceSubtle)
            .border(0.8.dp, palette.cardBorder, RoundedCornerShape(16.dp))
            .qafBounceClick(pressedScale = 0.98f, onClick = onRead)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QafBookCoverThumbnail(
            book = book,
            progressFraction = progressFraction,
            compact = true,
            modifier = Modifier.width(50.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Unified alignment matching active UI language (zero zig-zag!)
            Text(
                text = if (strings.isEnglish) book.titleEn else book.titleAr,
                style = TextStyle(
                    fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = palette.inkPrimary,
                    textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = "${book.totalChapters} ${strings.chapters} · ${(progressFraction * 100).toInt()}%",
                fontFamily = uiFont,
                fontSize = 11.sp,
                color = palette.inkMuted,
            )

            Spacer(Modifier.height(2.dp))

            // Clean hairline progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(palette.surface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0.02f, 1f))
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(palette.inkPrimary),
                )
            }

            Spacer(Modifier.height(4.dp))

            // Compact inline Chapters text link
            Text(
                text = if (strings.isEnglish) "Browse chapters ›" else "تصفح الفصول ‹",
                fontFamily = uiFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = palette.inkSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .qafBounceClick(pressedScale = 0.92f, onClick = onChapters)
                    .padding(vertical = 2.dp),
            )
        }
    }
}
