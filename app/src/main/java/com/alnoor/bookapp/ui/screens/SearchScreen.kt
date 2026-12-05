package com.alnoor.bookapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.ArabicNormalizer
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.CloudEdition
import com.alnoor.bookapp.domain.model.CloudSearchHit
import com.alnoor.bookapp.domain.model.SearchHit
import com.alnoor.bookapp.domain.model.isRtlLanguageCode
import com.alnoor.bookapp.domain.model.languageDisplayName
import com.alnoor.bookapp.ui.CloudSearchUiState
import com.alnoor.bookapp.ui.SearchUiState
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.CloudEditionCoverThumbnail
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.buildEditorialParagraphText
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialNaskhFontFamily
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

private val SUGGESTED_TOPICS = listOf(
    "النور الخالد",
    "الإخلاص",
    "تلال القلب",
    "Çağ ve Nesil",
    "tefekkür",
    "القدر",
    "maarif",
    "الصبر",
)

/**
 * Print-Edition Editorial Search:
 * - Bare Menu icon + clean rectilinear 8dp search bar (zero bubble soup)
 * - Matching sharp-cornered Books shelf at top
 * - Full-width flat hairline-separated passage rows (zero floating white cards around every result!)
 *   with miniature book cover, separated language caption, and warm-gold match highlighting.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    books: List<BookSummary>,
    cloudEditions: List<CloudEdition>,
    searchState: SearchUiState,
    cloudSearchState: CloudSearchUiState,
    onQueryChange: (String) -> Unit,
    onCloudQueryChange: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onSelectBook: (bookId: Int) -> Unit,
    onSelectCloudEdition: (CloudEdition) -> Unit,
    onSelectHit: (SearchHit) -> Unit,
    onSelectCloudHit: (CloudSearchHit) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val focusRequester = remember { FocusRequester() }

    val bookById = remember(books) { books.associateBy { it.id } }
    val editionById = remember(cloudEditions) { cloudEditions.associateBy { it.editionId } }

    val useCloudSearch = cloudSearchState.error == null && cloudEditions.isNotEmpty()
    val activeQuery = cloudSearchState.query
    val activeSearching = cloudSearchState.isSearching || searchState.isSearching

    val matchingCloudEditions = remember(cloudEditions, activeQuery) {
        val raw = activeQuery.trim()
        if (raw.length < 2) emptyList()
        else {
            val normAr = ArabicNormalizer.normalizeForSearch(raw)
            val low = raw.lowercase()
            cloudEditions.filter { ed ->
                ArabicNormalizer.normalizeForSearch(ed.title).contains(normAr) ||
                    ed.title.lowercase().contains(low) ||
                    (ed.alternateTitle?.lowercase()?.contains(low) == true) ||
                    ed.bookSlug.lowercase().contains(low)
            }.sortedByDescending { !it.coverUrl.isNullOrBlank() }.take(12)
        }
    }

    val matchingLocalBooks = remember(books, searchState.query) {
        val raw = searchState.query.trim()
        if (raw.length < 2) emptyList()
        else {
            val normAr = ArabicNormalizer.normalizeForSearch(raw)
            val lowEn = raw.lowercase()
            books.filter { bk ->
                bk.isAvailable && (
                    ArabicNormalizer.normalizeForSearch(bk.titleAr).contains(normAr) ||
                        bk.titleEn.lowercase().contains(lowEn)
                    )
            }
        }
    }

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
            .statusBarsPadding(),
    ) {
        // Clean Flat Search Masthead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 20.dp, top = 10.dp, bottom = 12.dp),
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

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceSubtle)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = BookIcons.Search,
                    contentDescription = null,
                    tint = if (activeQuery.isNotEmpty()) palette.accent else palette.inkSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(9.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (activeQuery.isEmpty()) {
                        Text(
                            text = if (strings.isEnglish) "Search books and passages…" else "ابحث في الكتب والنصوص…",
                            fontFamily = uiFont,
                            fontSize = 14.sp,
                            color = palette.inkMuted,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = activeQuery,
                        onValueChange = { q ->
                            onCloudQueryChange(q)
                            onQueryChange(q)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = UiArabicFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.inkPrimary,
                            textDirection = if (activeQuery.isEmpty() && strings.isEnglish) {
                                TextDirection.Ltr
                            } else {
                                TextDirection.ContentOrRtl
                            },
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
                if (activeSearching) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(14.dp),
                    )
                }
                if (activeQuery.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onCloudQueryChange("")
                            onQueryChange("")
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            BookIcons.Close,
                            contentDescription = "Clear",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
        if (activeQuery.trim().length < 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (strings.isEnglish) "Explore topics" else "موضوعات مقترحة",
                    fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = palette.inkPrimary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SUGGESTED_TOPICS.forEach { topic ->
                        val isAr = topic.any { it in '\u0600'..'\u06FF' }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.accentSoft)
                                .qafBounceClick(pressedScale = 0.96f) {
                                    onCloudQueryChange(topic)
                                    onQueryChange(topic)
                                }
                                .padding(horizontal = 15.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = topic,
                                style = TextStyle(
                                    fontFamily = if (isAr) UiArabicFontFamily else uiFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = palette.accent,
                                    textDirection = if (isAr) TextDirection.Rtl else TextDirection.Ltr,
                                ),
                            )
                        }
                    }
                }
            }
        } else if (useCloudSearch) {
            if (!cloudSearchState.isSearching && cloudSearchState.results.isEmpty() && matchingCloudEditions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.noResults,
                        fontFamily = uiFont,
                        fontSize = 14.sp,
                        color = palette.inkSecondary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 112.dp),
                ) {
                    if (matchingCloudEditions.isNotEmpty()) {
                        item(key = "srch_books_shelf") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = if (strings.isEnglish) {
                                        "Books (${matchingCloudEditions.size})"
                                    } else {
                                        "الكتب (${matchingCloudEditions.size})"
                                    },
                                    fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(matchingCloudEditions, key = { "srch_ed_${it.editionId}" }) { ed ->
                                        val isRtlEd = isRtlLanguageCode(ed.language)
                                        Column(
                                            modifier = Modifier
                                                .width(92.dp)
                                                .qafBounceClick(pressedScale = 0.96f) { onSelectCloudEdition(ed) },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            CloudEditionCoverThumbnail(
                                                edition = ed,
                                                compact = false,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            Text(
                                                text = ed.title,
                                                style = TextStyle(
                                                    fontFamily = if (isRtlEd) UiArabicFontFamily else uiFont,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 12.sp,
                                                    lineHeight = 16.sp,
                                                    color = palette.inkPrimary,
                                                    textDirection = if (isRtlEd) TextDirection.Rtl else TextDirection.Ltr,
                                                    textAlign = TextAlign.Center,
                                                ),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = palette.divider, thickness = 0.65.dp)
                        }
                    }

                    if (cloudSearchState.results.isNotEmpty()) {
                        item(key = "srch_passages_hdr") {
                            Text(
                                text = if (strings.isEnglish) {
                                    "Passages (${cloudSearchState.results.size})"
                                } else {
                                    "الفقرات (${cloudSearchState.results.size})"
                                },
                                fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = palette.inkPrimary,
                                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 6.dp),
                            )
                        }

                        itemsIndexed(cloudSearchState.results, key = { _, it -> it.textId }) { idx, hit ->
                            CloudSearchHitRow(
                                hit = hit,
                                edition = editionById[hit.editionId],
                                query = activeQuery,
                                onClick = { onSelectCloudHit(hit) },
                            )
                            if (idx < cloudSearchState.results.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    color = palette.divider.copy(alpha = 0.75f),
                                    thickness = 0.55.dp,
                                )
                            }
                        }
                    }
                }
            }
        } else if (!searchState.isSearching && searchState.results.isEmpty() && matchingLocalBooks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = strings.noResults,
                    fontFamily = uiFont,
                    fontSize = 14.sp,
                    color = palette.inkSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp),
            ) {
                if (matchingLocalBooks.isNotEmpty()) {
                    item(key = "local_books_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Books (${matchingLocalBooks.size})" else "الكتب (${matchingLocalBooks.size})",
                                fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = palette.inkPrimary,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(matchingLocalBooks, key = { "loc_bk_${it.id}" }) { bk ->
                                    Column(
                                        modifier = Modifier
                                            .width(90.dp)
                                            .qafBounceClick(pressedScale = 0.96f) { onSelectBook(bk.id) },
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        QafBookCoverThumbnail(book = bk, compact = false, modifier = Modifier.fillMaxWidth())
                                        Text(
                                            text = if (strings.isEnglish) bk.titleEn else bk.titleAr,
                                            fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = palette.inkPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = palette.divider, thickness = 0.65.dp)
                    }
                }
                itemsIndexed(searchState.results, key = { _, hit -> hit.paragraphId }) { idx, hit ->
                    LocalSearchHitRow(
                        hit = hit,
                        book = bookById[hit.bookId],
                        onClick = { onSelectHit(hit) },
                    )
                    if (idx < searchState.results.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            thickness = 0.55.dp,
                            color = palette.divider,
                        )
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
private fun CloudSearchHitRow(
    hit: CloudSearchHit,
    edition: CloudEdition?,
    query: String,
    onClick: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val isRtlHit = isRtlLanguageCode(hit.language)

    val highlightedExcerpt = remember(hit.text, query, palette.highlightGold) {
        buildHighlightedSnippet(
            text = hit.text,
            query = query,
            highlightBg = palette.highlightGold,
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (isRtlHit) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (edition != null) {
                    CloudEditionCoverThumbnail(
                        edition = edition,
                        compact = true,
                        modifier = Modifier.width(34.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = hit.bookTitle,
                            style = TextStyle(
                                fontFamily = if (isRtlHit) UiArabicFontFamily else EditorialSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.inkPrimary,
                                textDirection = if (isRtlHit) TextDirection.Rtl else TextDirection.Ltr,
                                textAlign = TextAlign.Start,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = languageDisplayName(hit.language, strings.isEnglish),
                            fontFamily = uiFont,
                            fontSize = 11.sp,
                            color = palette.inkMuted,
                        )
                    }
                    val chapterTitle = hit.sectionTitle?.takeIf { it.isNotBlank() }
                        ?: if (strings.isEnglish) "Chapter ${hit.sectionPosition}" else "الفصل ${hit.sectionPosition}"
                    Text(
                        text = chapterTitle,
                        style = TextStyle(
                            fontFamily = if (isRtlHit) UiArabicFontFamily else uiFont,
                            fontSize = 12.sp,
                            color = palette.inkSecondary,
                            textDirection = if (isRtlHit) TextDirection.Rtl else TextDirection.Ltr,
                            textAlign = TextAlign.Start,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Text(
                text = highlightedExcerpt,
                style = TextStyle(
                    fontFamily = if (isRtlHit) EditorialNaskhFontFamily else EditorialSerifFontFamily,
                    fontSize = if (isRtlHit) 15.5.sp else 14.sp,
                    lineHeight = if (isRtlHit) 27.sp else 22.sp,
                    color = palette.inkPrimary,
                    textDirection = if (isRtlHit) TextDirection.Rtl else TextDirection.Ltr,
                    textAlign = TextAlign.Start,
                ),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun buildHighlightedSnippet(
    text: String,
    query: String,
    highlightBg: Color,
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return AnnotatedString(text.take(240))

    val isArabicQuery = cleanQuery.any { it in '\u0600'..'\u06FF' }
    val ranges = mutableListOf<IntRange>()

    if (isArabicQuery) {
        val normQuery = ArabicNormalizer.normalizeForSearch(cleanQuery)
        if (normQuery.isNotEmpty()) {
            val normChars = StringBuilder()
            val indexMap = mutableListOf<Int>()
            var lastWasSpace = true
            for (i in text.indices) {
                val c = text[i]
                if (c.isWhitespace()) {
                    if (!lastWasSpace) {
                        normChars.append(' ')
                        indexMap.add(i)
                        lastWasSpace = true
                    }
                } else {
                    val n = ArabicNormalizer.normalizeForSearch(c.toString())
                    for (ch in n) {
                        normChars.append(ch)
                        indexMap.add(i)
                        lastWasSpace = false
                    }
                }
            }
            val normStr = normChars.toString()
            var start = 0
            while (start < normStr.length) {
                val found = normStr.indexOf(normQuery, start)
                if (found < 0) break
                val origStart = indexMap[found]
                val origEnd = indexMap[(found + normQuery.length - 1).coerceAtMost(indexMap.lastIndex)]
                ranges.add(origStart..origEnd)
                start = found + normQuery.length
            }
        }
    } else {
        val lowText = text.lowercase()
        val lowQuery = cleanQuery.lowercase()
        var start = 0
        while (start < lowText.length) {
            val found = lowText.indexOf(lowQuery, start)
            if (found < 0) break
            ranges.add(found until (found + lowQuery.length))
            start = found + lowQuery.length
        }
    }

    val firstStart = ranges.firstOrNull()?.first ?: 0
    val windowStart = (firstStart - 60).coerceAtLeast(0)
    val windowEnd = (windowStart + 240).coerceAtMost(text.length)
    val prefix = if (windowStart > 0) "…" else ""
    val suffix = if (windowEnd < text.length) "…" else ""
    val slice = prefix + text.substring(windowStart, windowEnd) + suffix
    val shift = prefix.length - windowStart

    return buildAnnotatedString {
        append(slice)
        ranges.forEach { r ->
            val s = (r.first + shift).coerceAtLeast(0)
            val e = (r.last + 1 + shift).coerceAtMost(slice.length)
            if (s < e) {
                addStyle(
                    SpanStyle(
                        background = highlightBg,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    start = s,
                    end = e,
                )
            }
        }
    }
}

@Composable
private fun LocalSearchHitRow(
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
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (book != null) {
                QafBookCoverThumbnail(
                    book = book,
                    compact = true,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(32.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${hit.bookTitleAr} — ${hit.chapterTitle}",
                    style = TextStyle(
                        fontFamily = UiArabicFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = palette.inkSecondary,
                        textDirection = TextDirection.Rtl,
                        textAlign = TextAlign.Right,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = buildEditorialParagraphText(
                        text = excerptData.first,
                        quranColor = palette.quranInk,
                        searchRanges = excerptData.second,
                        searchHighlightBg = palette.highlightGold,
                    ),
                    style = TextStyle(
                        fontFamily = EditorialNaskhFontFamily,
                        fontSize = 15.5.sp,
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
    }
}
