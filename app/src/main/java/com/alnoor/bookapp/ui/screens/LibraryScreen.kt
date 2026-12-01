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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.Bookmark
import com.alnoor.bookapp.domain.model.Highlight
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafSlidingSegmentedControl
import com.alnoor.bookapp.ui.components.QafTagPill
import com.alnoor.bookapp.ui.components.SegmentedItem
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialNaskhFontFamily
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

/**
 * Multi-book Saved (Bookmarks & Highlights) screen:
 * - Spring-animated QafSlidingSegmentedControl for Bookmarks vs Highlights
 * - Groups saved passages cleanly by book with miniature copperplate cover headers
 * - Arabic excerpts strictly render Right-to-Left in Noto Naskh Arabic
 */
@Composable
fun LibraryScreen(
    books: List<BookSummary>,
    bookmarks: List<Bookmark>,
    highlights: List<Highlight>,
    onOpenDrawer: () -> Unit,
    onOpenParagraph: (bookId: Int, chapterId: Int, paragraphId: Int) -> Unit,
    onDeleteBookmark: (paragraphId: Int) -> Unit,
    onDeleteHighlight: (paragraphId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val bookById = remember(books) { books.associateBy { it.id } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedColorFilter by remember { mutableStateOf<HighlightColor?>(null) }

    val filteredHighlights = remember(highlights, selectedColorFilter) {
        if (selectedColorFilter == null) highlights
        else highlights.filter { it.color == selectedColorFilter }
    }

    val groupedBookmarks = remember(bookmarks) {
        bookmarks.groupBy { it.bookId }.entries.toList()
    }
    val groupedHighlights = remember(filteredHighlights) {
        filteredHighlights.groupBy { it.bookId }.entries.toList()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            QafCircleButton(
                icon = BookIcons.QafMenu,
                contentDescription = "Menu",
                size = 38.dp,
                iconSize = 18.dp,
                onClick = onOpenDrawer,
            )

            Text(
                text = strings.saved,
                fontFamily = uiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = palette.inkPrimary,
            )

            Spacer(Modifier.size(38.dp))
        }

        QafSlidingSegmentedControl(
            items = listOf(
                SegmentedItem(0, "${strings.bookmarks} (${bookmarks.size})"),
                SegmentedItem(1, "${strings.highlights} (${highlights.size})"),
            ),
            selected = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        )

        if (selectedTab == 1 && highlights.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ColorFilterPill(
                    label = strings.all,
                    dotColor = null,
                    selected = selectedColorFilter == null,
                    onClick = { selectedColorFilter = null },
                )
                HighlightColor.entries.forEach { hc ->
                    ColorFilterPill(
                        label = strings.colorLabel(hc),
                        dotColor = palette.highlightSwatch(hc),
                        selected = selectedColorFilter == hc,
                        onClick = {
                            selectedColorFilter = if (selectedColorFilter == hc) null else hc
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = palette.divider, thickness = 0.8.dp)

        if (selectedTab == 0) {
            if (bookmarks.isEmpty()) {
                EmptyLibraryMessage(strings.noBookmarks)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 112.dp),
                ) {
                    groupedBookmarks.forEach { (bookId, itemsInBook) ->
                        item(key = "bm_grp_$bookId") {
                            SavedBookGroupHeader(
                                book = bookById[bookId],
                                fallbackTitle = itemsInBook.first().bookTitle,
                                count = itemsInBook.size,
                            )
                        }
                        itemsIndexed(items = itemsInBook, key = { _, bm -> bm.paragraphId }) { idx, bm ->
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .qafBounceClick(pressedScale = 0.99f, onClick = { onOpenParagraph(bm.bookId, bm.chapterId, bm.paragraphId) })
                                        .padding(horizontal = 24.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        QafTagPill(text = bm.chapterTitle, modifier = Modifier.weight(1f, fill = false))
                                        IconButton(
                                            onClick = { onDeleteBookmark(bm.paragraphId) },
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            Icon(
                                                BookIcons.Delete,
                                                contentDescription = strings.delete,
                                                tint = palette.inkMuted,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = bm.excerpt,
                                        style = TextStyle(
                                            fontFamily = EditorialNaskhFontFamily,
                                            fontSize = 15.sp,
                                            lineHeight = 27.sp,
                                            color = palette.inkPrimary,
                                            textDirection = TextDirection.Rtl,
                                            textAlign = TextAlign.Right,
                                        ),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            if (idx < itemsInBook.lastIndex) {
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
        } else {
            if (filteredHighlights.isEmpty()) {
                EmptyLibraryMessage(strings.noHighlights)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 112.dp),
                ) {
                    groupedHighlights.forEach { (bookId, itemsInBook) ->
                        item(key = "hl_grp_$bookId") {
                            SavedBookGroupHeader(
                                book = bookById[bookId],
                                fallbackTitle = itemsInBook.first().bookTitle,
                                count = itemsInBook.size,
                            )
                        }
                        itemsIndexed(items = itemsInBook, key = { _, hl -> hl.paragraphId }) { idx, hl ->
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .qafBounceClick(pressedScale = 0.99f, onClick = { onOpenParagraph(hl.bookId, hl.chapterId, hl.paragraphId) })
                                        .padding(horizontal = 24.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f, fill = false),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.highlightSwatch(hl.color)),
                                            )
                                            QafTagPill(text = hl.chapterTitle)
                                        }
                                        IconButton(
                                            onClick = { onDeleteHighlight(hl.paragraphId) },
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            Icon(
                                                BookIcons.Delete,
                                                contentDescription = strings.delete,
                                                tint = palette.inkMuted,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = hl.excerpt,
                                        style = TextStyle(
                                            fontFamily = EditorialNaskhFontFamily,
                                            fontSize = 15.sp,
                                            lineHeight = 27.sp,
                                            color = palette.inkPrimary,
                                            textDirection = TextDirection.Rtl,
                                            textAlign = TextAlign.Right,
                                        ),
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.highlightFill(hl.color))
                                            .padding(12.dp),
                                    )
                                    if (hl.note.isNotBlank()) {
                                        Text(
                                            text = hl.note,
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 13.sp,
                                                lineHeight = 21.sp,
                                                color = palette.inkSecondary,
                                                textDirection = TextDirection.Content,
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                            if (idx < itemsInBook.lastIndex) {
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

@Composable
private fun SavedBookGroupHeader(
    book: BookSummary?,
    fallbackTitle: String,
    count: Int,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceSubtle)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (book != null) {
            QafBookCoverThumbnail(
                book = book,
                compact = true,
                modifier = Modifier.width(24.dp),
            )
        }
        Text(
            text = when {
                book == null -> fallbackTitle
                strings.isEnglish -> book.titleEn
                else -> book.titleAr
            },
            style = TextStyle(
                fontFamily = if (strings.isEnglish && book != null) uiFont else UiArabicFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = palette.inkPrimary,
                textDirection = if (strings.isEnglish && book != null) TextDirection.Ltr else TextDirection.Rtl,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$count",
            fontFamily = uiFont,
            fontSize = 11.sp,
            color = palette.inkMuted,
        )
    }
}

@Composable
private fun ColorFilterPill(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) palette.ctaContainer else palette.surface)
            .qafBounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Text(
            text = label,
            fontFamily = uiFont,
            fontSize = 12.sp,
            color = if (selected) palette.ctaContent else palette.inkSecondary,
        )
    }
}

@Composable
private fun EmptyLibraryMessage(title: String) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            fontFamily = uiFont,
            fontSize = 14.sp,
            color = palette.inkMuted,
        )
    }
}
