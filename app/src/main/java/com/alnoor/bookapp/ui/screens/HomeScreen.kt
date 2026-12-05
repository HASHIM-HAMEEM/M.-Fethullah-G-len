package com.alnoor.bookapp.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.ReadingAnalyticsEngine
import com.alnoor.bookapp.domain.model.AudiobookPlaylist
import com.alnoor.bookapp.domain.model.BookCategory
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.CloudEdition
import com.alnoor.bookapp.domain.model.CloudReadingProgress
import com.alnoor.bookapp.domain.model.OfflineBookDownloadProgress
import com.alnoor.bookapp.domain.model.PartWithChapters
import com.alnoor.bookapp.domain.model.ReadingAnalyticsSummary
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.domain.model.formatDurationMs
import com.alnoor.bookapp.domain.model.isRtlLanguageCode
import com.alnoor.bookapp.domain.model.languageDisplayName
import com.alnoor.bookapp.ui.CloudCatalogFilter
import com.alnoor.bookapp.ui.CloudCatalogUiState
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.CloudEditionCoverThumbnail
import com.alnoor.bookapp.ui.components.EditorialSecondaryButton
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafHaptics
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

/**
 * Print-Edition Editorial Library Home:
 * - Quiet bare-icon masthead with literary Serif / Amiri author display heading
 * - Crisp editorial underline tab strip (All | Audio | العربية | Türkçe | Global) — zero bordered pills
 * - Compact swipeable Featured Book Spread keeping shelves visible above the fold
 * - Authentic sharp-cornered printed hardcover shelves (`All`) & true 3-column Book Grid (filtered tabs)
 * - Dedicated quiet Audio-Only row strictly for audio works without book text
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
    cloudCatalog: CloudCatalogUiState,
    cloudProgressByEdition: Map<Long, CloudReadingProgress>,
    offlineDownloadedEditionIds: Set<Long>,
    offlineDownloadProgress: Map<Long, OfflineBookDownloadProgress>,
    standalonePlaylists: List<AudiobookPlaylist>,
    onOpenDrawer: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAuthor: () -> Unit,
    onSelectCloudFilter: (CloudCatalogFilter) -> Unit,
    onRetryCatalog: () -> Unit,
    onOpenCloudEdition: (edition: CloudEdition, openToc: Boolean, autoPlay: Boolean) -> Unit,
    onResumeCloudProgress: (CloudReadingProgress) -> Unit,
    onDownloadEditionOffline: (editionId: Long) -> Unit,
    onOpenStandaloneAudio: (AudiobookPlaylist) -> Unit,
    onContinueReading: () -> Unit,
    onSelectBook: (bookId: Int, openIndex: Boolean) -> Unit,
    onOpenIndex: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current

    var inspectedEdition by remember { mutableStateOf<CloudEdition?>(null) }
    var inspectedLocalBook by remember { mutableStateOf<BookSummary?>(null) }

    val allCloud = cloudCatalog.allItems
    val showUnifiedCatalog = allCloud.isNotEmpty() || cloudCatalog.isLoading
    val cloudEditionById = remember(allCloud) { allCloud.associateBy { it.editionId } }
    val latestCloudProgress = remember(cloudProgressByEdition) {
        cloudProgressByEdition.values
            .filter { it.updatedAt > 0L }
            .maxByOrNull { it.updatedAt }
    }

    val featuredEditions = remember(allCloud) {
        if (allCloud.isEmpty()) emptyList()
        else {
            val prioritySlugs = listOf(
                "cag-ve-nesil-1",
                "turuq_al_irshad",
                "kzt-2",
                "al_noor_al_khalid",
                "sonsuz-nur-1",
                "emerald_hills_1",
            )
            val picked = mutableListOf<CloudEdition>()
            prioritySlugs.forEach { slug ->
                allCloud.firstOrNull { it.bookSlug == slug && it !in picked }?.let { picked.add(it) }
            }
            if (picked.size < 6) {
                allCloud.filter { it !in picked && !it.coverUrl.isNullOrBlank() }
                    .take(6 - picked.size)
                    .forEach { picked.add(it) }
            }
            if (picked.isEmpty()) allCloud.take(6) else picked
        }
    }

    val audioShelf = remember(allCloud) {
        allCloud
            .filter { it.linkedAudioCount > 0 }
            .sortedWith(
                compareByDescending<CloudEdition> { !it.coverUrl.isNullOrBlank() }
                    .thenByDescending { it.linkedAudioCount }
            )
    }
    val arabicShelf = remember(allCloud) {
        allCloud
            .filter { it.language.equals("ar", ignoreCase = true) }
            .sortedWith(
                compareByDescending<CloudEdition> { !it.coverUrl.isNullOrBlank() }
                    .thenByDescending { it.linkedAudioCount }
                    .thenBy { it.editionId }
            )
    }
    val turkishShelf = remember(allCloud) {
        allCloud
            .filter { it.language.equals("tr", ignoreCase = true) }
            .sortedWith(
                compareByDescending<CloudEdition> { !it.coverUrl.isNullOrBlank() }
                    .thenByDescending { it.linkedAudioCount }
                    .thenBy { it.editionId }
            )
    }
    val globalShelf = remember(allCloud) {
        allCloud
            .filter { !it.language.equals("ar", ignoreCase = true) && !it.language.equals("tr", ignoreCase = true) }
            .sortedBy { it.editionId }
    }

    val filteredSorted = remember(cloudCatalog.items) {
        cloudCatalog.items.sortedWith(
            compareByDescending<CloudEdition> { !it.coverUrl.isNullOrBlank() }
                .thenByDescending { it.linkedAudioCount }
                .thenBy { it.editionId }
        )
    }
    val filteredRows = remember(filteredSorted, adaptive.bookGridColumns) {
        filteredSorted.chunked(adaptive.bookGridColumns)
    }

    val localShelves = remember(categories, books) {
        categories.mapNotNull { cat ->
            val catBooks = books.filter { it.categoryId == cat.id }
                .sortedWith(compareByDescending<BookSummary> { it.isAvailable }.thenBy { it.sortOrder })
            if (catBooks.isEmpty()) null else cat to catBooks
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = adaptive.maxCatalogWidth)
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp),
    ) {
        // 1. Quiet Literary Masthead (bare menu icon, subtle reading goal readout, Serif/Amiri display title)
        item(key = "home_masthead") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 6.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QafCircleButton(
                        icon = BookIcons.QafMenu,
                        contentDescription = if (strings.isEnglish) "Menu" else "القائمة",
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = {
                            QafHaptics.tick(context, view)
                            onOpenDrawer()
                        },
                    )

                    // Quiet bare reading progress readout (zero bordered pill!)
                    Row(
                        modifier = Modifier
                            .qafBounceClick(pressedScale = 0.95f) {
                                QafHaptics.tick(context, view)
                                onOpenStats()
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        val ringTrack = palette.divider
                        val ringArc = if (analytics.goalReachedToday) palette.audioAccent else palette.accent
                        val goalFrac = analytics.dailyGoalProgress.coerceIn(0f, 1f)
                        Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 2.dp.toPx()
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
                        }
                        val todayFmt = ReadingAnalyticsEngine.formatDuration(analytics.todaySeconds, strings.isEnglish)
                        val goalFmt = if (strings.isEnglish) "${analytics.dailyGoalMinutes}m" else "${analytics.dailyGoalMinutes} د"
                        Text(
                            text = "$todayFmt / $goalFmt",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = palette.inkSecondary,
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.authorDisplay,
                        fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else LiteraryArabicFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (strings.isEnglish) 27.sp else 28.sp,
                        letterSpacing = if (strings.isEnglish) (-0.4).sp else 0.sp,
                        color = palette.inkPrimary,
                        modifier = Modifier.qafBounceClick(pressedScale = 0.99f) {
                            QafHaptics.tick(context, view)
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
                            color = palette.inkSecondary,
                        )
                        Text(
                            text = strings.biographyShort,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.accent,
                            modifier = Modifier
                                .qafBounceClick(pressedScale = 0.95f) {
                                    QafHaptics.tick(context, view)
                                    onOpenAuthor()
                                }
                                .padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }

        if (showUnifiedCatalog) {
            // 2. Clean Editorial Underline Filter Strip (zero pill bubbles!)
            item(key = "home_underline_tabs") {
                val tabs = listOf(
                    CloudCatalogFilter.ALL to (if (strings.isEnglish) "All" else "الكل"),
                    CloudCatalogFilter.WITH_AUDIO to (if (strings.isEnglish) "Audio" else "صوتية"),
                    CloudCatalogFilter.ARABIC to "العربية",
                    CloudCatalogFilter.TURKISH to "Türkçe",
                    CloudCatalogFilter.OTHER to (if (strings.isEnglish) "Global" else "عالمية"),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        items(tabs, key = { it.first.name }) { (filter, label) ->
                            val selected = cloudCatalog.filter == filter
                            val tabTint = if (filter == CloudCatalogFilter.WITH_AUDIO) palette.audioAccent else palette.accent
                            Column(
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            QafHaptics.tick(context, view)
                                            onSelectCloudFilter(filter)
                                        },
                                    )
                                    .padding(top = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = if (label == "العربية") UiArabicFontFamily else uiFont,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                    color = if (selected) tabTint else palette.inkMuted,
                                )
                                Box(
                                    modifier = Modifier
                                        .width(26.dp)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) tabTint else Color.Transparent),
                                )
                            }
                        }
                    }
                }
            }

            if (cloudCatalog.isLoading && allCloud.isEmpty()) {
                item(key = "catalog_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 72.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = palette.inkPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            } else if (cloudCatalog.filter == CloudCatalogFilter.ALL) {
                // 2b + 3. Responsive Hero: side-by-side on large tablets, stacked gracefully on phones
                if (adaptive.useTwoPaneLayout && latestCloudProgress != null && featuredEditions.isNotEmpty()) {
                    item(key = "home_tablet_hero_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = adaptive.horizontalPadding, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ContinueReadingCard(
                                progress = latestCloudProgress,
                                edition = cloudEditionById[latestCloudProgress.editionId],
                                onResume = { onResumeCloudProgress(latestCloudProgress) },
                                horizontalOuterPadding = 0.dp,
                                modifier = Modifier.weight(0.42f),
                            )
                            FeaturedEditorialSpread(
                                editions = featuredEditions,
                                onRead = { ed -> onOpenCloudEdition(ed, false, false) },
                                onChapters = { ed -> onOpenCloudEdition(ed, true, false) },
                                onListen = { ed -> onOpenCloudEdition(ed, false, true) },
                                horizontalOuterPadding = 0.dp,
                                modifier = Modifier.weight(0.58f),
                            )
                        }
                    }
                } else {
                    if (latestCloudProgress != null) {
                        item(key = "home_continue_reading") {
                            ContinueReadingCard(
                                progress = latestCloudProgress,
                                edition = cloudEditionById[latestCloudProgress.editionId],
                                onResume = { onResumeCloudProgress(latestCloudProgress) },
                                horizontalOuterPadding = adaptive.horizontalPadding,
                            )
                        }
                    }

                    if (featuredEditions.isNotEmpty()) {
                        item(key = "home_featured_spread") {
                            FeaturedEditorialSpread(
                                editions = featuredEditions,
                                onRead = { ed -> onOpenCloudEdition(ed, false, false) },
                                onChapters = { ed -> onOpenCloudEdition(ed, true, false) },
                                onListen = { ed -> onOpenCloudEdition(ed, false, true) },
                                horizontalOuterPadding = adaptive.horizontalPadding,
                            )
                        }
                    }
                }

                // 4. Clean Curated Book Shelves (authentic sharp hardcovers, zero stickers, See all -> 3-col grid!)
                if (audioShelf.isNotEmpty()) {
                    item(key = "shelf_audio") {
                        EditorialBookShelf(
                            title = if (strings.isEnglish) "Read & Listen" else "اقرأ واستمع",
                            editions = audioShelf,
                            onSeeAll = { onSelectCloudFilter(CloudCatalogFilter.WITH_AUDIO) },
                            onEditionClick = { inspectedEdition = it },
                        )
                    }
                }
                if (arabicShelf.isNotEmpty()) {
                    item(key = "shelf_arabic") {
                        EditorialBookShelf(
                            title = if (strings.isEnglish) "Arabic Works" else "المؤلفات العربية",
                            editions = arabicShelf,
                            onSeeAll = { onSelectCloudFilter(CloudCatalogFilter.ARABIC) },
                            onEditionClick = { inspectedEdition = it },
                        )
                    }
                }
                if (turkishShelf.isNotEmpty()) {
                    item(key = "shelf_turkish") {
                        EditorialBookShelf(
                            title = if (strings.isEnglish) "Turkish Works" else "المؤلفات التركية",
                            editions = turkishShelf,
                            onSeeAll = { onSelectCloudFilter(CloudCatalogFilter.TURKISH) },
                            onEditionClick = { inspectedEdition = it },
                        )
                    }
                }
                if (globalShelf.isNotEmpty()) {
                    item(key = "shelf_global") {
                        EditorialBookShelf(
                            title = if (strings.isEnglish) "Global Editions" else "إصدارات عالمية",
                            editions = globalShelf,
                            onSeeAll = { onSelectCloudFilter(CloudCatalogFilter.OTHER) },
                            onEditionClick = { inspectedEdition = it },
                        )
                    }
                }
                if (standalonePlaylists.isNotEmpty()) {
                    item(key = "shelf_audio_only") {
                        StandaloneAudioSection(
                            playlists = standalonePlaylists,
                            onSelectPlaylist = onOpenStandaloneAudio,
                        )
                    }
                }
            } else {
                // Adaptive Multi-Column Editorial Book Grid (3 phones -> 4 foldables -> 5-6 tablets)
                item(key = "grid_top_spacer") {
                    Spacer(Modifier.height(20.dp))
                }
                items(
                    items = filteredRows,
                    key = { row -> "grid_row_${row.first().editionId}" },
                ) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = adaptive.sectionGutter)
                            .padding(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(adaptive.bookGridSpacing),
                    ) {
                        rowItems.forEach { edition ->
                            EditorialBookGridCell(
                                edition = edition,
                                onClick = { inspectedEdition = edition },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(adaptive.bookGridColumns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (cloudCatalog.error != null) {
            item(key = "catalog_error") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = cloudCatalog.error,
                        fontFamily = uiFont,
                        fontSize = 13.5.sp,
                        color = palette.inkSecondary,
                    )
                    QafPrimaryCapsule(
                        label = if (strings.isEnglish) "Retry" else "إعادة المحاولة",
                        onClick = onRetryCatalog,
                        height = 44.dp,
                    )
                }
            }
        } else {
            // Bundled fallback shelves if offline before first cache fill
            items(items = localShelves, key = { (cat, _) -> "local_shelf_${cat.id}" }) { (category, catBooks) ->
                LocalFallbackShelf(
                    title = if (strings.isEnglish) category.titleEn else category.titleAr,
                    books = catBooks,
                    progressByBook = progressByBook,
                    onBookClick = { inspectedLocalBook = it },
                )
            }
        }
    }

    // Whisper-soft top atmospheric status-bar fade so scrolling books dissolve gracefully
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .statusBarsPadding()
            .height(18.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.background, Color.Transparent),
                )
            ),
    )
    }

    // Refined Editorial Monograph Inspector Sheet
    inspectedEdition?.let { target ->
        val isRtlBook = isRtlLanguageCode(target.language)
        ModalBottomSheet(
            onDismissRequest = { inspectedEdition = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = adaptive.sheetMaxWidth,
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isRtlBook) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        CloudEditionCoverThumbnail(
                            edition = target,
                            compact = false,
                            modifier = Modifier.width(92.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = target.title,
                                style = TextStyle(
                                    fontFamily = if (isRtlBook) LiteraryArabicFontFamily else EditorialSerifFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    lineHeight = 25.sp,
                                    color = palette.inkPrimary,
                                    textDirection = if (isRtlBook) TextDirection.Rtl else TextDirection.Ltr,
                                    textAlign = TextAlign.Start,
                                ),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = target.authorName.ifBlank { strings.authorDisplay },
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                color = palette.inkSecondary,
                            )
                            Spacer(Modifier.height(2.dp))
                            val langName = languageDisplayName(target.language, strings.isEnglish)
                            val chText = if (target.sectionCount > 0) {
                                if (strings.isEnglish) "${target.sectionCount} chapters" else "${target.sectionCount} فصلاً"
                            } else null
                            Text(
                                text = listOfNotNull(langName, chText).joinToString(", "),
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    color = palette.inkMuted,
                                    textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                ),
                            )
                            if (target.linkedAudioCount > 0) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = BookIcons.Headphones,
                                        contentDescription = null,
                                        tint = palette.audioAccent,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (strings.isEnglish) {
                                            "Audio available (${target.linkedAudioCount})"
                                        } else {
                                            "متوفر بالصوت (${target.linkedAudioCount})"
                                        },
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            color = palette.audioAccent,
                                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                val existingProgress = cloudProgressByEdition[target.editionId]
                val dlProgress = offlineDownloadProgress[target.editionId]
                val isDownloadingOffline = dlProgress?.isDownloading == true
                val isSavedOffline = target.editionId in offlineDownloadedEditionIds || dlProgress?.isComplete == true

                HorizontalDivider(color = palette.divider, thickness = 0.65.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QafPrimaryCapsule(
                        label = if (existingProgress != null) {
                            strings.continueReading
                        } else {
                            if (strings.isEnglish) "Read" else "قراءة"
                        },
                        onClick = {
                            inspectedEdition = null
                            onOpenCloudEdition(target, false, false)
                        },
                        height = 46.dp,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialSecondaryButton(
                        label = strings.openChapters,
                        onClick = {
                            inspectedEdition = null
                            onOpenCloudEdition(target, true, false)
                        },
                        height = 46.dp,
                    )
                    if (target.linkedAudioCount > 0) {
                        EditorialSecondaryButton(
                            label = if (strings.isEnglish) "Listen" else "استمع",
                            leadingIcon = BookIcons.Headphones,
                            onClick = {
                                inspectedEdition = null
                                onOpenCloudEdition(target, false, true)
                            },
                            height = 46.dp,
                            audioStyle = true,
                        )
                    }
                }

                // Intentional One-Tap Offline Book Download Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSavedOffline) palette.accentSoft else palette.surfaceSubtle)
                        .qafBounceClick(pressedScale = 0.98f) {
                            if (!isDownloadingOffline) {
                                QafHaptics.tick(context, view)
                                onDownloadEditionOffline(target.editionId)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isDownloadingOffline) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (isSavedOffline) BookIcons.Check else BookIcons.Download,
                            contentDescription = null,
                            tint = if (isSavedOffline) palette.accent else palette.inkSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = when {
                                isDownloadingOffline && (dlProgress?.totalChapters ?: 0) > 0 ->
                                    if (strings.isEnglish) {
                                        "Downloading offline (${dlProgress!!.downloadedChapters}/${dlProgress.totalChapters})…"
                                    } else {
                                        "جاري الحفظ دون إنترنت (${dlProgress!!.downloadedChapters}/${dlProgress.totalChapters})…"
                                    }
                                isDownloadingOffline ->
                                    if (strings.isEnglish) "Downloading book offline…" else "جاري حفظ الكتاب…"
                                isSavedOffline ->
                                    if (strings.isEnglish) "Available offline" else "متاح للقراءة دون إنترنت"
                                else ->
                                    if (strings.isEnglish) "Download full book for offline reading" else "حفظ الكتاب كاملاً للقراءة دون إنترنت"
                            },
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isSavedOffline) palette.accent else palette.inkPrimary,
                        )
                        if (isDownloadingOffline && (dlProgress?.totalChapters ?: 0) > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(palette.divider),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(dlProgress!!.fraction)
                                        .height(3.dp)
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

    inspectedLocalBook?.let { target ->
        val bProg = progressByBook[target.id]
        val hasStartedBook = (bProg?.updatedAt ?: 0L) > 0L
        ModalBottomSheet(
            onDismissRequest = { inspectedLocalBook = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = adaptive.sheetMaxWidth,
            containerColor = palette.surfaceElevated,
            contentColor = palette.inkPrimary,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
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
                    verticalAlignment = Alignment.Top,
                ) {
                    QafBookCoverThumbnail(book = target, compact = false, modifier = Modifier.width(86.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = if (strings.isEnglish) target.titleEn else target.titleAr,
                            fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else LiteraryArabicFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.inkPrimary,
                        )
                        Text(
                            text = strings.bookStatsLabel(target.totalParts, target.totalChapters, target.totalReadingMinutes),
                            fontFamily = uiFont,
                            fontSize = 12.5.sp,
                            color = palette.inkSecondary,
                        )
                    }
                }
                HorizontalDivider(color = palette.divider, thickness = 0.65.dp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QafPrimaryCapsule(
                        label = if (hasStartedBook) strings.continueReading else strings.startReading,
                        onClick = {
                            inspectedLocalBook = null
                            onSelectBook(target.id, false)
                        },
                        height = 46.dp,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialSecondaryButton(
                        label = strings.openChapters,
                        onClick = {
                            inspectedLocalBook = null
                            onSelectBook(target.id, true)
                        },
                        height = 46.dp,
                    )
                }
            }
        }
    }
}

/**
 * Compact Editorial Featured Book Spread:
 * Pairs a real sharp-cornered printed hardcover on the left with Serif/Literary title, calm metadata,
 * and rectilinear Read / Chapters / Listen actions on the right — leaving full book shelves immediately visible below!
 */
