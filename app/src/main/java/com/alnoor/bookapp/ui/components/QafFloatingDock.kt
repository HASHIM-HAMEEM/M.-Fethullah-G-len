package com.alnoor.bookapp.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.ui.AppDestination
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val DOCK_TABS = listOf(
    AppDestination.HOME,
    AppDestination.SAVED,
    AppDestination.SEARCH,
)

/**
 * Persistent floating monochrome pill dock with iOS/flagship "Hold-Vibrate-and-Scrub" physics:
 * - Quick tap on any tab: crisp haptic click + spring slide
 * - Press & hold (~120ms) OR drag horizontally: vibrates (LongPress haptic), expands/lifts the
 *   active highlight capsule smoothly, and tracks your finger 1:1 at 120Hz across Library | Saved | Search
 *   with haptic detents at each tab boundary and magnetic spring settle on release.
 */
@Composable
fun QafFloatingPillDock(
    currentDestination: AppDestination,
    savedCount: Int,
    onSelectDestination: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val currentDestState by rememberUpdatedState(currentDestination)
    val onSelectState by rememberUpdatedState(onSelectDestination)

    val activeIndex = DOCK_TABS.indexOf(currentDestination).coerceAtLeast(0)
    val paddingPx = with(density) { 5.dp.toPx() }
    var dockWidthPx by remember { mutableFloatStateOf(1f) }
    var isScrubbing by remember { mutableStateOf(false) }

    // Continuous normalized pill position in [0f .. (tabCount - 1)] for silky 120Hz finger tracking
    val pillProgress = remember { Animatable(activeIndex.toFloat()) }

    // Keep pill synced with external navigation changes when not actively scrubbing
    LaunchedEffect(activeIndex, isScrubbing) {
        if (!isScrubbing) {
            pillProgress.animateTo(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 460f,
                ),
            )
        }
    }

    // Tactile "picked up" lens expansion while holding & scrubbing
    val pillScaleX by animateFloatAsState(
        targetValue = if (isScrubbing) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "dock_sx",
    )
    val pillScaleY by animateFloatAsState(
        targetValue = if (isScrubbing) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "dock_sy",
    )
    val dockScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.025f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 480f),
        label = "dock_lift",
    )

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                scaleX = dockScale
                scaleY = dockScale
            }
            .width(326.dp)
            .height(54.dp)
            .shadow(
                elevation = if (isScrubbing) 20.dp else if (palette.isDark) 10.dp else 15.dp,
                shape = RoundedCornerShape(27.dp),
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.24f),
            )
            .clip(RoundedCornerShape(27.dp))
            .background(palette.surfaceElevated)
            .border(
                width = if (isScrubbing) 1.2.dp else 0.9.dp,
                color = if (isScrubbing) palette.inkPrimary.copy(alpha = 0.25f) else palette.cardBorder,
                shape = RoundedCornerShape(27.dp),
            )
            .onSizeChanged { dockWidthPx = it.width.coerceAtLeast(1).toFloat() }
            // Single unified pointer handler — NEVER keyed on activeIndex so dragging never cancels!
            .pointerInput(isRtl) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointerId = down.id
                        val innerWidth = (dockWidthPx - paddingPx * 2f).coerceAtLeast(1f)
                        val segWidth = innerWidth / DOCK_TABS.size

                        fun xToContinuousSlot(x: Float): Float {
                            val relX = (x - paddingPx).coerceIn(0f, innerWidth)
                            val directedX = if (isRtl) innerWidth - relX else relX
                            // Center the pill cleanly under the finger
                            return ((directedX - segWidth / 2f) / segWidth)
                                .coerceIn(0f, DOCK_TABS.lastIndex.toFloat())
                        }

                        fun xToTabIndex(x: Float): Int {
                            val relX = (x - paddingPx).coerceIn(0f, innerWidth - 0.01f)
                            val directedX = if (isRtl) innerWidth - relX else relX
                            return (directedX / segWidth).toInt().coerceIn(0, DOCK_TABS.lastIndex)
                        }

                        var currentIdx = DOCK_TABS.indexOf(currentDestState).coerceAtLeast(0)
                        var engagedScrub = false
                        var totalMoved = 0f

                        // Hold timer: holding for 120ms vibrates and lifts the capsule ready to scrub fast
                        val holdJob: Job = scope.launch {
                            delay(120L)
                            if (!engagedScrub) {
                                engagedScrub = true
                                isScrubbing = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val downIdx = xToTabIndex(down.position.x)
                                if (downIdx != currentIdx) {
                                    currentIdx = downIdx
                                    onSelectState(DOCK_TABS[downIdx])
                                }
                                pillProgress.animateTo(
                                    targetValue = xToContinuousSlot(down.position.x),
                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 700f),
                                )
                            }
                        }

                        var lastX = down.position.x
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                holdJob.cancel()
                                if (!engagedScrub) {
                                    // Crisp quick tap
                                    val tappedIdx = xToTabIndex(change.position.x)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (tappedIdx != currentIdx) {
                                        onSelectState(DOCK_TABS[tappedIdx])
                                    }
                                } else {
                                    // Magnetic snap to final slot on release
                                    val finalIdx = xToTabIndex(lastX)
                                    if (finalIdx != currentIdx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectState(DOCK_TABS[finalIdx])
                                    }
                                    isScrubbing = false
                                    scope.launch {
                                        pillProgress.animateTo(
                                            targetValue = finalIdx.toFloat(),
                                            animationSpec = spring(
                                                dampingRatio = 0.66f,
                                                stiffness = 440f,
                                            ),
                                        )
                                    }
                                }
                                break
                            }

                            val dx = change.positionChange().x
                            lastX = change.position.x
                            totalMoved += abs(dx)

                            // Engage immediate 1:1 scrub if finger slides past 8px even before 120ms hold completes
                            if (!engagedScrub && totalMoved > 8f) {
                                holdJob.cancel()
                                engagedScrub = true
                                isScrubbing = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }

                            if (engagedScrub) {
                                change.consume()
                                val continuous = xToContinuousSlot(lastX)
                                scope.launch { pillProgress.snapTo(continuous) }
                                val hoveredIdx = xToTabIndex(lastX)
                                if (hoveredIdx != currentIdx) {
                                    currentIdx = hoveredIdx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectState(DOCK_TABS[hoveredIdx])
                                }
                            }
                        }
                        holdJob.cancel()
                        isScrubbing = false
                    }
                }
            }
            .padding(5.dp),
    ) {
        val tabWidth = maxWidth / DOCK_TABS.size
        val tabWidthPx = with(density) { tabWidth.toPx() }
        val visualPos = pillProgress.value.coerceIn(0f, DOCK_TABS.lastIndex.toFloat())
        // Under RTL, Compose aligns TopStart to the right edge (slot 0), so moving toward slot 2 translates negatively (leftward).
        val txPx = if (isRtl) {
            -visualPos * tabWidthPx
        } else {
            visualPos * tabWidthPx
        }

        // GPU-accelerated 120Hz sliding & lifting highlight capsule
        Box(
            modifier = Modifier
                .width(tabWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = txPx
                    scaleX = pillScaleX
                    scaleY = pillScaleY
                }
                .clip(RoundedCornerShape(22.dp))
                .background(palette.ctaContainer),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DOCK_TABS.forEachIndexed { idx, dest ->
                val isSelected = idx == activeIndex
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) palette.ctaContent else palette.inkSecondary,
                    animationSpec = tween(140),
                    label = "dock_tint_$idx",
                )

                val icon = when (dest) {
                    AppDestination.HOME -> BookIcons.BookOpen
                    AppDestination.SAVED -> if (savedCount > 0 && isSelected) BookIcons.BookmarkFilled else BookIcons.BookmarkOutline
                    else -> BookIcons.Search
                }
                val label = when (dest) {
                    AppDestination.HOME -> strings.libraryNav
                    AppDestination.SAVED -> if (savedCount > 0) "${strings.saved} ($savedCount)" else strings.saved
                    else -> if (strings.isEnglish) "Search" else "بحث"
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = label,
                            fontFamily = uiFont,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = if (strings.isEnglish) 12.sp else 11.5.sp,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
