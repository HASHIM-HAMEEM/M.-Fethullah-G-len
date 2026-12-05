package com.alnoor.bookapp.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily

/**
 * GPU-accelerated 120Hz spring press-scale interaction (zero layout recomposition).
 */
fun Modifier.qafBounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 700f,
        ),
        label = "qaf_press_scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.76f else 1f,
        animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
        label = "qaf_press_alpha",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
}

/**
 * Pure floating glyph icon button — ZERO circular highlight backgrounds or ring outlines at rest.
 * Only displays a soft tonal fill when [filledDark] is true (e.g. actively playing audio).
 */
@Composable
fun QafCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    filledDark: Boolean = false,
    audioTinted: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = LocalEditorialPalette.current
    val bg by animateColorAsState(
        targetValue = when {
            filledDark && audioTinted -> palette.audioAccent
            filledDark -> palette.ctaContainer
            else -> Color.Transparent
        },
        animationSpec = tween(150),
        label = "icon_btn_bg",
    )
    val tint = when {
        !enabled -> palette.inkMuted.copy(alpha = 0.30f)
        filledDark && audioTinted -> if (palette.isDark) Color(0xFF14110A) else Color(0xFFFAF9F5)
        filledDark -> palette.ctaContent
        audioTinted -> palette.audioAccent
        else -> palette.inkPrimary
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .qafBounceClick(enabled = enabled, pressedScale = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Modern sculpted stadium-pill Primary CTA with subtle Deep Cypress Emerald depth gradient
 * and fine luminous top rim (replaces old boxy rectangular buttons).
 */
@Composable
fun QafPrimaryCapsule(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    height: Dp = 46.dp,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    val pillBrush = remember(palette.isDark) {
        if (palette.isDark) {
            Brush.verticalGradient(listOf(Color(0xFF2B7A62), Color(0xFF1E5C49)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF225D4B), Color(0xFF174336)))
        }
    }
    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = if (palette.isDark) 0.dp else 6.dp,
                shape = CircleShape,
                ambientColor = palette.ctaContainer.copy(alpha = 0.25f),
                spotColor = palette.ctaContainer.copy(alpha = 0.34f),
            )
            .clip(CircleShape)
            .background(pillBrush)
            .border(
                width = 0.6.dp,
                color = Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.18f),
                shape = CircleShape,
            )
            .qafBounceClick(pressedScale = 0.965f, onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = palette.ctaContent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                fontFamily = uiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                letterSpacing = (-0.1).sp,
                color = palette.ctaContent,
            )
        }
    }
}

/**
 * Modern soft tonal stadium-pill Secondary Action (borderless soft wash — zero boxy outline):
 * - Default: pale celadon/emerald soft tint with Deep Cypress Emerald typography.
 * - [audioStyle] = true: warm gilded parchment tint with Burnished Brass icon & typography.
 */
@Composable
fun EditorialSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    height: Dp = 44.dp,
    audioStyle: Boolean = false,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    val bgColor = if (audioStyle) palette.audioSurface else palette.accentSoft
    val contentTint = if (audioStyle) palette.audioAccent else palette.accent

    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(bgColor)
            .qafBounceClick(pressedScale = 0.965f, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = label,
                fontFamily = uiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                letterSpacing = (-0.1).sp,
                color = contentTint,
            )
        }
    }
}
