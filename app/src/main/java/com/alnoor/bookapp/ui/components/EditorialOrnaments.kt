package com.alnoor.bookapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily
import kotlin.math.cos
import kotlin.math.sin

fun formatReadingMinutesAr(minutes: Int): String {
    val safe = minutes.coerceAtLeast(1)
    return when {
        safe < 60 -> "$safe د"
        safe % 60 == 0 -> "${safe / 60} س"
        else -> "${safe / 60} س ${safe % 60} د"
    }
}

fun buildEditorialParagraphText(
    text: String,
    quranColor: Color,
    searchRanges: List<IntRange> = emptyList(),
    searchHighlightBg: Color = Color.Transparent,
    activeSearchRange: IntRange? = null,
    activeSearchBg: Color = Color.Transparent,
    activeSearchInk: Color = Color.Unspecified,
    spokenRange: IntRange? = null,
    spokenHighlightBg: Color = Color.Transparent,
    spokenInk: Color = Color.Unspecified,
): AnnotatedString = buildAnnotatedString {
    append(text)

    var startIdx = text.indexOf('﴿')
    while (startIdx >= 0) {
        val endIdx = text.indexOf('﴾', startIdx + 1)
        if (endIdx > startIdx) {
            addStyle(
                style = SpanStyle(
                    fontFamily = LiteraryArabicFontFamily,
                    color = quranColor,
                    textDecoration = TextDecoration.Underline,
                ),
                start = startIdx,
                end = endIdx + 1,
            )
            startIdx = text.indexOf('﴿', endIdx + 1)
        } else {
            break
        }
    }

    for (range in searchRanges) {
        val safeStart = range.first.coerceIn(0, text.length)
        val safeEnd = (range.last + 1).coerceIn(safeStart, text.length)
        if (safeEnd > safeStart) {
            addStyle(
                style = SpanStyle(
                    background = searchHighlightBg,
                    fontWeight = FontWeight.Bold,
                ),
                start = safeStart,
                end = safeEnd,
            )
        }
    }

    if (activeSearchRange != null && activeSearchBg != Color.Transparent) {
        val safeStart = activeSearchRange.first.coerceIn(0, text.length)
        val safeEnd = (activeSearchRange.last + 1).coerceIn(safeStart, text.length)
        if (safeEnd > safeStart) {
            addStyle(
                style = SpanStyle(
                    background = activeSearchBg,
                    color = activeSearchInk,
                    fontWeight = FontWeight.Bold,
                ),
                start = safeStart,
                end = safeEnd,
            )
        }
    }

    if (spokenRange != null && spokenHighlightBg != Color.Transparent) {
        val safeStart = spokenRange.first.coerceIn(0, text.length)
        val safeEnd = (spokenRange.last + 1).coerceIn(safeStart, text.length)
        if (safeEnd > safeStart) {
            addStyle(
                style = SpanStyle(
                    background = spokenHighlightBg,
                    color = spokenInk,
                    fontWeight = FontWeight.SemiBold,
                ),
                start = safeStart,
                end = safeEnd,
            )
        }
    }
}

@Composable
fun QafArchLatticeHeader(
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
    ) {
        val step = 42.dp.toPx()
        val rOuter = step * 0.48f
        val rInner = step * 0.20f
        val stroke = Stroke(width = 0.95.dp.toPx())
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        val cx = size.width / 2f

        for (row in 0 until rows) {
            val y = row * step
            for (col in 0 until cols) {
                val x = col * step
                val dx = (x - cx) / (size.width * 0.43f)
                val archCurveY = size.height * (0.22f + 0.62f * dx * dx)
                if (y > archCurveY && kotlin.math.abs(dx) < 0.92f) continue

                val star = Path()
                for (i in 0 until 16) {
                    val angle = Math.toRadians(i * 22.5)
                    val r = if (i % 2 == 0) rOuter else rInner
                    val px = x + (r * cos(angle)).toFloat()
                    val py = y + (r * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                drawPath(path = star, color = palette.patternTint, style = stroke)
            }
        }

        val arch = Path().apply {
            moveTo(size.width * 0.06f, size.height * 0.96f)
            cubicTo(
                size.width * 0.06f, size.height * 0.44f,
                size.width * 0.30f, size.height * 0.30f,
                cx, size.height * 0.16f,
            )
            cubicTo(
                size.width * 0.70f, size.height * 0.30f,
                size.width * 0.94f, size.height * 0.44f,
                size.width * 0.94f, size.height * 0.96f,
            )
        }
        drawPath(
            path = arch,
            color = palette.patternTint,
            style = Stroke(width = 1.15.dp.toPx()),
        )

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, palette.background),
                startY = size.height * 0.58f,
                endY = size.height,
            )
        )
    }
}

