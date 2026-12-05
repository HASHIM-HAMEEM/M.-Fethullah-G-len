package com.alnoor.bookapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.model.BookCategory
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

/**
 * Calm, open Editorial Navigation Drawer:
 * - Zero boxy rectangular footer tiles and zero circular/square boxes wrapped around icons.
 * - Bare floating sculpted iconography with Deep Cypress Emerald & Burnished Brass semantic tinting.
 * - Centered miniature copperplate Reading Now shelf + numbered 01–05 Collections with emerald guide rail.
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
    onOpenAudioArchive: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAuthor: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current

    fun tick() {
        QafHaptics.tick(context, view)
    }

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
        // 1. Open Editorial Masthead (bare Close glyph — zero circular box!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 16.dp, top = 18.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.libraryTitle,
                    fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else LiteraryArabicFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    letterSpacing = if (strings.isEnglish) (-0.3).sp else 0.sp,
                    color = palette.inkPrimary,
                )
                Row(
                    modifier = Modifier
                        .qafBounceClick(pressedScale = 0.96f) {
                            tick()
                            onOpenAuthor()
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = BookIcons.FeatherQuill,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = strings.authorDisplay,
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = palette.accent,
                    )
                    Icon(
                        imageVector = BookIcons.ChevronForward,
                        contentDescription = strings.aboutAuthor,
                        tint = palette.accent.copy(alpha = 0.7f),
                        modifier = Modifier.size(12.dp),
                    )
                }
            }

            QafCircleButton(
                icon = BookIcons.Close,
                contentDescription = "Close",
                size = 36.dp,
                iconSize = 18.dp,
                onClick = {
                    tick()
                    onClose()
                },
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp),
            color = palette.divider,
            thickness = 0.65.dp,
        )

        // 2. Scrollable Shelf & Collections Index
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
        ) {
            if (recentBooks.isNotEmpty()) {
                item(key = "sb_books_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (strings.isEnglish) "Reading now" else "تقرأ الآن",
                            fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = palette.inkSecondary,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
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
                                            tick()
                                            onSelectBook(book.id, false)
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    QafBookCoverThumbnail(
                                        book = book,
                                        progressFraction = frac,
                                        compact = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Text(
                                        text = if (strings.isEnglish) book.titleEn else book.titleAr,
                                        style = TextStyle(
                                            fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 10.5.sp,
                                            lineHeight = 13.5.sp,
                                            color = if (isActive) palette.accent else palette.inkSecondary,
                                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                            textAlign = TextAlign.Center,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height(2.dp)
                                            .clip(CircleShape)
                                            .background(if (isActive) palette.accent else Color.Transparent),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section B: Numbered Collections
            item(key = "sb_collections_header") {
                Text(
                    text = if (strings.isEnglish) "Collections" else "الأقسام",
                    fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = palette.inkSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                )
            }

            categories.forEachIndexed { idx, category ->
                val catBooks = books.filter { it.categoryId == category.id }
                val isExpanded = expandedCategoryId == category.id

                item(key = "sb_cat_${category.id}") {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (isExpanded) 90f else 0f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f),
                        label = "sb_chev_${category.id}",
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .qafBounceClick(pressedScale = 0.99f) {
                                tick()
                                expandedCategoryId = if (isExpanded) -1 else category.id
                            }
                            .padding(horizontal = 24.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "%02d".format(idx + 1),
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = if (isExpanded) palette.accent else palette.audioAccent.copy(alpha = 0.85f),
                            modifier = Modifier.width(20.dp),
                        )
                        Text(
                            text = if (strings.isEnglish) category.titleEn else category.titleAr,
                            style = TextStyle(
                                fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                fontWeight = if (isExpanded) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (isExpanded) palette.accent else palette.inkPrimary,
                                textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${catBooks.size}",
                            fontFamily = uiFont,
                            fontSize = 11.5.sp,
                            color = palette.inkMuted,
                        )
                        Icon(
                            imageVector = BookIcons.ChevronForward,
                            contentDescription = null,
                            tint = if (isExpanded) palette.accent else palette.inkMuted,
                            modifier = Modifier
                                .size(13.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(150)),
                        exit = shrinkVertically(tween(150)) + fadeOut(tween(110)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(start = 33.dp, end = 20.dp, bottom = 10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.35f)),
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
                                            .background(if (isCurrentBook) palette.accentSoft else Color.Transparent)
                                            .qafBounceClick(
                                                enabled = bk.isAvailable,
                                                pressedScale = 0.98f,
                                                onClick = {
                                                    tick()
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
                                                    fontWeight = if (isCurrentBook) FontWeight.SemiBold else FontWeight.Normal,
                                                    fontSize = 12.5.sp,
                                                    color = when {
                                                        isCurrentBook -> palette.accent
                                                        bk.isAvailable -> palette.inkPrimary
                                                        else -> palette.inkMuted
                                                    },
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
                                                    .background(palette.accent),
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

        // 3. Clean Open Editorial Navigation Footer (zero boxy tiles, zero circular/square icon boxes!)
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp),
            color = palette.divider,
            thickness = 0.65.dp,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            SidebarNavRow(
                icon = BookIcons.Headphones,
                iconTint = palette.audioAccent,
                label = if (strings.isEnglish) "Audio Archive" else "الأرشيف الصوتي",
                trailingText = if (strings.isEnglish) "Offline & audio" else "صوتيات",
                onClick = {
                    tick()
                    onOpenAudioArchive()
                },
            )
            SidebarNavRow(
                icon = if (savedCount > 0) BookIcons.BookmarkFilled else BookIcons.BookmarkOutline,
                iconTint = palette.accent,
                label = strings.saved,
                trailingText = if (savedCount > 0) "$savedCount" else null,
                onClick = {
                    tick()
                    onOpenSaved()
                },
            )
            SidebarNavRow(
                icon = BookIcons.BarChart,
                iconTint = palette.accent,
                label = strings.readingInsights,
                trailingText = null,
                onClick = {
                    tick()
                    onOpenStats()
                },
            )
            SidebarNavRow(
                icon = BookIcons.Settings,
                iconTint = palette.inkSecondary,
                label = strings.settings,
                trailingText = null,
                onClick = {
                    tick()
                    onOpenSettings()
                },
            )
        }
    }
}

/**
 * Pure open navigation row with a bare sculpted icon (zero highlight box or circle border).
 */
@Composable
private fun SidebarNavRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    trailingText: String?,
    onClick: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .qafBounceClick(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            fontFamily = uiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                fontFamily = uiFont,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = palette.inkMuted,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = BookIcons.ChevronForward,
            contentDescription = null,
            tint = palette.inkMuted.copy(alpha = 0.65f),
            modifier = Modifier.size(13.dp),
        )
    }
}
