package com.alnoor.bookapp

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.ui.AppDestination
import com.alnoor.bookapp.ui.BookViewModel
import com.alnoor.bookapp.ui.CloudLibraryViewModel
import com.alnoor.bookapp.ui.components.QafFloatingPillDock
import com.alnoor.bookapp.ui.components.QafSidebarDrawerContent
import com.alnoor.bookapp.ui.screens.AppearanceScreen
import com.alnoor.bookapp.ui.screens.AuthorBiographyScreen
import com.alnoor.bookapp.ui.screens.CloudReaderScreen
import com.alnoor.bookapp.ui.screens.EditorialBrandSplashOverlay
import com.alnoor.bookapp.ui.screens.FirstTimeLandingScreen
import com.alnoor.bookapp.ui.screens.HomeScreen
import com.alnoor.bookapp.ui.screens.IndexScreen
import com.alnoor.bookapp.ui.screens.LibraryScreen
import com.alnoor.bookapp.ui.screens.ReaderScreen
import com.alnoor.bookapp.ui.screens.ReadingStatsScreen
import com.alnoor.bookapp.ui.screens.RecordingsScreen
import com.alnoor.bookapp.ui.screens.SearchScreen
import com.alnoor.bookapp.ui.screens.StudioMiniPlayerBar
import com.alnoor.bookapp.ui.theme.AlNoorTheme
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.paletteFor
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as AlNoorApplication).container

        setContent {
            val viewModel: BookViewModel = viewModel(
                factory = BookViewModel.Factory(
                    repository = container.repository,
                    settingsStore = container.settingsStore,
                )
            )
            val cloudViewModel: CloudLibraryViewModel = viewModel(
                factory = CloudLibraryViewModel.Factory(
                    cloudLibrary = container.cloudLibrary,
                    cloudUserRepository = container.cloudUserRepository,
                    offlineRecordingLibrary = container.offlineRecordingLibrary,
                    studioPlayer = container.studioAudioPlayer,
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val bookStreams by viewModel.bookStreams.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
            val highlights by viewModel.highlights.collectAsStateWithLifecycle()
            val progressByBook by viewModel.progressByBook.collectAsStateWithLifecycle()
            val readingAnalytics by viewModel.readingAnalytics.collectAsStateWithLifecycle()

            val cloudCatalog by cloudViewModel.catalogState.collectAsStateWithLifecycle()
            val cloudReader by cloudViewModel.readerState.collectAsStateWithLifecycle()
            val cloudBookmarks by cloudViewModel.cloudBookmarks.collectAsStateWithLifecycle()
            val cloudHighlights by cloudViewModel.cloudHighlights.collectAsStateWithLifecycle()
            val cloudProgressByEdition by cloudViewModel.cloudProgressByEdition.collectAsStateWithLifecycle()
            val offlineDownloadedEditionIds by cloudViewModel.offlineDownloadedEditionIds.collectAsStateWithLifecycle()
            val offlineDownloadProgress by cloudViewModel.offlineDownloadProgress.collectAsStateWithLifecycle()
            val recordingsState by cloudViewModel.recordingsState.collectAsStateWithLifecycle()
            val offlineRecordings by cloudViewModel.offlineRecordings.collectAsStateWithLifecycle()
            val studioPlayback by cloudViewModel.playbackState.collectAsStateWithLifecycle()
            val cloudSearch by cloudViewModel.cloudSearchState.collectAsStateWithLifecycle()

            val isDark = paletteFor(settings.theme).isDark
            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }

            val keepAwake = settings.keepScreenOn &&
                (uiState.destination == AppDestination.READER || uiState.destination == AppDestination.CLOUD_READER)
            DisposableEffect(keepAwake) {
                if (keepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            AlNoorTheme(
                readerTheme = settings.theme,
                language = settings.language,
            ) {
                val palette = LocalEditorialPalette.current
                val adaptive = LocalAdaptiveLayout.current
                val activeBook = uiState.activeBook
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                var showReturningSplash by rememberSaveable { mutableStateOf(settings.hasCompletedOnboarding) }
                var replayingLanding by rememberSaveable { mutableStateOf(false) }
                val showLandingOverlay = !settings.hasCompletedOnboarding || replayingLanding

                BackHandler(enabled = replayingLanding || drawerState.isOpen || uiState.destination != AppDestination.HOME) {
                    when {
                        replayingLanding -> replayingLanding = false
                        drawerState.isOpen -> scope.launch { drawerState.close() }
                        else -> viewModel.navigateBack()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                if (!uiState.isReady || activeBook == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = palette.inkPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                } else {
                    val activeProgress = progressByBook[activeBook.id] ?: ReadingProgress(bookId = activeBook.id)
                    val savedCount = cloudBookmarks.size + cloudHighlights.size + bookmarks.size + highlights.size

                    val isDockTab = uiState.destination == AppDestination.HOME ||
                        uiState.destination == AppDestination.SAVED ||
                        uiState.destination == AppDestination.SEARCH

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        gesturesEnabled = isDockTab,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerContainerColor = palette.surfaceElevated,
                                drawerContentColor = palette.inkPrimary,
                                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                                modifier = Modifier.width(adaptive.drawerWidth),
                            ) {
                                QafSidebarDrawerContent(
                                    categories = uiState.categories,
                                    books = uiState.books,
                                    activeBook = activeBook,
                                    progressByBook = progressByBook,
                                    savedCount = savedCount,
                                    onClose = { scope.launch { drawerState.close() } },
                                    onSelectBook = { bid, openIdx ->
                                        scope.launch { drawerState.close() }
                                        viewModel.selectBook(bookId = bid, openReader = !openIdx, openIndex = openIdx)
                                    },
                                    onOpenSaved = {
                                        scope.launch { drawerState.close() }
                                        viewModel.navigateTo(AppDestination.SAVED)
                                    },
                                    onOpenAudioArchive = {
                                        scope.launch { drawerState.close() }
                                        cloudViewModel.focusAudioArchiveCollection(null)
                                        viewModel.navigateTo(AppDestination.RECORDINGS)
                                    },
                                    onOpenStats = {
                                        scope.launch { drawerState.close() }
                                        viewModel.navigateTo(AppDestination.STATS)
                                    },
                                    onOpenAuthor = {
                                        scope.launch { drawerState.close() }
                                        viewModel.navigateTo(AppDestination.AUTHOR)
                                    },
                                    onOpenSettings = {
                                        scope.launch { drawerState.close() }
                                        viewModel.navigateTo(AppDestination.SETTINGS)
                                    },
                                )
                            }
                        },
                    ) {
                        val focusManager = LocalFocusManager.current
                        var lastDockTab by remember { mutableStateOf(AppDestination.HOME) }
                        var visitedSaved by remember { mutableStateOf(false) }
                        var visitedSearch by remember { mutableStateOf(false) }

                        LaunchedEffect(uiState.destination) {
                            when (uiState.destination) {
                                AppDestination.HOME -> {
                                    lastDockTab = AppDestination.HOME
                                    focusManager.clearFocus(force = true)
                                }
                                AppDestination.SAVED -> {
                                    lastDockTab = AppDestination.SAVED
                                    visitedSaved = true
                                    focusManager.clearFocus(force = true)
                                }
                                AppDestination.SEARCH -> {
                                    lastDockTab = AppDestination.SEARCH
                                    visitedSearch = true
                                }
                                else -> focusManager.clearFocus(force = true)
                            }
                        }

                        val homeAlpha = animateFloatAsState(
                            targetValue = if (lastDockTab == AppDestination.HOME) 1f else 0f,
                            animationSpec = tween(120, easing = FastOutSlowInEasing),
                            label = "dock_home_alpha",
                        )
                        val savedAlpha = animateFloatAsState(
                            targetValue = if (lastDockTab == AppDestination.SAVED) 1f else 0f,
                            animationSpec = tween(120, easing = FastOutSlowInEasing),
                            label = "dock_saved_alpha",
                        )
                        val searchAlpha = animateFloatAsState(
                            targetValue = if (lastDockTab == AppDestination.SEARCH) 1f else 0f,
                            animationSpec = tween(120, easing = FastOutSlowInEasing),
                            label = "dock_search_alpha",
                        )

                        Box(modifier = Modifier.fillMaxSize()) {
                            // Persistent Zero-Teardown Dock Tab Host:
                            // Keeps Home, Saved, and Search mounted once visited so 120Hz pill scrubbing
                            // never destroys or rebuilds LazyColumns/covers mid-gesture!
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .semantics { if (!isDockTab) invisibleToUser() },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(if (lastDockTab == AppDestination.HOME) 1f else 0f)
                                        .graphicsLayer { alpha = homeAlpha.value }
                                        .semantics { if (lastDockTab != AppDestination.HOME) invisibleToUser() },
                                ) {
                                    HomeScreen(
                                        categories = uiState.categories,
                                        books = uiState.books,
                                        activeBook = activeBook,
                                        activeBookParts = uiState.partsWithChapters,
                                        progressByBook = progressByBook,
                                        analytics = readingAnalytics,
                                        cloudCatalog = cloudCatalog,
                                        cloudProgressByEdition = cloudProgressByEdition,
                                        offlineDownloadedEditionIds = offlineDownloadedEditionIds,
                                        offlineDownloadProgress = offlineDownloadProgress,
                                        standalonePlaylists = recordingsState.standalonePlaylists,
                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                        onOpenStats = { viewModel.navigateTo(AppDestination.STATS) },
                                        onOpenAuthor = { viewModel.navigateTo(AppDestination.AUTHOR) },
                                        onSelectCloudFilter = cloudViewModel::setCatalogFilter,
                                        onRetryCatalog = { cloudViewModel.loadCatalog(reset = true) },
                                        onOpenCloudEdition = { edition, openToc, autoPlay ->
                                            cloudViewModel.openCloudEdition(
                                                editionId = edition.editionId,
                                                openTocOnLoad = openToc,
                                                autoPlayAudio = autoPlay,
                                                isEnglish = settings.language == com.alnoor.bookapp.domain.model.AppLanguage.ENGLISH,
                                            )
                                            viewModel.navigateTo(AppDestination.CLOUD_READER)
                                        },
                                        onResumeCloudProgress = { prog ->
                                            cloudViewModel.openCloudEdition(
                                                editionId = prog.editionId,
                                                initialSectionId = prog.sectionId,
                                                targetTextPosition = prog.textPosition.takeIf { it > 1 },
                                                isEnglish = settings.language == com.alnoor.bookapp.domain.model.AppLanguage.ENGLISH,
                                            )
                                            viewModel.navigateTo(AppDestination.CLOUD_READER)
                                        },
                                        onDownloadEditionOffline = cloudViewModel::downloadEditionOffline,
                                        onOpenStandaloneAudio = { playlist ->
                                            cloudViewModel.focusAudioArchiveCollection(playlist.collectionId)
                                            viewModel.navigateTo(AppDestination.RECORDINGS)
                                        },
                                        onContinueReading = { viewModel.continueReading() },
                                        onSelectBook = { bid, openIdx ->
                                            viewModel.selectBook(bookId = bid, openReader = !openIdx, openIndex = openIdx)
                                        },
                                        onOpenIndex = { viewModel.navigateTo(AppDestination.INDEX) },
                                    )
                                }

                                if (visitedSaved || lastDockTab == AppDestination.SAVED) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .zIndex(if (lastDockTab == AppDestination.SAVED) 1f else 0f)
                                            .graphicsLayer { alpha = savedAlpha.value }
                                            .semantics { if (lastDockTab != AppDestination.SAVED) invisibleToUser() },
                                    ) {
                                        LibraryScreen(
                                            books = uiState.books,
                                            bookmarks = bookmarks,
                                            highlights = highlights,
                                            cloudEditions = cloudCatalog.allItems,
                                            cloudBookmarks = cloudBookmarks,
                                            cloudHighlights = cloudHighlights,
                                            onOpenDrawer = { scope.launch { drawerState.open() } },
                                            onOpenParagraph = { bid, cid, pid ->
                                                viewModel.openChapter(
                                                    bookId = bid,
                                                    chapterId = cid,
                                                    targetParagraphId = pid,
                                                    pulseTarget = true,
                                                )
                                            },
                                            onOpenCloudPassage = { edId, secId, textPos ->
                                                cloudViewModel.openCloudEdition(
                                                    editionId = edId,
                                                    initialSectionId = secId,
                                                    targetTextPosition = textPos,
                                                    isEnglish = settings.language == com.alnoor.bookapp.domain.model.AppLanguage.ENGLISH,
                                                )
                                                viewModel.navigateTo(AppDestination.CLOUD_READER)
                                            },
                                            onDeleteBookmark = viewModel::deleteBookmark,
                                            onDeleteCloudBookmark = cloudViewModel::deleteCloudBookmark,
                                            onDeleteHighlight = viewModel::deleteHighlight,
                                            onDeleteCloudHighlight = cloudViewModel::deleteCloudHighlight,
                                            onUpdateHighlight = viewModel::updateHighlight,
                                            onUpdateCloudHighlight = cloudViewModel::updateCloudHighlight,
                                        )
                                    }
                                }

                                if (visitedSearch || lastDockTab == AppDestination.SEARCH) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .zIndex(if (lastDockTab == AppDestination.SEARCH) 1f else 0f)
                                            .graphicsLayer { alpha = searchAlpha.value }
                                            .semantics { if (lastDockTab != AppDestination.SEARCH) invisibleToUser() },
                                    ) {
                                        SearchScreen(
                                            books = uiState.books,
                                            cloudEditions = cloudCatalog.allItems,
                                            searchState = uiState.search,
                                            cloudSearchState = cloudSearch,
                                            onQueryChange = viewModel::updateSearchQuery,
                                            onCloudQueryChange = cloudViewModel::searchCloud,
                                            onOpenDrawer = { scope.launch { drawerState.open() } },
                                            onSelectBook = { bid ->
                                                viewModel.selectBook(bookId = bid, openReader = false, openIndex = true)
                                            },
                                            onSelectCloudEdition = { ed ->
                                                cloudViewModel.openCloudEdition(editionId = ed.editionId)
                                                viewModel.navigateTo(AppDestination.CLOUD_READER)
                                            },
                                            onSelectHit = { hit ->
                                                viewModel.openChapter(
                                                    bookId = hit.bookId,
                                                    chapterId = hit.chapterId,
                                                    targetParagraphId = hit.paragraphId,
                                                    pulseTarget = true,
                                                )
                                            },
                                            onSelectCloudHit = { hit ->
                                                cloudViewModel.openCloudEdition(
                                                    editionId = hit.editionId,
                                                    initialSectionId = hit.sectionId,
                                                    initialSectionPosition = hit.sectionPosition,
                                                    targetTextPosition = hit.textPosition,
                                                )
                                                viewModel.navigateTo(AppDestination.CLOUD_READER)
                                            },
                                        )
                                    }
                                }
                            }

                            // Detail screens render smoothly on top without ever disposing Home/Saved/Search
                            val detailDestination = uiState.destination.takeUnless { isDockTab }
                            AnimatedContent(
                                targetState = detailDestination,
                                transitionSpec = {
                                    when {
                                        targetState == null -> {
                                            fadeIn(tween(150)) togetherWith
                                                (fadeOut(tween(160)) + slideOutVertically(tween(190, easing = FastOutSlowInEasing)) { it / 12 })
                                        }
                                        else -> {
                                            (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                                slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 14 }) togetherWith
                                                fadeOut(tween(150))
                                        }
                                    }
                                },
                                label = "qaf_detail_motion",
                            ) { destination ->
                                when (destination) {
                                    null, AppDestination.HOME, AppDestination.SAVED, AppDestination.SEARCH -> Unit

                                    AppDestination.RECORDINGS -> RecordingsScreen(
                                        recordingsState = recordingsState,
                                        offlineState = offlineRecordings,
                                        playbackState = studioPlayback,
                                        playbackPositionMs = cloudViewModel.playbackPositionMs,
                                        onBack = { viewModel.navigateBack() },
                                        onRefreshCloud = { cloudViewModel.loadRecordingsCatalog(forceRefresh = true) },
                                        onPlayPlaylistTrack = { pl, tr ->
                                            cloudViewModel.playPlaylistTrack(
                                                pl,
                                                tr,
                                                isEnglish = settings.language == com.alnoor.bookapp.domain.model.AppLanguage.ENGLISH,
                                            )
                                        },
                                        onPlayLocalRecording = cloudViewModel::playLocalRecording,
                                        onImportSqlite = cloudViewModel::importOfflineSqlite,
                                        onAttachAudioFolder = cloudViewModel::attachOfflineAudioFolder,
                                        onImportSingleAudio = cloudViewModel::importSingleOfflineAudio,
                                        onClearOfflineCatalog = cloudViewModel::clearOfflineCatalog,
                                        onTogglePlayPause = cloudViewModel::toggleStudioPlayPause,
                                        onSeekTo = cloudViewModel::seekStudioTo,
                                        onSeekBy = cloudViewModel::seekStudioBy,
                                        onCycleSpeed = cloudViewModel::cycleStudioSpeed,
                                        onRefreshSignedUrl = cloudViewModel::refreshActiveSignedUrl,
                                        onDismissPlayer = cloudViewModel::stopStudioPlayback,
                                    )

                                    AppDestination.CLOUD_READER -> {
                                        val activeEdId = cloudReader.edition?.editionId
                                        CloudReaderScreen(
                                            state = cloudReader,
                                            settings = settings,
                                            playbackState = studioPlayback,
                                            playbackPositionMs = cloudViewModel.playbackPositionMs,
                                            cloudBookmarks = cloudBookmarks,
                                            cloudHighlights = cloudHighlights,
                                            isOfflineDownloaded = activeEdId != null && activeEdId in offlineDownloadedEditionIds,
                                            offlineDownloadProgress = activeEdId?.let { offlineDownloadProgress[it] },
                                            onBack = { viewModel.navigateBack() },
                                            onSelectSection = { idx, targetPos -> cloudViewModel.selectCloudSection(idx, targetPos) },
                                            onEnsureSectionLoaded = cloudViewModel::ensureSectionLoaded,
                                            onToggleBookmark = cloudViewModel::toggleCloudBookmark,
                                            onSaveHighlight = cloudViewModel::saveCloudHighlight,
                                            onDeleteHighlight = cloudViewModel::deleteCloudHighlight,
                                            onSaveScrollProgress = cloudViewModel::saveCloudScrollProgress,
                                            onDownloadOffline = cloudViewModel::downloadEditionOffline,
                                            onPlayAudioLink = { link, playPassage, passageOnly, customSeek, sliceStart, sliceEnd ->
                                                cloudViewModel.playAudioLink(
                                                    link = link,
                                                    playPassage = playPassage,
                                                    passageOnlyMode = passageOnly,
                                                    isEnglish = settings.language == com.alnoor.bookapp.domain.model.AppLanguage.ENGLISH,
                                                    customSeekMs = customSeek,
                                                    sliceStartMs = sliceStart,
                                                    sliceEndMs = sliceEnd,
                                                )
                                            },
                                            onTogglePlayPause = cloudViewModel::toggleStudioPlayPause,
                                            onSeekTo = cloudViewModel::seekStudioTo,
                                            onSeekBy = cloudViewModel::seekStudioBy,
                                            onJumpToPassage = cloudViewModel::jumpToPassageStart,
                                            onSetPassageOnlyMode = cloudViewModel::setPassageOnlyMode,
                                            onCycleSpeed = cloudViewModel::cycleStudioSpeed,
                                            onRefreshSignedUrl = cloudViewModel::refreshActiveSignedUrl,
                                            onStopAudio = cloudViewModel::stopStudioPlayback,
                                            onRecordReadingSeconds = viewModel::recordReadingTime,
                                            onSetTheme = viewModel::setTheme,
                                            onSetReadingMode = viewModel::setReadingMode,
                                            onSetFontSize = viewModel::setFontSize,
                                            onSetLineHeight = viewModel::setLineHeight,
                                            onSetFontStyle = viewModel::setFontStyle,
                                            onSetTextAlign = viewModel::setTextAlign,
                                            onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                        )
                                    }

                                    AppDestination.READER -> {
                                        val readerBook = uiState.reader.book ?: activeBook
                                        val readerProgress = progressByBook[readerBook.id] ?: ReadingProgress(bookId = readerBook.id)
                                        ReaderScreen(
                                            book = readerBook,
                                            readerState = uiState.reader,
                                            bookStream = bookStreams[readerBook.id],
                                            partsWithChapters = uiState.partsWithChapters,
                                            completedChapterIds = readerProgress.completedChapterIds,
                                            settings = settings,
                                            bookmarks = bookmarks,
                                            highlights = highlights,
                                            onBack = { viewModel.navigateBack() },
                                            onEnsureBookLoaded = viewModel::ensureBookStreamLoaded,
                                            onSelectChapter = { bid, cid -> viewModel.openChapter(bookId = bid, chapterId = cid) },
                                            onUpdateActiveChapter = viewModel::updateActiveChapterIndicator,
                                            onReportProgress = viewModel::reportReadingPosition,
                                            onRecordReadingSeconds = viewModel::recordReadingTime,
                                            onToggleBookmark = viewModel::toggleBookmark,
                                            onSaveHighlight = viewModel::saveHighlight,
                                            onDeleteHighlight = viewModel::deleteHighlight,
                                            onSetTheme = viewModel::setTheme,
                                            onSetReadingMode = viewModel::setReadingMode,
                                            onSetFontSize = viewModel::setFontSize,
                                            onSetLineHeight = viewModel::setLineHeight,
                                            onSetFontStyle = viewModel::setFontStyle,
                                            onSetTextAlign = viewModel::setTextAlign,
                                            onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                            onSetAudioSpeed = viewModel::setAudioSpeed,
                                        )
                                    }

                                    AppDestination.INDEX -> IndexScreen(
                                        book = activeBook,
                                        partsWithChapters = uiState.partsWithChapters,
                                        progress = activeProgress,
                                        onBack = { viewModel.navigateBack() },
                                        onOpenChapter = { cid -> viewModel.openChapter(bookId = activeBook.id, chapterId = cid) },
                                        onOpenSearch = {
                                            viewModel.setSearchScope(activeBook.id)
                                            viewModel.navigateTo(AppDestination.SEARCH)
                                        },
                                    )

                                    AppDestination.STATS -> ReadingStatsScreen(
                                        analytics = readingAnalytics,
                                        books = uiState.books,
                                        progressByBook = progressByBook,
                                        cloudEditions = cloudCatalog.allItems,
                                        cloudProgressByEdition = cloudProgressByEdition,
                                        onBack = { viewModel.navigateBack() },
                                        onSetDailyGoalMinutes = viewModel::setDailyGoalMinutes,
                                        onOpenBook = { bid ->
                                            viewModel.selectBook(bookId = bid, openReader = true, openIndex = false)
                                        },
                                        onOpenCloudEdition = { edId ->
                                            cloudViewModel.openCloudEdition(
                                                editionId = edId,
                                                isEnglish = settings.language == com.alnoor.bookapp.domain.model.AppLanguage.ENGLISH,
                                            )
                                            viewModel.navigateTo(AppDestination.CLOUD_READER)
                                        },
                                    )

                                    AppDestination.AUTHOR -> AuthorBiographyScreen(
                                        libraryMeta = uiState.libraryMeta,
                                        books = uiState.books,
                                        onBack = { viewModel.navigateBack() },
                                        onSelectBook = { bid ->
                                            viewModel.selectBook(bookId = bid, openReader = false, openIndex = true)
                                        },
                                    )

                                    AppDestination.SETTINGS -> AppearanceScreen(
                                        libraryMeta = uiState.libraryMeta,
                                        settings = settings,
                                        onBack = { viewModel.navigateBack() },
                                        onSetLanguage = viewModel::setLanguage,
                                        onSetTheme = viewModel::setTheme,
                                        onSetReadingMode = viewModel::setReadingMode,
                                        onSetFontSize = viewModel::setFontSize,
                                        onSetLineHeight = viewModel::setLineHeight,
                                        onSetFontStyle = viewModel::setFontStyle,
                                        onSetTextAlign = viewModel::setTextAlign,
                                        onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                        onOpenAuthor = { viewModel.navigateTo(AppDestination.AUTHOR) },
                                        onReplayWelcome = { replayingLanding = true },
                                    )
                                }
                            }

                            // Floating Studio Audio Mini-Player Bar when listening outside Recordings & CloudReader
                            AnimatedVisibility(
                                visible = studioPlayback.isActive &&
                                    uiState.destination != AppDestination.RECORDINGS &&
                                    uiState.destination != AppDestination.CLOUD_READER,
                                enter = fadeIn(tween(150)) + slideInVertically { it / 2 },
                                exit = fadeOut(tween(140)) + slideOutVertically { it / 2 },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = if (isDockTab) 82.dp else 16.dp),
                            ) {
                                StudioMiniPlayerBar(
                                    state = studioPlayback,
                                    positionMsFlow = cloudViewModel.playbackPositionMs,
                                    onOpenNowPlaying = {
                                        val playingEditionId = studioPlayback.editionId
                                        if (playingEditionId != null) {
                                            if (cloudReader.edition?.editionId != playingEditionId) {
                                                cloudViewModel.openCloudEdition(
                                                    editionId = playingEditionId,
                                                    initialSectionId = studioPlayback.chapterId,
                                                )
                                            }
                                            viewModel.navigateTo(AppDestination.CLOUD_READER)
                                        } else {
                                            viewModel.navigateTo(AppDestination.RECORDINGS)
                                        }
                                    },
                                    onTogglePlayPause = cloudViewModel::toggleStudioPlayPause,
                                    onDismiss = cloudViewModel::stopStudioPlayback,
                                )
                            }

                            // Restored Original Swipeable Hold-Vibrate-and-Scrub Floating Pill Dock (Library | Saved | Search)
                            AnimatedVisibility(
                                visible = isDockTab,
                                enter = fadeIn(tween(180)) + slideInVertically(spring(dampingRatio = 0.8f, stiffness = 460f)) { it },
                                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it },
                                modifier = Modifier.align(Alignment.BottomCenter),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(18.dp)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        androidx.compose.ui.graphics.Color.Transparent,
                                                        palette.background.copy(alpha = 0.88f),
                                                    )
                                                )
                                            ),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(palette.background.copy(alpha = 0.88f))
                                            .navigationBarsPadding()
                                            .padding(bottom = 14.dp, top = 2.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        QafFloatingPillDock(
                                            currentDestination = uiState.destination,
                                            savedCount = savedCount,
                                            onSelectDestination = { dest -> viewModel.navigateTo(dest) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Cinematic First-Time 3D + Ink-Doodle Landing Page (while catalog warms silently underneath!)
                AnimatedVisibility(
                    visible = showLandingOverlay,
                    enter = fadeIn(tween(240)),
                    exit = fadeOut(tween(340, easing = FastOutSlowInEasing)),
                    modifier = Modifier.fillMaxSize().zIndex(20f),
                ) {
                    FirstTimeLandingScreen(
                        settings = settings,
                        onSetLanguage = viewModel::setLanguage,
                        onSetTheme = viewModel::setTheme,
                        onComplete = {
                            replayingLanding = false
                            showReturningSplash = false
                            viewModel.completeOnboarding()
                        },
                    )
                }

                // Fast Signature Brand Splash for Returning Launches (~1.15s silky dissolve)
                if (!showLandingOverlay && showReturningSplash) {
                    Box(modifier = Modifier.fillMaxSize().zIndex(19f)) {
                        EditorialBrandSplashOverlay(
                            onFinished = { showReturningSplash = false },
                        )
                    }
                }
                }
            }
        }
    }
}