/**
 * Clean double-layered stepped & cusped Qaf Medallion card (stripped of redundant badges).
 */
@Composable
fun QafMedallionBanner(
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.matchParentSize()) {
            fun buildMedallionPath(inset: Float): Path {
                val left = inset
                val right = size.width - inset
                val top = inset
                val bottom = size.height - inset
                val step1 = 11.dp.toPx()
                val step2 = 6.5.dp.toPx()
                val lobeOut = 11.dp.toPx()
                val cy = size.height / 2f
                val lobeHalfH = (size.height * 0.24f).coerceAtMost(22.dp.toPx())

                val lBody = left + lobeOut
                val rBody = right - lobeOut

                return Path().apply {
                    moveTo(lBody + step1 + step2, top)
                    lineTo(rBody - step1 - step2, top)
                    lineTo(rBody - step1 - step2, top + step2)
                    lineTo(rBody - step2, top + step2)
                    lineTo(rBody - step2, top + step1 + step2)
                    lineTo(rBody, top + step1 + step2)
                    lineTo(rBody, cy - lobeHalfH)
                    cubicTo(
                        rBody + lobeOut * 0.35f, cy - lobeHalfH * 0.4f,
                        right, cy - lobeHalfH * 0.15f,
                        right, cy,
                    )
                    cubicTo(
                        right, cy + lobeHalfH * 0.15f,
                        rBody + lobeOut * 0.35f, cy + lobeHalfH * 0.4f,
                        rBody, cy + lobeHalfH,
                    )
                    lineTo(rBody, bottom - step1 - step2)
                    lineTo(rBody - step2, bottom - step1 - step2)
                    lineTo(rBody - step2, bottom - step2)
                    lineTo(rBody - step1 - step2, bottom - step2)
                    lineTo(rBody - step1 - step2, bottom)
                    lineTo(lBody + step1 + step2, bottom)
                    lineTo(lBody + step1 + step2, bottom - step2)
                    lineTo(lBody + step2, bottom - step2)
                    lineTo(lBody + step2, bottom - step1 - step2)
                    lineTo(lBody, bottom - step1 - step2)
                    lineTo(lBody, cy + lobeHalfH)
                    cubicTo(
                        lBody - lobeOut * 0.35f, cy + lobeHalfH * 0.4f,
                        left, cy + lobeHalfH * 0.15f,
                        left, cy,
                    )
                    cubicTo(
                        left, cy - lobeHalfH * 0.15f,
                        lBody - lobeOut * 0.35f, cy - lobeHalfH * 0.4f,
                        lBody, cy - lobeHalfH,
                    )
                    lineTo(lBody, top + step1 + step2)
                    lineTo(lBody + step2, top + step1 + step2)
                    lineTo(lBody + step2, top + step2)
                    lineTo(lBody + step1 + step2, top + step2)
                    close()
                }
            }

            val outerPath = buildMedallionPath(0f)
            drawPath(path = outerPath, color = palette.surfaceSubtle)
            drawPath(
                path = outerPath,
                color = palette.cardBorder.copy(alpha = 0.7f),
                style = Stroke(width = 0.8.dp.toPx()),
            )

            val innerInset = 5.dp.toPx()
            val innerPath = buildMedallionPath(innerInset)
            drawPath(path = innerPath, color = palette.surfaceElevated)
            drawPath(
                path = innerPath,
                color = palette.cardBorder,
                style = Stroke(width = 0.9.dp.toPx()),
            )
        }

        val uiFont = LocalUiFontFamily.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 34.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = UiArabicFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    lineHeight = 27.sp,
                    color = palette.inkPrimary,
                    textAlign = TextAlign.Center,
                    textDirection = TextDirection.Rtl,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontFamily = uiFont,
                    fontSize = 12.sp,
                    color = palette.inkSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun QafTagPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surface)
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = UiArabicFontFamily,
                fontSize = 11.sp,
                color = palette.inkSecondary,
                textDirection = TextDirection.Rtl,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun QafDottedUnderline(
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        drawLine(
            color = palette.quranUnderline,
            start = Offset(0f, 1f),
            end = Offset(size.width, 1f),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 5f), 0f),
        )
    }
}

@Composable
fun MinimalSectionBreak(
    modifier: Modifier = Modifier,
    color: Color = LocalEditorialPalette.current.inkMuted.copy(alpha = 0.45f),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