@Composable
private fun ContinueReadingCard(
    progress: CloudReadingProgress,
    edition: CloudEdition?,
    onResume: () -> Unit,
    horizontalOuterPadding: androidx.compose.ui.unit.Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val isRtlBook = isRtlLanguageCode(edition?.language ?: progress.editionLanguage)
    val pct = (progress.overallProgressFraction * 100f).toInt().coerceIn(0, 100)
    val coverEdition = edition ?: CloudEdition(
        editionId = progress.editionId,
        bookSlug = "",
        title = progress.editionTitle,
        alternateTitle = null,
        authorName = strings.authorDisplay,
        language = progress.editionLanguage,
        kind = "book",
        volume = null,
        publicationMonth = null,
        isbn = null,
        sourceUrl = null,
        sectionCount = progress.totalSections,
        textCount = 0,
        linkedAudioCount = 0,
        coverUrl = progress.coverUrl,
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtlBook) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalOuterPadding)
                .padding(top = 6.dp, bottom = 4.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(palette.surfaceSubtle)
                .qafBounceClick(pressedScale = 0.985f, onClick = onResume)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CloudEditionCoverThumbnail(
                edition = coverEdition,
                compact = true,
                modifier = Modifier.width(46.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (strings.isEnglish) "Continue reading" else "متابعة القراءة",
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = palette.accent,
                )
                Text(
                    text = edition?.title ?: progress.editionTitle,
                    style = TextStyle(
                        fontFamily = if (isRtlBook) LiteraryArabicFontFamily else EditorialSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = palette.inkPrimary,
                        textDirection = if (isRtlBook) TextDirection.Rtl else TextDirection.Ltr,
                        textAlign = TextAlign.Start,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = progress.sectionTitle.ifBlank {
                        if (strings.isEnglish) "Chapter ${progress.sectionPosition}" else "الفصل ${progress.sectionPosition}"
                    },
                    style = TextStyle(
                        fontFamily = if (isRtlBook) UiArabicFontFamily else uiFont,
                        fontSize = 12.sp,
                        color = palette.inkSecondary,
                        textDirection = if (isRtlBook) TextDirection.Rtl else TextDirection.Ltr,
                        textAlign = TextAlign.Start,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(palette.divider),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.overallProgressFraction.coerceAtLeast(0.03f))
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                    }
                    Text(
                        text = "$pct%",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = palette.inkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedEditorialSpread(
    editions: List<CloudEdition>,
    onRead: (CloudEdition) -> Unit,
    onChapters: (CloudEdition) -> Unit,
    onListen: (CloudEdition) -> Unit,
    horizontalOuterPadding: androidx.compose.ui.unit.Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { editions.size })

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalOuterPadding, vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surfaceSubtle),
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val ed = editions[page]
            val isRtlBook = isRtlLanguageCode(ed.language)

            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtlBook) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CloudEditionCoverThumbnail(
                        edition = ed,
                        heroMode = true,
                        modifier = Modifier
                            .width(adaptive.featuredCoverWidth)
                            .qafBounceClick(pressedScale = 0.97f) { onRead(ed) },
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = ed.title,
                            style = TextStyle(
                                fontFamily = if (isRtlBook) LiteraryArabicFontFamily else EditorialSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                color = palette.inkPrimary,
                                textDirection = if (isRtlBook) TextDirection.Rtl else TextDirection.Ltr,
                                textAlign = TextAlign.Start,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        val detailLine = buildList {
                            add(languageDisplayName(ed.language, strings.isEnglish))
                            if (ed.sectionCount > 0) {
                                add(
                                    if (strings.isEnglish) "${ed.sectionCount} chapters"
                                    else "${ed.sectionCount} فصلاً"
                                )
                            }
                        }.joinToString(", ")

                        Text(
                            text = detailLine,
                            fontFamily = uiFont,
                            fontSize = 12.5.sp,
                            color = palette.inkSecondary,
                            maxLines = 1,
                        )

                        if (ed.linkedAudioCount > 0) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = BookIcons.Headphones,
                                    contentDescription = null,
                                    tint = palette.audioAccent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (strings.isEnglish) "Audio edition" else "نسخة صوتية",
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = palette.audioAccent,
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            QafPrimaryCapsule(
                                label = if (strings.isEnglish) "Read" else "قراءة",
                                onClick = { onRead(ed) },
                                height = 38.dp,
                            )
                            EditorialSecondaryButton(
                                label = strings.openChapters,
                                onClick = { onChapters(ed) },
                                height = 38.dp,
                            )
                            if (ed.linkedAudioCount > 0) {
                                QafCircleButton(
                                    icon = BookIcons.Headphones,
                                    contentDescription = if (strings.isEnglish) "Listen" else "استمع",
                                    size = 38.dp,
                                    iconSize = 17.dp,
                                    audioTinted = true,
                                    onClick = { onListen(ed) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subtle architectural hairline progress indicator for featured spread
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(editions.size) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .width(if (active) 22.dp else 6.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(if (active) palette.accent else palette.divider),
                )
            }
        }
    }
}

@Composable
private fun EditorialBookShelf(
    title: String,
    editions: List<CloudEdition>,
    onSeeAll: () -> Unit,
    onEditionClick: (CloudEdition) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = adaptive.sectionGutter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = palette.inkPrimary,
            )
            Text(
                text = if (strings.isEnglish) "See all (${editions.size})" else "الكل (${editions.size})",
                fontFamily = uiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = palette.accent,
                modifier = Modifier
                    .qafBounceClick(pressedScale = 0.95f, onClick = onSeeAll)
                    .padding(vertical = 2.dp),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = adaptive.sectionGutter),
            horizontalArrangement = Arrangement.spacedBy(adaptive.bookGridSpacing),
        ) {
            items(items = editions, key = { "shelf_${title}_${it.editionId}" }) { ed ->
                EditorialBookGridCell(
                    edition = ed,
                    onClick = { onEditionClick(ed) },
                    modifier = Modifier.width(adaptive.shelfCoverWidth),
                )
            }
        }
    }
}

