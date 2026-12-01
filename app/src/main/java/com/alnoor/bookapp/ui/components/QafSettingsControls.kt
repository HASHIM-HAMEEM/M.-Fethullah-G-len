package com.alnoor.bookapp.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import kotlin.math.roundToInt

data class SegmentedItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val fontFamily: FontFamily? = null,
)

/**
 * 120Hz spring-animated sliding segmented control matching Qaf / Apple minimalist polish.
 * Automatically respects LTR & RTL layout directions with crisp haptic feedback.
 */
@Composable
fun <T> QafSlidingSegmentedControl(
    items: List<SegmentedItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val defaultFont = LocalUiFontFamily.current
    val haptic = LocalHapticFeedback.current
    val selectedIndex = items.indexOfFirst { it.value == selected }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .padding(3.5.dp),
    ) {
        val count = items.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 460f,
            ),
            label = "seg_slide",
        )

        // Sliding elevated indicator pill
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = if (palette.isDark) 0.dp else 2.dp,
                    shape = RoundedCornerShape(10.5.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.10f),
                )
                .clip(RoundedCornerShape(10.5.dp))
                .background(palette.surfaceElevated)
                .border(
                    width = 0.5.dp,
                    color = palette.cardBorder.copy(alpha = if (palette.isDark) 0.7f else 0.5f),
                    shape = RoundedCornerShape(10.5.dp),
                ),
        )

        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val isSelected = item.value == selected
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) palette.inkPrimary else palette.inkSecondary,
                    animationSpec = tween(160),
                    label = "seg_txt",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.5.dp))
                        .qafBounceClick(
                            pressedScale = 0.96f,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(item.value)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (item.icon != null) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = item.label,
                            fontFamily = item.fontFamily ?: defaultFont,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 13.sp,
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

/**
 * Custom 120Hz minimalist monochrome slider with fine-step (-) / (+) tactile controls.
 * Uses local drag state for silky live preview and commits cleanly without SharedPreferences jank.
 */
@Composable
fun QafSmoothSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    stepSize: Float,
    onPreviewValue: (Float) -> Unit,
    onCommitValue: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }

    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (isDragging) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.78f, stiffness = 480f)
        },
        label = "slider_frac",
    )
    val thumbSize by animateDpAsState(
        targetValue = if (isDragging) 22.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "thumb_sz",
    )

    fun positionToValue(xPx: Float): Float {
        val raw = (xPx / trackWidthPx).coerceIn(0f, 1f)
        val norm = if (isRtl) 1f - raw else raw
        val unrounded = valueRange.start + norm * (valueRange.endInclusive - valueRange.start)
        val snapped = (unrounded / stepSize).roundToInt() * stepSize
        return snapped.coerceIn(valueRange.start, valueRange.endInclusive)
    }

    val canDecrease = value > valueRange.start + 0.001f
    val canIncrease = value < valueRange.endInclusive - 0.001f

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontFamily = uiFont,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = palette.inkPrimary,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surface)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = valueText,
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = palette.inkPrimary,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QafCircleButton(
                icon = BookIcons.Minus,
                contentDescription = "Decrease",
                size = 32.dp,
                iconSize = 14.dp,
                enabled = canDecrease,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val next = (value - stepSize).coerceIn(valueRange.start, valueRange.endInclusive)
                    onPreviewValue(next)
                    onCommitValue(next)
                },
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1).toFloat() }
                    .pointerInput(valueRange, stepSize, isRtl) {
                        detectTapGestures { offset ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val next = positionToValue(offset.x)
                            onPreviewValue(next)
                            onCommitValue(next)
                        }
                    }
                    .pointerInput(valueRange, stepSize, isRtl) {
                        var lastEmitted = value
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val next = positionToValue(offset.x)
                                lastEmitted = next
                                onPreviewValue(next)
                            },
                            onDragEnd = {
                                isDragging = false
                                onCommitValue(lastEmitted)
                            },
                            onDragCancel = {
                                isDragging = false
                                onCommitValue(lastEmitted)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val next = positionToValue(change.position.x)
                                if (kotlin.math.abs(next - lastEmitted) >= stepSize * 0.45f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    lastEmitted = next
                                    onPreviewValue(next)
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                val trackColor = palette.surface
                val activeColor = palette.inkPrimary

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                ) {
                    val h = size.height
                    val radius = CornerRadius(h / 2f, h / 2f)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = radius,
                    )
                    val activeW = size.width * animatedFraction
                    val startX = if (isRtl) size.width - activeW else 0f
                    if (activeW > 0f) {
                        drawRoundRect(
                            color = activeColor,
                            topLeft = Offset(startX, 0f),
                            size = Size(activeW, h),
                            cornerRadius = radius,
                        )
                    }
                }

                val travelWidth = (maxWidth - thumbSize).coerceAtLeast(0.dp)
                val thumbX = travelWidth * animatedFraction

                Box(
                    modifier = Modifier
                        .offset(x = thumbX)
                        .size(thumbSize)
                        .shadow(
                            elevation = if (palette.isDark) 2.dp else 4.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.16f),
                            spotColor = Color.Black.copy(alpha = 0.20f),
                        )
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                        .border(2.dp, palette.inkPrimary, CircleShape),
                )
            }

            QafCircleButton(
                icon = BookIcons.Plus,
                contentDescription = "Increase",
                size = 32.dp,
                iconSize = 14.dp,
                enabled = canIncrease,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val next = (value + stepSize).coerceIn(valueRange.start, valueRange.endInclusive)
                    onPreviewValue(next)
                    onCommitValue(next)
                },
            )
        }
    }
}

/**
 * Sleek monochrome Qaf pill toggle switch with 120Hz spring glide & haptic feedback.
 */
@Composable
fun QafToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val haptic = LocalHapticFeedback.current

    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.ctaContainer else palette.surface,
        animationSpec = tween(200),
        label = "sw_track",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) palette.ctaContent else palette.surfaceElevated,
        animationSpec = tween(200),
        label = "sw_thumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 520f,
        ),
        label = "sw_off",
    )

    Box(
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = if (checked) 0.dp else 1.dp,
                color = if (checked) Color.Transparent else palette.cardBorder,
                shape = CircleShape,
            )
            .qafBounceClick(
                pressedScale = 0.94f,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(
                    elevation = if (palette.isDark) 0.dp else 2.dp,
                    shape = CircleShape,
                )
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}
