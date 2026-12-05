package com.alnoor.bookapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.TextSpanSelectionEngine
import com.alnoor.bookapp.domain.model.CloudHighlight
import com.alnoor.bookapp.domain.model.CloudSection
import com.alnoor.bookapp.domain.model.CloudTextBlock
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import kotlin.math.hypot

@Immutable
data class ActivePassageSelection(
    val block: CloudTextBlock,
    val section: CloudSection,
    val startChar: Int,
    val endChar: Int,
    val existingHighlightId: Long? = null,
    val activeColor: HighlightColor? = null,
    val note: String = "",
) {
    val selectedText: String
        get() {
            val s = startChar.coerceIn(0, block.text.length)
            val e = endChar.coerceIn(s, block.text.length)
            return block.text.substring(s, e).trim().ifBlank { block.text }
        }
}

private enum class SelectionHandleKind { START, END }

/**
 * High-precision, zero-reflow paragraph text surface with:
 * - Organic rounded highlighter ink bands drawn per visual line via [TextLayoutResult] (RTL + LTR + BiDi exact!)
 * - Long-press & hold-sweep word-by-word selection with micro-haptics on word boundaries
 * - Draggable Start/End teardrop handles (28dp forgiving hit target, zero scroll conflict with LazyColumn)
 * - 1-tap inspect on any existing highlight to re-color, annotate, copy, share, or remove
 */