@Composable
private fun EditorialBookGridCell(
    edition: CloudEdition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val isRtlBook = isRtlLanguageCode(edition.language)

    Column(
        modifier = modifier.qafBounceClick(pressedScale = 0.97f, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CloudEditionCoverThumbnail(
            edition = edition,
            compact = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = edition.title,
                style = TextStyle(
                    fontFamily = if (isRtlBook) UiArabicFontFamily else uiFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 16.5.sp,
                    color = palette.inkPrimary,
                    textDirection = if (isRtlBook) TextDirection.Rtl else TextDirection.Ltr,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (edition.linkedAudioCount > 0) {
                    Icon(
                        imageVector = BookIcons.Headphones,
                        contentDescription = null,
                        tint = palette.audioAccent,
                        modifier = Modifier.size(11.dp),
                    )
                }
                if (edition.sectionCount > 0) {
                    Text(
                        text = if (strings.isEnglish) "${edition.sectionCount} ch." else "${edition.sectionCount} ف",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 11.sp,
                            color = palette.inkMuted,
                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun StandaloneAudioSection(
    playlists: List<AudiobookPlaylist>,
    onSelectPlaylist: (AudiobookPlaylist) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp),
    ) {
        Text(
            text = if (strings.isEnglish) "Audio-Only Works" else "أعمال صوتية مستقلة",
            fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = palette.inkPrimary,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 10.dp),
        )
        playlists.forEach { pl ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .qafBounceClick(pressedScale = 0.99f) { onSelectPlaylist(pl) }
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = BookIcons.Headphones,
                    contentDescription = null,
                    tint = palette.audioAccent,
                    modifier = Modifier.size(21.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = pl.collectionTitle,
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = palette.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOfNotNull(
                        pl.language?.let { languageDisplayName(it, strings.isEnglish) },
                        if (strings.isEnglish) "${pl.trackCount} recordings" else "${pl.trackCount} تسجيلات",
                        pl.totalDurationMs.takeIf { it > 0L }?.let { formatDurationMs(it) },
                    ).joinToString(", ")
                    Text(
                        text = meta,
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        color = palette.inkSecondary,
                    )
                }
                Icon(
                    imageVector = BookIcons.ChevronForward,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LocalFallbackShelf(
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
        Text(
            text = title,
            fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else UiArabicFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = palette.inkPrimary,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(items = books, key = { "loc_${it.id}" }) { book ->
                val bProg = progressByBook[book.id]
                val frac = if (book.isAvailable && bProg != null && book.totalChapters > 0) {
                    val done = bProg.completedChapterIds.size
                    val partial = if (bProg.chapterId in bProg.completedChapterIds) 0f else bProg.chapterProgressFraction
                    ((done + partial) / book.totalChapters.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Column(
                    modifier = Modifier
                        .width(108.dp)
                        .qafBounceClick(pressedScale = 0.97f) { onBookClick(book) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    QafBookCoverThumbnail(book = book, progressFraction = frac, modifier = Modifier.fillMaxWidth())
                    Text(
                        text = if (strings.isEnglish) book.titleEn else book.titleAr,
                        style = TextStyle(
                            fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = palette.inkPrimary,
                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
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
}
