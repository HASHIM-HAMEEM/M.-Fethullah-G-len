package com.alnoor.bookapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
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
import com.alnoor.bookapp.domain.model.CloudBookmark
import com.alnoor.bookapp.domain.model.CloudEdition
import com.alnoor.bookapp.domain.model.CloudHighlight
import com.alnoor.bookapp.domain.model.Highlight
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.isRtlLanguageCode
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.CloudEditionCoverThumbnail
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.QafSlidingSegmentedControl
import com.alnoor.bookapp.ui.components.QafTagPill
import com.alnoor.bookapp.ui.components.SegmentedItem
import com.alnoor.bookapp.ui.components.qafBounceClick
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.EditorialNaskhFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

/**
 * Multi-book Saved (Bookmarks, Highlights & Notes) screen:
 * - Spring-animated QafSlidingSegmentedControl for Bookmarks vs Highlights & Notes
 * - Filter highlights by color OR "With Notes"
 * - Edit note & highlight color directly in-place via bottom sheet, or tap passage to jump to Reader
 * - Enlarged 36dp touch targets for Edit & Delete so row actions never accidentally mis-tap
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    books: List<BookSummary>,
    bookmarks: List<Bookmark>,
    highlights: List<Highlight>,
    cloudEditions: List<CloudEdition>,
    cloudBookmarks: List<CloudBookmark>,
    cloudHighlights: List<CloudHighlight>,
    onOpenDrawer: () -> Unit,
    onOpenParagraph: (bookId: Int, chapterId: Int, paragraphId: Int) -> Unit,
    onOpenCloudPassage: (editionId: Long, sectionId: Long, textPosition: Int) -> Unit,
    onDeleteBookmark: (paragraphId: Int) -> Unit,
    onDeleteCloudBookmark: (textId: Long) -> Unit,
    onDeleteHighlight: (paragraphId: Int) -> Unit,
    onDeleteCloudHighlight: (textId: Long) -> Unit,
    onUpdateHighlight: (Highlight, HighlightColor, String) -> Unit,
    onUpdateCloudHighlight: (CloudHighlight, HighlightColor, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val bookById = remember(books) { books.associateBy { it.id } }
    val editionById = remember(cloudEditions) { cloudEditions.associateBy { it.editionId } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedColorFilter by remember { mutableStateOf<HighlightColor?>(null) }
    var notesOnlyFilter by remember { mutableStateOf(false) }
    var editingHighlight by remember { mutableStateOf<Highlight?>(null) }
    var editingCloudHighlight by remember { mutableStateOf<CloudHighlight?>(null) }

    val totalBookmarks = cloudBookmarks.size + bookmarks.size
    val totalHighlights = cloudHighlights.size + highlights.size
    val hasAnyNotes = remember(highlights, cloudHighlights) {
        cloudHighlights.any { it.note.isNotBlank() } || highlights.any { it.note.isNotBlank() }
    }

    val filteredCloudHighlights = remember(cloudHighlights, selectedColorFilter, notesOnlyFilter) {
        cloudHighlights.filter { hl ->
            (selectedColorFilter == null || hl.color == selectedColorFilter) &&
                (!notesOnlyFilter || hl.note.isNotBlank())
        }
    }
    val filteredHighlights = remember(highlights, selectedColorFilter, notesOnlyFilter) {
        highlights.filter { hl ->
            (selectedColorFilter == null || hl.color == selectedColorFilter) &&
                (!notesOnlyFilter || hl.note.isNotBlank())
        }
    }

    val groupedCloudBookmarks = remember(cloudBookmarks) {
        cloudBookmarks.groupBy { it.editionId }.entries.toList()
    }
    val groupedBookmarks = remember(bookmarks) {
        bookmarks.groupBy { it.bookId }.entries.toList()
    }
    val groupedCloudHighlights = remember(filteredCloudHighlights) {
        filteredCloudHighlights.groupBy { it.editionId }.entries.toList()
    }
    val groupedHighlights = remember(filteredHighlights) {
        filteredHighlights.groupBy { it.bookId }.entries.toList()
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QafCircleButton(
                icon = BookIcons.QafMenu,
                contentDescription = if (strings.isEnglish) "Menu" else "القائمة",
                size = 40.dp,
                iconSize = 19.dp,
                onClick = onOpenDrawer,
            )

            Text(
                text = strings.saved,
                fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else uiFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = palette.inkPrimary,
            )
        }

        // Clean Editorial Underline Tabs (Bookmarks | Highlights)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            listOf(
                0 to "${strings.bookmarks} ($totalBookmarks)",
                1 to "${strings.highlights} ($totalHighlights)",
            ).forEach { (idx, label) ->
                val sel = selectedTab == idx
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { selectedTab = idx },
                        )
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = label,
                        fontFamily = uiFont,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 14.sp,
                        color = if (sel) palette.accent else palette.inkMuted,
                    )
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(if (sel) palette.accent else Color.Transparent),
                    )
                }
            }
        }

        if (selectedTab == 1 && totalHighlights > 0) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "hl_f_all") {
                    ColorFilterPill(
                        label = strings.all,
                        dotColor = null,
                        selected = selectedColorFilter == null && !notesOnlyFilter,
                        onClick = {
                            selectedColorFilter = null
                            notesOnlyFilter = false
                        },
                    )
                }
                if (hasAnyNotes) {
                    item(key = "hl_f_notes") {
                        ColorFilterPill(
                            label = if (strings.isEnglish) "Notes" else "ملاحظات",
                            dotColor = null,
                            selected = notesOnlyFilter,
                            onClick = { notesOnlyFilter = !notesOnlyFilter },
                        )
                    }
                }
                items(HighlightColor.entries.size) { idx ->
                    val hc = HighlightColor.entries[idx]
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

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
        if (selectedTab == 0) {
            if (totalBookmarks == 0) {
                EmptyLibraryMessage(
                    title = strings.noBookmarks,
                    subtitle = if (strings.isEnglish) {
                        "Long-press any paragraph while reading to save a bookmark."
                    } else {
                        "اضغط مطولاً على أي فقرة أثناء القراءة لحفظ إشارة مرجعية."
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 112.dp),
                ) {
                    groupedCloudBookmarks.forEach { (editionId, itemsInEdition) ->
                        val ed = editionById[editionId]
                        item(key = "cbm_grp_$editionId") {
                            SavedCloudBookGroupHeader(
                                edition = ed,
                                fallbackTitle = itemsInEdition.first().editionTitle,
                                language = itemsInEdition.first().editionLanguage,
                                count = itemsInEdition.size,
                            )
                        }
                        itemsIndexed(items = itemsInEdition, key = { _, bm -> "cbm_${bm.textId}" }) { idx, bm ->
                            val isRtl = isRtlLanguageCode(bm.editionLanguage)
                            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .qafBounceClick(pressedScale = 0.99f) {
                                            onOpenCloudPassage(bm.editionId, bm.sectionId, bm.textPosition)
                                        }
                                        .padding(horizontal = 24.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        QafTagPill(
                                            text = bm.sectionTitle.ifBlank {
                                                if (strings.isEnglish) "Chapter ${bm.sectionPosition}" else "الفصل ${bm.sectionPosition}"
                                            },
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        IconButton(
                                            onClick = { onDeleteCloudBookmark(bm.textId) },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(
                                                BookIcons.Delete,
                                                contentDescription = strings.delete,
                                                tint = palette.inkMuted,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = bm.excerpt,
                                        style = TextStyle(
                                            fontFamily = if (isRtl) EditorialNaskhFontFamily else EditorialSerifFontFamily,
                                            fontSize = if (isRtl) 15.sp else 14.sp,
                                            lineHeight = if (isRtl) 27.sp else 22.sp,
                                            color = palette.inkPrimary,
                                            textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr,
                                            textAlign = TextAlign.Start,
                                        ),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            if (idx < itemsInEdition.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    thickness = 0.6.dp,
                                    color = palette.divider,
                                )
                            }
                        }
                    }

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
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(
                                                BookIcons.Delete,
                                                contentDescription = strings.delete,
                                                tint = palette.inkMuted,
                                                modifier = Modifier.size(16.dp),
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
            if (filteredCloudHighlights.isEmpty() && filteredHighlights.isEmpty()) {
                EmptyLibraryMessage(
                    title = strings.noHighlights,
                    subtitle = if (strings.isEnglish) {
                        "Long-press any paragraph while reading to highlight or add a note."
                    } else {
                        "اضغط مطولاً على أي فقرة أثناء القراءة لتظليلها أو إضافة ملاحظة."
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 112.dp),
                ) {
                    groupedCloudHighlights.forEach { (editionId, itemsInEdition) ->
                        val ed = editionById[editionId]
                        item(key = "chl_grp_$editionId") {
                            SavedCloudBookGroupHeader(
                                edition = ed,
                                fallbackTitle = itemsInEdition.first().editionTitle,
                                language = itemsInEdition.first().editionLanguage,
                                count = itemsInEdition.size,
                            )
                        }
                        itemsIndexed(items = itemsInEdition, key = { _, hl -> "chl_${hl.id}" }) { idx, hl ->
                            val isRtl = isRtlLanguageCode(hl.editionLanguage)
                            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .qafBounceClick(pressedScale = 0.99f) {
                                            onOpenCloudPassage(hl.editionId, hl.sectionId, hl.textPosition)
                                        }
                                        .padding(horizontal = 24.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.highlightSwatch(hl.color)),
                                            )
                                            QafTagPill(
                                                text = hl.sectionTitle.ifBlank {
                                                    if (strings.isEnglish) "Chapter ${hl.sectionPosition}" else "الفصل ${hl.sectionPosition}"
                                                },
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(
                                                onClick = { editingCloudHighlight = hl },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    BookIcons.EditPencil,
                                                    contentDescription = if (strings.isEnglish) "Edit note" else "تعديل",
                                                    tint = palette.inkSecondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteCloudHighlight(hl.id) },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    BookIcons.Delete,
                                                    contentDescription = strings.delete,
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = hl.excerpt,
                                        style = TextStyle(
                                            fontFamily = if (isRtl) EditorialNaskhFontFamily else EditorialSerifFontFamily,
                                            fontSize = if (isRtl) 15.sp else 14.sp,
                                            lineHeight = if (isRtl) 27.sp else 22.sp,
                                            color = palette.inkPrimary,
                                            textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr,
                                            textAlign = TextAlign.Start,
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
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Min)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.surfaceSubtle)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.5.dp)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(palette.highlightSwatch(hl.color)),
                                            )
                                            Text(
                                                text = hl.note,
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 13.sp,
                                                    lineHeight = 20.sp,
                                                    color = palette.inkPrimary,
                                                    textDirection = TextDirection.Content,
                                                ),
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                            if (idx < itemsInEdition.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    thickness = 0.6.dp,
                                    color = palette.divider,
                                )
                            }
                        }
                    }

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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            IconButton(
                                                onClick = { editingHighlight = hl },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    BookIcons.EditPencil,
                                                    contentDescription = if (strings.isEnglish) "Edit note" else "تعديل الملاحظة",
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteHighlight(hl.paragraphId) },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    BookIcons.Delete,
                                                    contentDescription = strings.delete,
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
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
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Min)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.surfaceSubtle)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.5.dp)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(palette.highlightSwatch(hl.color)),
                                            )
                                            Text(
                                                text = hl.note,
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 13.sp,
                                                    lineHeight = 20.sp,
                                                    color = palette.inkPrimary,
                                                    textDirection = TextDirection.Content,
                                                ),
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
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

    // Inline Highlight & Note Editor Sheet directly inside Saved
    editingHighlight?.let { target ->
        var editedColor by remember(target.paragraphId) { mutableStateOf(target.color) }
        var editedNote by remember(target.paragraphId) { mutableStateOf(target.note) }

        ModalBottomSheet(
            onDismissRequest = { editingHighlight = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = adaptive.sheetMaxWidth,
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (strings.isEnglish) "Edit Highlight & Note" else "تعديل التظليل والملاحظة",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = palette.inkPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HighlightColor.entries.forEach { hc ->
                            val isSelected = editedColor == hc
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.highlightSwatch(hc).copy(alpha = if (isSelected) 1f else 0.45f))
                                    .qafBounceClick(pressedScale = 0.9f, onClick = { editedColor = hc }),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        BookIcons.Check,
                                        contentDescription = strings.colorLabel(hc),
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = editedNote,
                    onValueChange = { editedNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 13.5.sp,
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
                    maxLines = 5,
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
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(palette.danger.copy(alpha = 0.12f))
                            .qafBounceClick(pressedScale = 0.96f) {
                                onDeleteHighlight(target.paragraphId)
                                editingHighlight = null
                            }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.delete,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.danger,
                            fontSize = 13.5.sp,
                        )
                    }
                    QafPrimaryCapsule(
                        label = strings.save,
                        onClick = {
                            onUpdateHighlight(target, editedColor, editedNote)
                            editingHighlight = null
                        },
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    // Inline Cloud Highlight & Note Editor Sheet directly inside Saved
    editingCloudHighlight?.let { target ->
        var editedColor by remember(target.id) { mutableStateOf(target.color) }
        var editedNote by remember(target.id) { mutableStateOf(target.note) }

        ModalBottomSheet(
            onDismissRequest = { editingCloudHighlight = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = adaptive.sheetMaxWidth,
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (strings.isEnglish) "Edit Highlight & Note" else "تعديل التظليل والملاحظة",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = palette.inkPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HighlightColor.entries.forEach { hc ->
                            val isSelected = editedColor == hc
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.highlightSwatch(hc).copy(alpha = if (isSelected) 1f else 0.45f))
                                    .qafBounceClick(pressedScale = 0.9f, onClick = { editedColor = hc }),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        BookIcons.Check,
                                        contentDescription = strings.colorLabel(hc),
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = editedNote,
                    onValueChange = { editedNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 13.5.sp,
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
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.divider,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary,
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(palette.danger.copy(alpha = 0.12f))
                            .qafBounceClick(pressedScale = 0.96f) {
                                onDeleteCloudHighlight(target.id)
                                editingCloudHighlight = null
                            }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.delete,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.danger,
                            fontSize = 13.5.sp,
                        )
                    }
                    QafPrimaryCapsule(
                        label = strings.save,
                        onClick = {
                            onUpdateCloudHighlight(target, editedColor, editedNote)
                            editingCloudHighlight = null
                        },
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedCloudBookGroupHeader(
    edition: CloudEdition?,
    fallbackTitle: String,
    language: String,
    count: Int,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    val isRtl = isRtlLanguageCode(edition?.language ?: language)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceSubtle)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (edition != null) {
            CloudEditionCoverThumbnail(
                edition = edition,
                compact = true,
                modifier = Modifier.width(24.dp),
            )
        }
        Text(
            text = edition?.title ?: fallbackTitle,
            style = TextStyle(
                fontFamily = if (isRtl) UiArabicFontFamily else uiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = palette.inkPrimary,
                textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr,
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
private fun SavedBookGroupHeader(
    book: BookSummary?,
    fallbackTitle: String,
    count: Int,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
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
private fun EmptyLibraryMessage(
    title: String,
    subtitle: String? = null,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                fontFamily = uiFont,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = palette.inkSecondary,
                textAlign = TextAlign.Center,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontFamily = uiFont,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