@Composable
fun PrecisionHighlightableParagraphText(
    block: CloudTextBlock,
    textStyle: TextStyle,
    textFocusAlpha: Float,
    highlights: List<CloudHighlight>,
    activeSelection: ActivePassageSelection?,
    allowTapExistingHighlight: Boolean,
    onTapNonHighlight: () -> Unit,
    onTapExistingHighlight: (CloudHighlight) -> Unit,
    onUpdateSelection: (startChar: Int, endChar: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current

    var layoutResult by remember(block.id, block.text) { mutableStateOf<TextLayoutResult?>(null) }

    val latestHighlights by rememberUpdatedState(highlights)
    val latestSelection by rememberUpdatedState(activeSelection)
    val latestAllowTapHl by rememberUpdatedState(allowTapExistingHighlight)
    val latestOnTapNonHl by rememberUpdatedState(onTapNonHighlight)
    val latestOnTapHl by rememberUpdatedState(onTapExistingHighlight)
    val latestOnUpdateSel by rememberUpdatedState(onUpdateSelection)

    val handleHitRadiusPx = with(density) { 28.dp.toPx() }
    val handleStemHalfW = with(density) { 1.15.dp.toPx() }
    val handleDotRadius = with(density) { 5.2.dp.toPx() }

    val selectionTint = if (activeSelection?.activeColor != null) {
        palette.highlightFill(activeSelection.activeColor)
    } else {
        palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.19f)
    }
    val handleAccent = if (activeSelection?.activeColor != null) {
        palette.highlightSwatch(activeSelection.activeColor)
    } else {
        palette.accent
    }

    Text(
        text = block.text,
        style = textStyle,
        onTextLayout = { layoutResult = it },
        modifier = modifier
            .fillMaxWidth()
            .drawWithContent {
                val layout = layoutResult
                val textLen = block.text.length
                if (layout != null && textLen > 0) {
                    // 1. Draw all saved organic ink highlights in this paragraph
                    for (hl in highlights) {
                        // Skip drawing saved pass underneath if currently being edited live
                        if (activeSelection?.existingHighlightId == hl.id) continue
                        val s = hl.startChar.coerceIn(0, textLen)
                        val e = hl.endChar.coerceIn(s, textLen)
                        if (e > s) {
                            drawRoundedInkSpan(
                                layout = layout,
                                start = s,
                                end = e,
                                color = palette.highlightFill(hl.color),
                            )
                        }
                    }

                    // 2. Draw active selection tint + sculpted Start/End teardrop pins
                    val sel = activeSelection
                    if (sel != null) {
                        val s = sel.startChar.coerceIn(0, textLen)
                        val e = sel.endChar.coerceIn(s, textLen)
                        if (e > s) {
                            drawRoundedInkSpan(
                                layout = layout,
                                start = s,
                                end = e,
                                color = selectionTint,
                            )
                            val startPin = computeHandleGeometry(layout, s, isStart = true)
                            val endPin = computeHandleGeometry(layout, (e - 1).coerceAtLeast(s), isStart = false)

                            // Start pin (vertical stem + top teardrop dot)
                            drawRoundRect(
                                color = handleAccent,
                                topLeft = Offset(startPin.x - handleStemHalfW, startPin.top),
                                size = Size(handleStemHalfW * 2f, (startPin.bottom - startPin.top).coerceAtLeast(12f)),
                                cornerRadius = CornerRadius(handleStemHalfW, handleStemHalfW),
                            )
                            drawCircle(
                                color = handleAccent,
                                radius = handleDotRadius,
                                center = Offset(startPin.x, startPin.top - handleDotRadius * 0.35f),
                            )

                            // End pin (vertical stem + bottom teardrop dot)
                            drawRoundRect(
                                color = handleAccent,
                                topLeft = Offset(endPin.x - handleStemHalfW, endPin.top),
                                size = Size(handleStemHalfW * 2f, (endPin.bottom - endPin.top).coerceAtLeast(12f)),
                                cornerRadius = CornerRadius(handleStemHalfW, handleStemHalfW),
                            )
                            drawCircle(
                                color = handleAccent,
                                radius = handleDotRadius,
                                center = Offset(endPin.x, endPin.bottom + handleDotRadius * 0.35f),
                            )
                        }
                    }
                }
                drawContent()
            }
            .graphicsLayer { alpha = textFocusAlpha }
            .pointerInput(block.id, block.text) {
                val touchSlop = viewConfiguration.touchSlop
                val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val layout = layoutResult ?: return@awaitEachGesture
                    val text = block.text
                    if (text.isEmpty()) return@awaitEachGesture

                    // Case A: Check if finger landed directly on active Start or End selection handle
                    val currentSel = latestSelection
                    if (currentSel != null) {
                        val s = currentSel.startChar.coerceIn(0, text.length)
                        val e = currentSel.endChar.coerceIn(s, text.length)
                        if (e > s) {
                            val startPin = computeHandleGeometry(layout, s, isStart = true)
                            val endPin = computeHandleGeometry(layout, (e - 1).coerceAtLeast(s), isStart = false)
                            val dStart = hypot(down.position.x - startPin.x, down.position.y - startPin.top)
                            val dEnd = hypot(down.position.x - endPin.x, down.position.y - endPin.bottom)

                            val grabbed: SelectionHandleKind? = when {
                                dStart <= handleHitRadiusPx && dStart <= dEnd -> SelectionHandleKind.START
                                dEnd <= handleHitRadiusPx -> SelectionHandleKind.END
                                else -> null
                            }

                            if (grabbed != null) {
                                down.consume()
                                QafHaptics.tick(context, view)
                                var curStart = s
                                var curEnd = e
                                var activeHandle = grabbed
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    change.consume()
                                    val draggedOffset = layout.getOffsetForPosition(change.position).coerceIn(0, text.length - 1)
                                    val word = TextSpanSelectionEngine.wordSpanAt(text, draggedOffset)
                                    var nextStart = curStart
                                    var nextEnd = curEnd
                                    if (activeHandle == SelectionHandleKind.START) {
                                        if (word.start >= curEnd) {
                                            nextStart = curEnd
                                            nextEnd = word.end
                                            activeHandle = SelectionHandleKind.END
                                        } else {
                                            nextStart = word.start
                                        }
                                    } else {
                                        if (word.end <= curStart) {
                                            nextEnd = curStart
                                            nextStart = word.start
                                            activeHandle = SelectionHandleKind.START
                                        } else {
                                            nextEnd = word.end
                                        }
                                    }
                                    val norm = TextSpanSelectionEngine.normalizeSpan(text, nextStart, nextEnd)
                                    if (!norm.isEmpty && (norm.start != curStart || norm.end != curEnd)) {
                                        curStart = norm.start
                                        curEnd = norm.end
                                        QafHaptics.tick(context, view)
                                        latestOnUpdateSel(curStart, curEnd)
                                    }
                                }
                                return@awaitEachGesture
                            }
                        }
                    }

                    // Case B: Wait for either clean tap, vertical scroll pass-through, or long-press + hold-sweep!
                    var movedBeyondSlop = false
                    var liftedEarly = false
                    val longPressResult = withTimeoutOrNull(longPressTimeoutMs) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                liftedEarly = true
                                break
                            }
                            if (hypot(change.position.x - down.position.x, change.position.y - down.position.y) > touchSlop) {
                                movedBeyondSlop = true
                                break
                            }
                        }
                    }

                    if (movedBeyondSlop) {
                        // Do NOT consume — let LazyColumn scroll natively at 120Hz!
                        return@awaitEachGesture
                    }

                    if (liftedEarly && longPressResult != null) {
                        // Clean single tap
                        val tapChar = layout.getOffsetForPosition(down.position).coerceIn(0, text.length - 1)
                        val tappedHighlight = if (latestAllowTapHl) {
                            latestHighlights.firstOrNull { hl ->
                                val s = hl.startChar.coerceIn(0, text.length)
                                val e = hl.endChar.coerceIn(s, text.length)
                                tapChar in s until e
                            }
                        } else null

                        if (tappedHighlight != null) {
                            QafHaptics.tick(context, view)
                            latestOnTapHl(tappedHighlight)
                        } else {
                            latestOnTapNonHl()
                        }
                        return@awaitEachGesture
                    }

                    // Long-press fired! Select initial word & smoothly sweep across words while finger stays down!
                    val anchorOffset = layout.getOffsetForPosition(down.position).coerceIn(0, text.length - 1)
                    var lastSpan = TextSpanSelectionEngine.wordSpanAt(text, anchorOffset)
                    QafHaptics.navHold(context, view)
                    latestOnUpdateSel(lastSpan.start, lastSpan.end)

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        val focusOffset = layout.getOffsetForPosition(change.position).coerceIn(0, text.length - 1)
                        val swept = TextSpanSelectionEngine.wordSnappedRange(text, anchorOffset, focusOffset)
                        if (!swept.isEmpty && swept != lastSpan) {
                            lastSpan = swept
                            QafHaptics.tick(context, view)
                            latestOnUpdateSel(swept.start, swept.end)
                        }
                    }
                }
            },
    )
}

