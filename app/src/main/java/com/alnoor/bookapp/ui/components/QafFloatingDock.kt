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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.ui.AppDestination
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val DOCK_TABS = listOf(
    AppDestination.HOME,
    AppDestination.SAVED,
    AppDestination.SEARCH,
)

/**
 * Persistent floating pill dock with single-source-of-truth 120Hz "Hold-Vibrate-and-Scrub" physics:
 * - Guaranteed hardware haptic feedback on EVERY tap, EVERY hold engage, and EVERY tab boundary crossing.
 * - Single `Animatable` (`pillProgress`) driven via a conflated channel while scrubbing — zero dual-state
 *   desync so `Library`, `Saved`, and `Search` ALWAYS highlight cleanly whether tapped, swiped, or opened externally.
 * - Pure GPU draw-phase `graphicsLayer {}` animation (zero Compose recompositions per animation frame).
 */
@Composable
fun QafFloatingPillDock(
    currentDestination: AppDestination,
    savedCount: Int,
    onSelectDestination: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val currentDestState by rememberUpdatedState(currentDestination)
    val onSelectState by rememberUpdatedState(onSelectDestination)

    val activeIndex = DOCK_TABS.indexOf(currentDestination).coerceAtLeast(0)
    val paddingPx = with(density) { 5.dp.toPx() }
    var dockWidthPx by remember { mutableFloatStateOf(1f) }
    var isScrubbing by remember { mutableStateOf(false) }

    // Single source of truth for capsule horizontal slot [0f .. 2f]
    val pillProgress = remember { Animatable(activeIndex.toFloat()) }
    val scrubChannel = remember { Channel<Float>(Channel.CONFLATED) }

    // Single dedicated collector for 120Hz finger tracking — zero coroutine launch per move event!
    LaunchedEffect(Unit) {
        for (targetSlot in scrubChannel) {
            pillProgress.snapTo(targetSlot)
        }
    }

    // Always keep highlight capsule synced to `activeIndex` whenever not actively scrubbing
    LaunchedEffect(activeIndex, isScrubbing) {
        if (!isScrubbing) {
            pillProgress.animateTo(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = 480f,
                ),
            )
        }
    }

    // Read animated scales as State objects inside `graphicsLayer {}` (GPU draw phase only)
    val pillScaleXState = animateFloatAsState(
        targetValue = if (isScrubbing) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 520f),
        label = "dock_sx",
    )
    val pillScaleYState = animateFloatAsState(
        targetValue = if (isScrubbing) 1.10f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 520f),
        label = "dock_sy",
    )
    val dockScaleState = animateFloatAsState(
        targetValue = if (isScrubbing) 1.022f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "dock_lift",
    )

    val dockShape = remember { RoundedCornerShape(27.dp) }
    val capsuleShape = remember { RoundedCornerShape(22.dp) }
    val shadowElevation = if (palette.isDark) 10.dp else 14.dp
    val capsuleBrush = remember(palette.ctaContainer, palette.isDark) {
        if (palette.isDark) {
            Brush.verticalGradient(listOf(Color(0xFF2B7A62), Color(0xFF1F5D4A)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF215B49), Color(0xFF174336)))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                val s = dockScaleState.value
                scaleX = s
                scaleY = s
            }
            .width(adaptive.dockWidth)
            .height(54.dp)
            .shadow(
                elevation = shadowElevation,
                shape = dockShape,
                ambientColor = Color.Black.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.22f),
            )
            .clip(dockShape)
            .background(palette.surfaceElevated)
            .border(
                width = if (isScrubbing) 1.15.dp else 0.85.dp,
                color = if (isScrubbing) palette.accent.copy(alpha = 0.40f) else palette.cardBorder,
                shape = dockShape,
            )
            .onSizeChanged { dockWidthPx = it.width.coerceAtLeast(1).toFloat() }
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

                        // Hold timer: holding for 115ms vibrates and lifts the capsule ready to scrub
                        val holdJob: Job = scope.launch {
                            delay(115L)
                            if (!engagedScrub) {
                                engagedScrub = true
                                isScrubbing = true
                                QafHaptics.navHold(context, view)
                                val downIdx = xToTabIndex(down.position.x)
                                if (downIdx != currentIdx) {
                                    currentIdx = downIdx
                                    onSelectState(DOCK_TABS[downIdx])
                                }
                                scrubChannel.trySend(xToContinuousSlot(down.position.x))
                            }
                        }

                        var lastX = down.position.x
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    holdJob.cancel()
                                    if (!engagedScrub) {
                                        val tappedIdx = xToTabIndex(change.position.x)
                                        QafHaptics.navClick(context, view)
                                        if (tappedIdx != currentIdx) {
                                            currentIdx = tappedIdx
                                            onSelectState(DOCK_TABS[tappedIdx])
                                        }
                                        scope.launch {
                                            pillProgress.animateTo(
                                                targetValue = tappedIdx.toFloat(),
                                                animationSpec = spring(
                                                    dampingRatio = 0.74f,
                                                    stiffness = 480f,
                                                ),
                                            )
                                        }
                                    } else {
                                        val finalIdx = xToTabIndex(lastX)
                                        if (finalIdx != currentIdx) {
                                            currentIdx = finalIdx
                                            QafHaptics.navClick(context, view)
                                            onSelectState(DOCK_TABS[finalIdx])
                                        } else {
                                            QafHaptics.navClick(context, view)
                                        }
                                        isScrubbing = false
                                    }
                                    break
                                }

                                val dx = change.positionChange().x
                                lastX = change.position.x
                                totalMoved += abs(dx)

                                if (!engagedScrub && totalMoved > 8f) {
                                    holdJob.cancel()
                                    engagedScrub = true
                                    isScrubbing = true
                                    QafHaptics.navHold(context, view)
                                }

                                if (engagedScrub) {
                                    change.consume()
                                    scrubChannel.trySend(xToContinuousSlot(lastX))
                                    val hoveredIdx = xToTabIndex(lastX)
                                    if (hoveredIdx != currentIdx) {
                                        currentIdx = hoveredIdx
                                        QafHaptics.navClick(context, view)
                                        onSelectState(DOCK_TABS[hoveredIdx])
                                    }
                                }
                            }
                        } finally {
                            holdJob.cancel()
                            if (isScrubbing) {
                                isScrubbing = false
                            }
                        }
                    }
                }
            }
            .padding(5.dp),
    ) {
        val tabWidth = maxWidth / DOCK_TABS.size
        val tabWidthPx = with(density) { tabWidth.toPx() }

        // Pure GPU draw-phase sliding & lifting sculpted Emerald highlight capsule
        Box(
            modifier = Modifier
                .width(tabWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    val visualPos = pillProgress.value.coerceIn(0f, DOCK_TABS.lastIndex.toFloat())
                    translationX = if (isRtl) -visualPos * tabWidthPx else visualPos * tabWidthPx
                    scaleX = pillScaleXState.value
                    scaleY = pillScaleYState.value
                }
                .clip(capsuleShape)
                .background(capsuleBrush),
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
                    animationSpec = tween(120),
                    label = "dock_tint_$idx",
                )

                val icon = when (dest) {
                    AppDestination.HOME -> BookIcons.BookOpen
                    AppDestination.SAVED -> if (isSelected) BookIcons.BookmarkFilled else BookIcons.BookmarkOutline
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
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(16.dp),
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
