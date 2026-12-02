package com.alnoor.bookapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.ArabicNormalizer
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.SearchHit
import com.alnoor.bookapp.ui.SearchUiState
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafTagPill
import com.alnoor.bookapp.ui.components.buildEditorialParagraphText
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialNaskhFontFamily
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

private val SUGGESTED_TOPICS = listOf(
    "النور الخالد",
    "تلال القلب",
    "الإخلاص",
    "الصبر",
    "التجديد",
    "الحضارة",
    "القدر",
    "القرآن",
)

/**
 * Multi-book Global & Per-Book FTS5 Search Screen:
 * - Matches book titles/subtitles (Arabic + English) instantly as copperplate cover cards
 * - Searches ~1.44M Arabic words across 28 books via diacritic-insensitive SQLite FTS5
 * - Displays miniature copperplate cover badges on passage hits for fast visual scanning
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    books: List<BookSummary>,
    activeBook: BookSummary?,
    searchState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onScopeChange: (Int?) -> Unit,
    onOpenDrawer: () -> Unit,
    onSelectBook: (bookId: Int) -> Unit,
    onSelectHit: (SearchHit) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val focusRequester = remember { FocusRequester() }
    val bookById = remember(books) { books.associateBy { it.id } }

    val matchingBooks = remember(books, searchState.query, searchState.scopeBookId) {
        val raw = searchState.query.trim()
        if (raw.length < 2) emptyList()
        else {
            val normAr = ArabicNormalizer.normalizeForSearch(raw)
            val lowEn = raw.lowercase()
            books.filter { bk ->
                bk.isAvailable &&
                    (searchState.scopeBookId == null || bk.id == searchState.scopeBookId) &&
                    (
                        ArabicNormalizer.normalizeForSearch(bk.titleAr).contains(normAr) ||
                            ArabicNormalizer.normalizeForSearch(bk.subtitleAr).contains(normAr) ||
                            bk.titleEn.lowercase().contains(lowEn) ||
                            bk.descriptionEn.lowercase().contains(lowEn)
                        )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QafCircleButton(
                icon = BookIcons.QafMenu,
                contentDescription = if (strings.isEnglish) "Menu" else "القائمة",
                size = 38.dp,
                iconSize = 18.dp,
                onClick = onOpenDrawer,
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = BookIcons.Search,
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchState.query.isEmpty()) {
                            Text(
                                text = strings.searchPlaceholder,
                                fontFamily = uiFont,
                                fontSize = 14.sp,
                                color = palette.inkMuted,
                            )
                        }
                        BasicTextField(
                            value = searchState.query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = UiArabicFontFamily,
                                fontSize = 14.sp,
                                color = palette.inkPrimary,
                                textDirection = if (searchState.query.isEmpty() && strings.isEnglish) {
                                    TextDirection.Ltr
                                } else {
                                    TextDirection.ContentOrRtl
                                },
                            ),
                            cursorBrush = SolidColor(palette.inkPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    if (searchState.isSearching) {
                        CircularProgressIndicator(
                            color = palette.inkMuted,
                            strokeWidth = 1.6.dp,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(14.dp),
                        )
                    }
                    if (searchState.query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                BookIcons.Close,
                                contentDescription = "Clear",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        // Scope filter pills: All Books vs Active Book
        if (activeBook != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchScopePill(
                    label = strings.allBooks,
                    selected = searchState.scopeBookId == null,
                    onClick = { onScopeChange(null) },
                )
                SearchScopePill(
                    label = if (strings.isEnglish) activeBook.titleEn else activeBook.titleAr,
                    selected = searchState.scopeBookId == activeBook.id,
                    isArabic = !strings.isEnglish,
                    onClick = { onScopeChange(activeBook.id) },
                )
            }
        }

        HorizontalDivider(color = palette.divider, thickness = 0.8.dp)

        if (searchState.query.trim().length < 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (strings.isEnglish) "EXPLORE TOPICS" else "موضوعات مقترحة",
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    letterSpacing = if (strings.isEnglish) 0.8.sp else 0.sp,
                    color = palette.inkMuted,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SUGGESTED_TOPICS.forEach { topic ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.surface)
                                    .qafBounceClick(pressedScale = 0.94f, onClick = { onQueryChange(topic) })
                                    .padding(horizontal = 15.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = topic,
                                    style = TextStyle(
                                        fontFamily = UiArabicFontFamily,
                                        fontSize = 13.sp,
                                        color = palette.inkPrimary,
                                        textDirection = TextDirection.Rtl,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        } else if (!searchState.isSearching && searchState.results.isEmpty() && matchingBooks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.noResults,
                    fontFamily = uiFont,
                    fontSize = 14.sp,
                    color = palette.inkMuted,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp),
            ) {
                // 1. Matching Book Titles Shelf (instant Arabic & English title matches!)
                if (matchingBooks.isNotEmpty()) {
                    item(key = "matching_books_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (strings.isEnglish) "BOOKS (${matchingBooks.size})" else "الكتب المطابقة (${matchingBooks.size})",
                                fontFamily = uiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                letterSpacing = if (strings.isEnglish) 0.8.sp else 0.sp,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(items = matchingBooks, key = { "srch_bk_${it.id}" }) { bk ->
                                    Column(
                                        modifier = Modifier
                                            .width(88.dp)
                                            .qafBounceClick(pressedScale = 0.95f) { onSelectBook(bk.id) },
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        QafBookCoverThumbnail(
                                            book = bk,
                                            compact = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Text(
                                            text = if (strings.isEnglish) bk.titleEn else bk.titleAr,
                                            style = TextStyle(
                                                fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp,
                                                color = palette.inkPrimary,
                                                textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier
                                    .padding(horizontal = 24.dp)
                                    .padding(top = 6.dp),
                                thickness = 0.8.dp,
                                color = palette.divider,
                            )
                        }
                    }
                }

                // 2. Passage Matches Header
                if (searchState.results.isNotEmpty()) {
                    item(key = "passage_results_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.resultsLabel(searchState.results.size),
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = palette.inkSecondary,
                            )
                            if (searchState.lastQueryMs > 0L) {
                                Text(
                                    text = "\u2066${searchState.lastQueryMs} ms\u2069",
                                    fontFamily = uiFont,
                                    fontSize = 11.sp,
                                    color = palette.inkMuted,
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = searchState.results,
                        key = { _, hit -> hit.paragraphId },
                    ) { idx, hit ->
                        SearchHitRow(
                            hit = hit,
                            book = bookById[hit.bookId],
                            onClick = { onSelectHit(hit) },
                        )
                        if (idx < searchState.results.lastIndex) {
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

@Composable
private fun SearchScopePill(
    label: String,
    selected: Boolean,
    isArabic: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) palette.ctaContainer else palette.surface)
            .qafBounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = if (isArabic) UiArabicFontFamily else uiFont,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                fontSize = 12.sp,
                color = if (selected) palette.ctaContent else palette.inkSecondary,
                textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchHitRow(
    hit: SearchHit,
    book: BookSummary?,
    onClick: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val excerptData = remember(hit.text, hit.matchRanges) {
        val firstMatch = hit.matchRanges.firstOrNull()?.first ?: 0
        val windowStart = (firstMatch - 55).coerceAtLeast(0)
        val windowEnd = (windowStart + 220).coerceAtMost(hit.text.length)
        val prefix = if (windowStart > 0) "…" else ""
        val suffix = if (windowEnd < hit.text.length) "…" else ""
        val slice = prefix + hit.text.substring(windowStart, windowEnd) + suffix
        val shift = prefix.length - windowStart
        val adjustedRanges = hit.matchRanges.mapNotNull { r ->
            val s = (r.first + shift).coerceAtLeast(0)
            val e = (r.last + shift).coerceAtMost(slice.lastIndex)
            if (s <= e && s < slice.length) s..e else null
        }
        slice to adjustedRanges
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .qafBounceClick(pressedScale = 0.99f, onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (book != null) {
                QafBookCoverThumbnail(
                    book = book,
                    compact = true,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(30.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = buildEditorialParagraphText(
                        text = excerptData.first,
                        quranColor = palette.quranInk,
                        searchRanges = excerptData.second,
                        searchHighlightBg = palette.highlightGold,
                    ),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QafTagPill(text = hit.bookTitleAr)
                    QafTagPill(text = hit.chapterTitle)
                }
            }
        }
    }
}
