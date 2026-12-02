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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alnoor.bookapp.domain.model.ReadingProgress
import com.alnoor.bookapp.ui.AppDestination
import com.alnoor.bookapp.ui.BookViewModel
import com.alnoor.bookapp.ui.components.QafFloatingPillDock
import com.alnoor.bookapp.ui.components.QafSidebarDrawerContent
import com.alnoor.bookapp.ui.screens.AppearanceScreen
import com.alnoor.bookapp.ui.screens.AuthorBiographyScreen
import com.alnoor.bookapp.ui.screens.HomeScreen
import com.alnoor.bookapp.ui.screens.IndexScreen
import com.alnoor.bookapp.ui.screens.LibraryScreen
import com.alnoor.bookapp.ui.screens.ReaderScreen
import com.alnoor.bookapp.ui.screens.ReadingStatsScreen
import com.alnoor.bookapp.ui.screens.SearchScreen
import com.alnoor.bookapp.ui.theme.AlNoorTheme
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
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val bookStreams by viewModel.bookStreams.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
            val highlights by viewModel.highlights.collectAsStateWithLifecycle()
            val progressByBook by viewModel.progressByBook.collectAsStateWithLifecycle()
            val readingAnalytics by viewModel.readingAnalytics.collectAsStateWithLifecycle()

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

            val keepAwake = settings.keepScreenOn && uiState.destination == AppDestination.READER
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
                val activeBook = uiState.activeBook
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                BackHandler(enabled = drawerState.isOpen || uiState.destination != AppDestination.HOME) {
                    if (drawerState.isOpen) {
                        scope.launch { drawerState.close() }
                    } else {
                        viewModel.navigateBack()
                    }
                }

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
                    val savedCount = bookmarks.size + highlights.size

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
                                modifier = Modifier.width(304.dp),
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
                        Box(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = uiState.destination,
                                transitionSpec = {
                                    val dockSet = setOf(AppDestination.HOME, AppDestination.SAVED, AppDestination.SEARCH)
                                    val bothDock = initialState in dockSet && targetState in dockSet
                                    when {
                                        bothDock -> {
                                            // Crisp crossfade when sliding between Library | Saved | Search so persistent dock shines
                                            fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                                                fadeOut(tween(140))
                                        }
                                        targetState == AppDestination.HOME -> {
                                            (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                                scaleIn(initialScale = 0.96f, animationSpec = tween(220, easing = FastOutSlowInEasing))) togetherWith
                                                (fadeOut(tween(180)) + slideOutVertically(tween(210, easing = FastOutSlowInEasing)) { it / 10 })
                                        }
                                        else -> {
                                            (fadeIn(tween(230, easing = FastOutSlowInEasing)) +
                                                slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 }) togetherWith
                                                (fadeOut(tween(170)) + scaleOut(targetScale = 0.97f, animationSpec = tween(200)))
                                        }
                                    }
                                },
                                label = "qaf_screen_motion",
                            ) { destination ->
                                when (destination) {
                                    AppDestination.HOME -> HomeScreen(
                                        categories = uiState.categories,
                                        books = uiState.books,
                                        activeBook = activeBook,
                                        activeBookParts = uiState.partsWithChapters,
                                        progressByBook = progressByBook,
                                        analytics = readingAnalytics,
                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                        onOpenStats = { viewModel.navigateTo(AppDestination.STATS) },
                                        onOpenAuthor = { viewModel.navigateTo(AppDestination.AUTHOR) },
                                        onContinueReading = { viewModel.continueReading() },
                                        onSelectBook = { bid, openIdx ->
                                            viewModel.selectBook(bookId = bid, openReader = !openIdx, openIndex = openIdx)
                                        },
                                        onOpenIndex = { viewModel.navigateTo(AppDestination.INDEX) },
                                    )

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

                                    AppDestination.SAVED -> LibraryScreen(
                                        books = uiState.books,
                                        bookmarks = bookmarks,
                                        highlights = highlights,
                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                        onOpenParagraph = { bid, cid, pid ->
                                            viewModel.openChapter(
                                                bookId = bid,
                                                chapterId = cid,
                                                targetParagraphId = pid,
                                                pulseTarget = true,
                                            )
                                        },
                                        onDeleteBookmark = viewModel::deleteBookmark,
                                        onDeleteHighlight = viewModel::deleteHighlight,
                                        onUpdateHighlight = viewModel::updateHighlight,
                                    )

                                    AppDestination.SEARCH -> SearchScreen(
                                        books = uiState.books,
                                        activeBook = activeBook,
                                        searchState = uiState.search,
                                        onQueryChange = viewModel::updateSearchQuery,
                                        onScopeChange = viewModel::setSearchScope,
                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                        onSelectBook = { bid ->
                                            viewModel.selectBook(bookId = bid, openReader = false, openIndex = true)
                                        },
                                        onSelectHit = { hit ->
                                            viewModel.openChapter(
                                                bookId = hit.bookId,
                                                chapterId = hit.chapterId,
                                                targetParagraphId = hit.paragraphId,
                                                pulseTarget = true,
                                            )
                                        },
                                    )

                                    AppDestination.STATS -> ReadingStatsScreen(
                                        analytics = readingAnalytics,
                                        books = uiState.books,
                                        progressByBook = progressByBook,
                                        onBack = { viewModel.navigateBack() },
                                        onSetDailyGoalMinutes = viewModel::setDailyGoalMinutes,
                                        onOpenBook = { bid ->
                                            viewModel.selectBook(bookId = bid, openReader = true, openIndex = false)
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
                                    )
                                }
                            }

                            // Persistent Swipeable Floating Pill Dock across Library | Saved | Search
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
            }
        }
    }
}