private data class HandlePinGeometry(
    val x: Float,
    val top: Float,
    val bottom: Float,
)

private fun computeHandleGeometry(
    layout: TextLayoutResult,
    charOffset: Int,
    isStart: Boolean,
): HandlePinGeometry {
    val safeOffset = charOffset.coerceIn(0, (layout.layoutInput.text.length - 1).coerceAtLeast(0))
    val box = layout.getBoundingBox(safeOffset)
    val line = layout.getLineForOffset(safeOffset)
    val isRtl = layout.getParagraphDirection(safeOffset) == ResolvedTextDirection.Rtl
    val x = when {
        isStart && isRtl -> box.right
        isStart && !isRtl -> box.left
        !isStart && isRtl -> box.left
        else -> box.right
    }
    return HandlePinGeometry(
        x = x,
        top = layout.getLineTop(line) + 2f,
        bottom = layout.getLineBottom(line) - 2f,
    )
}

private fun DrawScope.drawRoundedInkSpan(
    layout: TextLayoutResult,
    start: Int,
    end: Int,
    color: Color,
) {
    val textLen = layout.layoutInput.text.length
    if (textLen == 0 || end <= start) return
    val s = start.coerceIn(0, textLen - 1)
    val eLast = (end - 1).coerceIn(s, textLen - 1)
    val startLine = layout.getLineForOffset(s)
    val endLine = layout.getLineForOffset(eLast)
    val padX = 2.5.dp.toPx()
    val padTop = 1.5.dp.toPx()
    val padBot = 2.dp.toPx()
    val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    val isRtlParagraph = layout.getParagraphDirection(s) == ResolvedTextDirection.Rtl

    for (line in startLine..endLine) {
        val lineLeft = layout.getLineLeft(line)
        val lineRight = layout.getLineRight(line)
        val rawLeft: Float
        val rawRight: Float

        if (startLine == endLine) {
            val bStart = layout.getBoundingBox(s)
            val bEnd = layout.getBoundingBox(eLast)
            rawLeft = minOf(bStart.left, bEnd.left)
            rawRight = maxOf(bStart.right, bEnd.right)
        } else if (line == startLine) {
            val bStart = layout.getBoundingBox(s)
            if (isRtlParagraph) {
                rawLeft = lineLeft
                rawRight = bStart.right
            } else {
                rawLeft = bStart.left
                rawRight = lineRight
            }
        } else if (line == endLine) {
            val bEnd = layout.getBoundingBox(eLast)
            if (isRtlParagraph) {
                rawLeft = bEnd.left
                rawRight = lineRight
            } else {
                rawLeft = lineLeft
                rawRight = bEnd.right
            }
        } else {
            rawLeft = lineLeft
            rawRight = lineRight
        }

        val l = (rawLeft - padX).coerceAtLeast(0f)
        val r = (rawRight + padX).coerceAtMost(size.width)
        val top = layout.getLineTop(line) + padTop
        val bot = layout.getLineBottom(line) - padBot
        val w = (r - l).coerceAtLeast(0f)
        val h = (bot - top).coerceAtLeast(4f)
        if (w > 1f) {
            drawRoundRect(
                color = color,
                topLeft = Offset(l, top),
                size = Size(w, h),
                cornerRadius = corner,
            )
        }
    }
}

