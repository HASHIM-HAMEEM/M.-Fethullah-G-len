package com.alnoor.bookapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ScreenSizeClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

/**
 * Pure, window-driven responsive layout tokens covering every Android form factor:
 * - Narrow phones (<360dp) & standard phones (360..599dp)
 * - Landscape phones, foldables, & compact tablets (600..839dp)
 * - Large & ultra tablets / Chromebooks (>=840dp, up to 14"+ displays)
 *
 * Driven live from root [BoxWithConstraints] so rotation, fold/unfold, and split-screen
 * resizing adapt instantaneously without bulky stretching or cramped clipping.
 */
@Immutable
data class AdaptiveLayoutSpec(
    val windowWidthDp: Dp = 412.dp,
    val windowHeightDp: Dp = 915.dp,
    val sizeClass: ScreenSizeClass = ScreenSizeClass.COMPACT,
    val isLandscape: Boolean = false,
    val horizontalPadding: Dp = 20.dp,
    val sectionGutter: Dp = 24.dp,
    val maxCatalogWidth: Dp = Dp.Infinity,
    val maxFeedWidth: Dp = Dp.Infinity,
    val maxReaderProseWidth: Dp = Dp.Infinity,
    val maxReaderChromeWidth: Dp = Dp.Infinity,
    val maxFloatingCapsuleWidth: Dp = Dp.Infinity,
    val sheetMaxWidth: Dp = Dp.Unspecified,
    val drawerWidth: Dp = 304.dp,
    val dockWidth: Dp = 326.dp,
    val bookGridColumns: Int = 3,
    val bookGridSpacing: Dp = 16.dp,
    val shelfCoverWidth: Dp = 108.dp,
    val featuredCoverWidth: Dp = 110.dp,
    val readerHorizontalMargin: Dp = 16.dp,
) {
    val isCompact: Boolean get() = sizeClass == ScreenSizeClass.COMPACT
    val isMedium: Boolean get() = sizeClass == ScreenSizeClass.MEDIUM
    val isExpanded: Boolean get() = sizeClass == ScreenSizeClass.EXPANDED
    val isTabletOrFoldable: Boolean get() = sizeClass != ScreenSizeClass.COMPACT
    val useTwoPaneLayout: Boolean get() = isExpanded && windowHeightDp >= 480.dp
}

fun computeAdaptiveLayout(widthDp: Float, heightDp: Float): AdaptiveLayoutSpec {
    val w = widthDp.coerceAtLeast(240f)
    val h = heightDp.coerceAtLeast(240f)
    val sizeClass = when {
        w >= 840f -> ScreenSizeClass.EXPANDED
        w >= 600f -> ScreenSizeClass.MEDIUM
        else -> ScreenSizeClass.COMPACT
    }
    val isNarrowPhone = w < 360f
    val isLandscape = w > h

    val gridCols = when {
        w >= 1020f -> 6
        w >= 760f -> 5
        w >= 520f -> 4
        else -> 3
    }

    return AdaptiveLayoutSpec(
        windowWidthDp = w.dp,
        windowHeightDp = h.dp,
        sizeClass = sizeClass,
        isLandscape = isLandscape,
        horizontalPadding = when {
            isNarrowPhone -> 14.dp
            sizeClass == ScreenSizeClass.COMPACT -> 20.dp
            sizeClass == ScreenSizeClass.MEDIUM -> 28.dp
            else -> 40.dp
        },
        sectionGutter = when {
            isNarrowPhone -> 18.dp
            sizeClass == ScreenSizeClass.COMPACT -> 24.dp
            sizeClass == ScreenSizeClass.MEDIUM -> 32.dp
            else -> 40.dp
        },
        maxCatalogWidth = when {
            sizeClass == ScreenSizeClass.COMPACT -> Dp.Infinity
            w < 1080f -> 960.dp
            else -> 1160.dp
        },
        maxFeedWidth = when (sizeClass) {
            ScreenSizeClass.COMPACT -> Dp.Infinity
            ScreenSizeClass.MEDIUM -> 760.dp
            ScreenSizeClass.EXPANDED -> 860.dp
        },
        // Classic typographic book measure (~60-72 characters) so tablets never create fatiguing 160-char lines
        maxReaderProseWidth = when (sizeClass) {
            ScreenSizeClass.COMPACT -> Dp.Infinity
            ScreenSizeClass.MEDIUM -> 660.dp
            ScreenSizeClass.EXPANDED -> 720.dp
        },
        maxReaderChromeWidth = when (sizeClass) {
            ScreenSizeClass.COMPACT -> Dp.Infinity
            ScreenSizeClass.MEDIUM -> 720.dp
            ScreenSizeClass.EXPANDED -> 780.dp
        },
        maxFloatingCapsuleWidth = when (sizeClass) {
            ScreenSizeClass.COMPACT -> Dp.Infinity
            ScreenSizeClass.MEDIUM -> 520.dp
            ScreenSizeClass.EXPANDED -> 560.dp
        },
        sheetMaxWidth = when (sizeClass) {
            ScreenSizeClass.COMPACT -> Dp.Unspecified
            ScreenSizeClass.MEDIUM -> 560.dp
            ScreenSizeClass.EXPANDED -> 620.dp
        },
        drawerWidth = if (sizeClass == ScreenSizeClass.COMPACT) {
            (w * 0.84f).coerceIn(272f, 304f).dp
        } else {
            340.dp
        },
        dockWidth = if (sizeClass == ScreenSizeClass.COMPACT) {
            (w - 32f).coerceIn(284f, 332f).dp
        } else {
            356.dp
        },
        bookGridColumns = gridCols,
        bookGridSpacing = when {
            isNarrowPhone -> 12.dp
            sizeClass == ScreenSizeClass.COMPACT -> 16.dp
            sizeClass == ScreenSizeClass.MEDIUM -> 20.dp
            else -> 24.dp
        },
        shelfCoverWidth = when {
            isNarrowPhone -> 98.dp
            sizeClass == ScreenSizeClass.COMPACT -> 108.dp
            sizeClass == ScreenSizeClass.MEDIUM -> 124.dp
            else -> 136.dp
        },
        featuredCoverWidth = when {
            isNarrowPhone -> 96.dp
            sizeClass == ScreenSizeClass.COMPACT -> 110.dp
            sizeClass == ScreenSizeClass.MEDIUM -> 128.dp
            else -> 142.dp
        },
        readerHorizontalMargin = when {
            isNarrowPhone -> 12.dp
            sizeClass == ScreenSizeClass.COMPACT -> 16.dp
            sizeClass == ScreenSizeClass.MEDIUM -> 28.dp
            else -> 36.dp
        },
    )
}

val LocalAdaptiveLayout = staticCompositionLocalOf { computeAdaptiveLayout(412f, 915f) }