/**
 * Weightless, elevated floating Highlight & Note capsule harmonizing 1:1 with QafFloatingPillDock
 * and FloatingReaderAudioCapsule:
 * - 1-tap luminous color swatches immediately save or re-color the exact selected phrase
 * - 1-tap Sentence & Paragraph expansion pills for effortless range snapping
 * - 1-tap Note, Bookmark, Copy, Share, and Delete actions
 */
@Composable
fun FloatingHighlightCapsule(
    selection: ActivePassageSelection?,
    isBookmarked: Boolean,
    onApplyColor: (HighlightColor) -> Unit,
    onExpandSentence: () -> Unit,
    onExpandParagraph: () -> Unit,
    onOpenNoteEditor: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDeleteHighlight: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current

    AnimatedVisibility(
        visible = selection != null,
        enter = fadeIn(tween(150)) + slideInVertically(tween(200)) { it / 2 },
        exit = fadeOut(tween(130)) + slideOutVertically(tween(150)) { it / 2 },
        modifier = modifier,
    ) {
        val sel = selection ?: return@AnimatedVisibility
        val isFullPara = sel.startChar <= 0 && sel.endChar >= sel.block.text.length
        val capsuleShape = RoundedCornerShape(26.dp)

        Column(
            modifier = Modifier
                .widthIn(max = adaptive.maxFloatingCapsuleWidth)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .shadow(
                    elevation = if (palette.isDark) 12.dp else 18.dp,
                    shape = capsuleShape,
                    ambientColor = Color.Black.copy(alpha = 0.16f),
                    spotColor = Color.Black.copy(alpha = 0.22f),
                )
                .clip(capsuleShape)
                .background(palette.surfaceElevated)
                .border(0.75.dp, palette.cardBorder.copy(alpha = 0.72f), capsuleShape)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Row 1: Quiet Scope Snapping (Sentence · Paragraph) + Dismiss
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.surfaceSubtle)
                            .qafBounceClick(pressedScale = 0.94f) {
                                QafHaptics.tick(context, view)
                                onExpandSentence()
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (strings.isEnglish) "Sentence" else "الجملة",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = palette.inkPrimary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isFullPara) palette.accentSoft else palette.surfaceSubtle)
                            .qafBounceClick(pressedScale = 0.94f) {
                                QafHaptics.tick(context, view)
                                onExpandParagraph()
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (strings.isEnglish) "Paragraph" else "الفقرة",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = if (isFullPara) palette.accent else palette.inkPrimary,
                        )
                    }
                }

                QafCircleButton(
                    icon = BookIcons.Close,
                    contentDescription = if (strings.isEnglish) "Close" else "إغلاق",
                    size = 30.dp,
                    iconSize = 14.dp,
                    onClick = onDismiss,
                )
            }

            // Row 2: 1-Tap Luminous Ink Swatches + Note / Bookmark / Copy / Share / Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HighlightColor.entries.forEach { hc ->
                        val isActive = sel.activeColor == hc
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(palette.highlightSwatch(hc).copy(alpha = if (isActive) 1f else 0.72f))
                                .then(
                                    if (isActive) Modifier.border(2.dp, palette.surfaceElevated, CircleShape)
                                    else Modifier
                                )
                                .qafBounceClick(pressedScale = 0.86f) {
                                    QafHaptics.navClick(context, view)
                                    onApplyColor(hc)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isActive) {
                                Icon(
                                    imageVector = BookIcons.Check,
                                    contentDescription = strings.colorLabel(hc),
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QafCircleButton(
                        icon = BookIcons.EditPencil,
                        contentDescription = if (strings.isEnglish) "Note" else "ملاحظة",
                        size = 36.dp,
                        iconSize = 17.dp,
                        audioTinted = sel.note.isNotBlank(),
                        onClick = {
                            QafHaptics.tick(context, view)
                            onOpenNoteEditor()
                        },
                    )
                    QafCircleButton(
                        icon = if (isBookmarked) BookIcons.BookmarkFilled else BookIcons.BookmarkOutline,
                        contentDescription = if (strings.isEnglish) "Bookmark" else "إشارة",
                        size = 36.dp,
                        iconSize = 17.dp,
                        audioTinted = isBookmarked,
                        onClick = {
                            QafHaptics.tick(context, view)
                            onToggleBookmark()
                        },
                    )
                    QafCircleButton(
                        icon = BookIcons.Copy,
                        contentDescription = if (strings.isEnglish) "Copy" else "نسخ",
                        size = 36.dp,
                        iconSize = 16.dp,
                        onClick = {
                            QafHaptics.tick(context, view)
                            onCopy()
                        },
                    )
                    QafCircleButton(
                        icon = BookIcons.Share,
                        contentDescription = if (strings.isEnglish) "Share" else "مشاركة",
                        size = 36.dp,
                        iconSize = 16.dp,
                        onClick = {
                            QafHaptics.tick(context, view)
                            onShare()
                        },
                    )
                    if (sel.existingHighlightId != null) {
                        QafCircleButton(
                            icon = BookIcons.Delete,
                            contentDescription = strings.delete,
                            size = 36.dp,
                            iconSize = 16.dp,
                            onClick = {
                                QafHaptics.tick(context, view)
                                onDeleteHighlight()
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Focused, distraction-free Note & Reflection Sheet opened only when the reader intentionally
 * taps the Note icon (never blocking quick 1-tap highlighting!).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HighlightNoteEditorSheet(
    selection: ActivePassageSelection,
    isRtlContent: Boolean,
    bodyFont: FontFamily,
    onDismiss: () -> Unit,
    onSave: (color: HighlightColor, note: String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current

    var chosenColor by remember(selection.existingHighlightId, selection.startChar, selection.endChar) {
        mutableStateOf(selection.activeColor ?: HighlightColor.GOLD)
    }
    var noteText by remember(selection.existingHighlightId, selection.startChar, selection.endChar) {
        mutableStateOf(selection.note)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = adaptive.sheetMaxWidth,
        containerColor = palette.surfaceElevated,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (strings.isEnglish) "Note & Highlight" else "ملاحظة وتظليل",
                    fontFamily = uiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = palette.inkPrimary,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HighlightColor.entries.forEach { hc ->
                        val selected = chosenColor == hc
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.highlightSwatch(hc).copy(alpha = if (selected) 1f else 0.45f))
                                .qafBounceClick(pressedScale = 0.88f) {
                                    QafHaptics.tick(context, view)
                                    chosenColor = hc
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = BookIcons.Check,
                                    contentDescription = strings.colorLabel(hc),
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Exact highlighted phrase quote preview
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtlContent) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Text(
                    text = selection.selectedText,
                    style = TextStyle(
                        fontFamily = bodyFont,
                        fontSize = 14.5.sp,
                        lineHeight = 24.sp,
                        color = palette.inkPrimary,
                        textDirection = if (isRtlContent) TextDirection.Rtl else TextDirection.Ltr,
                        textAlign = TextAlign.Start,
                    ),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.highlightFill(chosenColor))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                placeholder = {
                    Text(
                        text = if (strings.isEnglish) "Write your note or reflection…" else "اكتب ملاحظتك أو تأملك…",
                        fontFamily = uiFont,
                        fontSize = 13.5.sp,
                        color = palette.inkMuted,
                    )
                },
                textStyle = TextStyle(
                    fontFamily = uiFont,
                    fontSize = 14.sp,
                    color = palette.inkPrimary,
                    textDirection = TextDirection.Content,
                ),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.divider,
                    focusedContainerColor = palette.surfaceSubtle,
                    unfocusedContainerColor = palette.surfaceSubtle,
                    cursorColor = palette.accent,
                ),
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onDelete != null) {
                    Row(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(palette.danger.copy(alpha = 0.12f))
                            .qafBounceClick(pressedScale = 0.95f) {
                                QafHaptics.tick(context, view)
                                onDelete()
                            }
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = BookIcons.Delete,
                            contentDescription = null,
                            tint = palette.danger,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = strings.delete,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = palette.danger,
                        )
                    }
                }
                QafPrimaryCapsule(
                    label = strings.save,
                    onClick = {
                        QafHaptics.navClick(context, view)
                        onSave(chosenColor, noteText)
                    },
                    height = 46.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
