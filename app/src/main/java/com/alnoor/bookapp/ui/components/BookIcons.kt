package com.alnoor.bookapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Exact 1.65dp thin-stroke monochrome iconography matching Qaf (app.qaf.ai).
 */
object BookIcons {

    private fun strokeIcon(
        name: String,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).apply(block).build()

    private val strokeColor = SolidColor(Color.Black)

    // Qaf's staggered 3-line top-corner menu icon (auto-mirrors for LTR / RTL)
    val QafMenu: ImageVector by lazy {
        strokeIcon("QafMenu", autoMirror = true) {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4f, 6.5f); lineTo(19f, 6.5f)
                moveTo(4f, 12f); lineTo(15.5f, 12f)
                moveTo(4f, 17.5f); lineTo(11f, 17.5f)
            }
        }
    }

    val HomeSun: ImageVector by lazy {
        strokeIcon("HomeSun") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 8f)
                arcTo(4f, 4f, 0f, true, true, 11.99f, 8f)
                close()
                moveTo(12f, 3f); lineTo(12f, 5f)
                moveTo(12f, 19f); lineTo(12f, 21f)
                moveTo(3f, 12f); lineTo(5f, 12f)
                moveTo(19f, 12f); lineTo(21f, 12f)
                moveTo(5.6f, 5.6f); lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("Moon") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20f, 14.5f)
                arcTo(7.8f, 7.8f, 0f, true, true, 9.5f, 4f)
                arcTo(6.2f, 6.2f, 0f, false, false, 20f, 14.5f)
                close()
            }
        }
    }

    // Sculpted open literary folio with layered pages & clean spine curve
    val BookOpen: ImageVector by lazy {
        strokeIcon("BookOpen") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 6.2f)
                curveTo(10f, 4.7f, 6.8f, 4.3f, 3.8f, 5.1f)
                curveTo(3.1f, 5.3f, 2.7f, 5.9f, 2.7f, 6.6f)
                verticalLineTo(17.6f)
                curveTo(2.7f, 18.5f, 3.5f, 19.1f, 4.4f, 18.9f)
                curveTo(7.1f, 18.2f, 10.1f, 18.6f, 12f, 20f)
                curveTo(13.9f, 18.6f, 16.9f, 18.2f, 19.6f, 18.9f)
                curveTo(20.5f, 19.1f, 21.3f, 18.5f, 21.3f, 17.6f)
                verticalLineTo(6.6f)
                curveTo(21.3f, 5.9f, 20.9f, 5.3f, 20.2f, 5.1f)
                curveTo(17.2f, 4.3f, 14f, 4.7f, 12f, 6.2f)
                close()
                moveTo(12f, 6.2f)
                verticalLineTo(19.8f)
                // Delicate interior text-line accents on left & right leaves
                moveTo(5.8f, 9.5f); lineTo(9.2f, 9.5f)
                moveTo(5.8f, 12.8f); lineTo(8.8f, 12.8f)
                moveTo(14.8f, 9.5f); lineTo(18.2f, 9.5f)
                moveTo(15.2f, 12.8f); lineTo(18.2f, 12.8f)
            }
        }
    }

    // Optical weighted lens with delicate curved lens-glint highlight
    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(10.8f, 3.8f)
                arcTo(7f, 7f, 0f, true, true, 10.79f, 3.8f)
                close()
                moveTo(16.1f, 16.1f)
                lineTo(20.2f, 20.2f)
            }
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(7.4f, 7.6f)
                curveTo(8.1f, 6.6f, 9.3f, 6f, 10.6f, 6f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("Plus") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        strokeIcon("ArrowUp") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 19f); lineTo(12f, 5f)
                moveTo(6.5f, 10.5f); lineTo(12f, 5f); lineTo(17.5f, 10.5f)
            }
        }
    }

    // Sculpted ribbon bookmark with soft rounded top shoulders and graceful swallowtail notch
    val BookmarkOutline: ImageVector by lazy {
        strokeIcon("BookmarkOutline") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.2f, 6.2f)
                curveTo(6.2f, 4.6f, 7.4f, 3.6f, 9f, 3.6f)
                horizontalLineTo(15f)
                curveTo(16.6f, 3.6f, 17.8f, 4.6f, 17.8f, 6.2f)
                verticalLineTo(19.6f)
                curveTo(17.8f, 20.3f, 17f, 20.7f, 16.4f, 20.3f)
                lineTo(12f, 17.1f)
                lineTo(7.6f, 20.3f)
                curveTo(7f, 20.7f, 6.2f, 20.3f, 6.2f, 19.6f)
                close()
            }
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        strokeIcon("BookmarkFilled") {
            path(fill = strokeColor, pathFillType = PathFillType.NonZero) {
                moveTo(6.2f, 6.2f)
                curveTo(6.2f, 4.6f, 7.4f, 3.6f, 9f, 3.6f)
                horizontalLineTo(15f)
                curveTo(16.6f, 3.6f, 17.8f, 4.6f, 17.8f, 6.2f)
                verticalLineTo(19.6f)
                curveTo(17.8f, 20.3f, 17f, 20.7f, 16.4f, 20.3f)
                lineTo(12f, 17.1f)
                lineTo(7.6f, 20.3f)
                curveTo(7f, 20.7f, 6.2f, 20.3f, 6.2f, 19.6f)
                close()
            }
        }
    }

    // Qaf's top-right script/typography icon (qaf_gp_2.png)
    val Typography: ImageVector by lazy {
        strokeIcon("Typography") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Stylised script/A glyph matching Qaf reader top-right icon
                moveTo(4f, 7f); lineTo(13f, 7f)
                moveTo(8.5f, 4.5f); lineTo(8.5f, 7f)
                moveTo(6f, 7f); curveTo(6.5f, 11.5f, 9f, 14f, 12.5f, 15.5f)
                moveTo(11f, 7f); curveTo(10.2f, 11f, 7.8f, 13.8f, 4f, 15.5f)
                moveTo(13.5f, 19.5f); lineTo(17f, 10.5f); lineTo(20.5f, 19.5f)
                moveTo(14.7f, 16.8f); lineTo(19.3f, 16.8f)
            }
        }
    }

    val BackArrow: ImageVector by lazy {
        // Points left in LTR, automatically mirrors to point right in RTL
        strokeIcon("BackArrow", autoMirror = true) {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18.5f, 12f); lineTo(5.5f, 12f)
                moveTo(11f, 6.5f); lineTo(5.5f, 12f); lineTo(11f, 17.5f)
            }
        }
    }

    val ChevronForward: ImageVector by lazy {
        // Points right (>) in LTR, automatically mirrors (<) in RTL
        strokeIcon("ChevronForward", autoMirror = true) {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.5f, 6.5f); lineTo(15f, 12f); lineTo(9.5f, 17.5f)
            }
        }
    }

    val ChevronBack: ImageVector by lazy {
        // Points left (<) in LTR, automatically mirrors (>) in RTL
        strokeIcon("ChevronBack", autoMirror = true) {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(14.5f, 6.5f); lineTo(9f, 12f); lineTo(14.5f, 17.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 12.5f); lineTo(9.5f, 16.5f); lineTo(18.5f, 7.5f)
            }
        }
    }

    // Qaf's exact open-tray upload/share icon (qaf_gp_2.png bottom right)
    val Share: ImageVector by lazy {
        strokeIcon("Share") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4.5f); lineTo(12f, 14.8f)
                moveTo(8.2f, 8.2f); lineTo(12f, 4.5f); lineTo(15.8f, 8.2f)
                moveTo(5.5f, 13.5f)
                verticalLineTo(18f)
                curveTo(5.5f, 18.8f, 6.2f, 19.5f, 7f, 19.5f)
                horizontalLineTo(17f)
                curveTo(17.8f, 19.5f, 18.5f, 18.8f, 18.5f, 18f)
                verticalLineTo(13.5f)
            }
        }
    }

    // Qaf's exact overlapping rounded-squares copy icon (qaf_gp_2.png bottom left)
    val Copy: ImageVector by lazy {
        strokeIcon("Copy") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.5f, 9.5f)
                horizontalLineTo(18f)
                curveTo(18.8f, 9.5f, 19.5f, 10.2f, 19.5f, 11f)
                verticalLineTo(18f)
                curveTo(19.5f, 18.8f, 18.8f, 19.5f, 18f, 19.5f)
                horizontalLineTo(9.5f)
                curveTo(8.7f, 19.5f, 8f, 18.8f, 8f, 18f)
                verticalLineTo(11f)
                curveTo(8f, 10.2f, 8.7f, 9.5f, 9.5f, 9.5f)
                close()
                moveTo(15.5f, 9.5f)
                verticalLineTo(6f)
                curveTo(15.5f, 5.2f, 14.8f, 4.5f, 14f, 4.5f)
                horizontalLineTo(6f)
                curveTo(5.2f, 4.5f, 4.5f, 5.2f, 4.5f, 6f)
                verticalLineTo(14f)
                curveTo(4.5f, 14.8f, 5.2f, 15.5f, 6f, 15.5f)
                horizontalLineTo(8f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        strokeIcon("Delete") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 7f); lineTo(19.5f, 7f)
                moveTo(9f, 4.5f); lineTo(15f, 4.5f)
                moveTo(6.5f, 7f); lineTo(7.3f, 19.5f); lineTo(16.7f, 19.5f); lineTo(17.5f, 7f)
            }
        }
    }

    // Modern editorial tuning-sliders Settings icon (crisp horizontal rails & precision knobs)
    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Top rail + knob on left
                moveTo(3.8f, 6.5f); lineTo(6.5f, 6.5f)
                moveTo(11.5f, 6.5f); lineTo(20.2f, 6.5f)
                moveTo(9f, 4.2f)
                arcTo(2.3f, 2.3f, 0f, true, true, 8.99f, 4.2f)
                close()
                // Middle rail + knob on right
                moveTo(3.8f, 12f); lineTo(12.5f, 12f)
                moveTo(17.5f, 12f); lineTo(20.2f, 12f)
                moveTo(15f, 9.7f)
                arcTo(2.3f, 2.3f, 0f, true, true, 14.99f, 9.7f)
                close()
                // Bottom rail + knob near center-left
                moveTo(3.8f, 17.5f); lineTo(7.5f, 17.5f)
                moveTo(12.5f, 17.5f); lineTo(20.2f, 17.5f)
                moveTo(10f, 15.2f)
                arcTo(2.3f, 2.3f, 0f, true, true, 9.99f, 15.2f)
                close()
            }
        }
    }

    val EditPencil: ImageVector by lazy {
        strokeIcon("EditPencil") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15.5f, 4.5f)
                lineTo(19.5f, 8.5f)
                lineTo(8.5f, 19.5f)
                horizontalLineTo(4.5f)
                verticalLineTo(15.5f)
                close()
                moveTo(13.2f, 6.8f)
                lineTo(17.2f, 10.8f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        strokeIcon("Minus") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(5.5f, 12f); lineTo(18.5f, 12f)
            }
        }
    }

    val AlignRight: ImageVector by lazy {
        strokeIcon("AlignRight") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
                moveTo(8.5f, 12f); lineTo(19.5f, 12f)
                moveTo(6.5f, 17.5f); lineTo(19.5f, 17.5f)
            }
        }
    }

    val AlignJustify: ImageVector by lazy {
        strokeIcon("AlignJustify") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
                moveTo(4.5f, 12f); lineTo(19.5f, 12f)
                moveTo(4.5f, 17.5f); lineTo(19.5f, 17.5f)
            }
        }
    }

    val ScrollVertical: ImageVector by lazy {
        strokeIcon("ScrollVertical") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4.5f); lineTo(12f, 19.5f)
                moveTo(8.5f, 8f); lineTo(12f, 4.5f); lineTo(15.5f, 8f)
                moveTo(8.5f, 16f); lineTo(12f, 19.5f); lineTo(15.5f, 16f)
            }
        }
    }

    val PagesHorizontal: ImageVector by lazy {
        strokeIcon("PagesHorizontal") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 6f)
                horizontalLineTo(11f)
                verticalLineTo(18f)
                horizontalLineTo(4.5f)
                close()
                moveTo(13f, 6f)
                horizontalLineTo(19.5f)
                verticalLineTo(18f)
                horizontalLineTo(13f)
                close()
            }
        }
    }

    // Sculpted modern acoustic studio headphones with sleek ear-cushions & balanced arch
    val Headphones: ImageVector by lazy {
        strokeIcon("Headphones") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.8f, 14.2f)
                verticalLineTo(12f)
                arcTo(8.2f, 8.2f, 0f, false, true, 20.2f, 12f)
                verticalLineTo(14.2f)
                moveTo(3.8f, 13.6f)
                horizontalLineTo(6.4f)
                curveTo(7.4f, 13.6f, 8.1f, 14.3f, 8.1f, 15.3f)
                verticalLineTo(18f)
                curveTo(8.1f, 19f, 7.4f, 19.7f, 6.4f, 19.7f)
                horizontalLineTo(5.8f)
                curveTo(4.7f, 19.7f, 3.8f, 18.8f, 3.8f, 17.7f)
                close()
                moveTo(20.2f, 13.6f)
                horizontalLineTo(17.6f)
                curveTo(16.6f, 13.6f, 15.9f, 14.3f, 15.9f, 15.3f)
                verticalLineTo(18f)
                curveTo(15.9f, 19f, 16.6f, 19.7f, 17.6f, 19.7f)
                horizontalLineTo(18.2f)
                curveTo(19.3f, 19.7f, 20.2f, 18.8f, 20.2f, 17.7f)
                close()
            }
        }
    }

    // Smooth optical rounded-vertex Play glyph
    val PlayFilled: ImageVector by lazy {
        strokeIcon("PlayFilled") {
            path(fill = strokeColor, pathFillType = PathFillType.NonZero) {
                moveTo(7.4f, 5.8f)
                curveTo(7.4f, 4.9f, 8.4f, 4.3f, 9.2f, 4.8f)
                lineTo(18.6f, 10.9f)
                curveTo(19.4f, 11.4f, 19.4f, 12.6f, 18.6f, 13.1f)
                lineTo(9.2f, 19.2f)
                curveTo(8.4f, 19.7f, 7.4f, 19.1f, 7.4f, 18.2f)
                close()
            }
        }
    }

    // Smooth rounded twin-capsule Pause glyph
    val PauseFilled: ImageVector by lazy {
        strokeIcon("PauseFilled") {
            path(fill = strokeColor, pathFillType = PathFillType.NonZero) {
                moveTo(7.4f, 5f)
                horizontalLineTo(9.4f)
                curveTo(10.1f, 5f, 10.6f, 5.5f, 10.6f, 6.2f)
                verticalLineTo(17.8f)
                curveTo(10.6f, 18.5f, 10.1f, 19f, 9.4f, 19f)
                horizontalLineTo(7.4f)
                curveTo(6.7f, 19f, 6.2f, 18.5f, 6.2f, 17.8f)
                verticalLineTo(6.2f)
                curveTo(6.2f, 5.5f, 6.7f, 5f, 7.4f, 5f)
                close()
                moveTo(14.6f, 5f)
                horizontalLineTo(16.6f)
                curveTo(17.3f, 5f, 17.8f, 5.5f, 17.8f, 6.2f)
                verticalLineTo(17.8f)
                curveTo(17.8f, 18.5f, 17.3f, 19f, 16.6f, 19f)
                horizontalLineTo(14.6f)
                curveTo(13.9f, 19f, 13.4f, 18.5f, 13.4f, 17.8f)
                verticalLineTo(6.2f)
                curveTo(13.4f, 5.5f, 13.9f, 5f, 14.6f, 5f)
                close()
            }
        }
    }

    // Refined editorial Insights icon: ascending rounded signal bars + gentle upward reading trend arc
    val BarChart: ImageVector by lazy {
        strokeIcon("BarChart") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 19.2f); lineTo(5.5f, 14.5f)
                moveTo(10f, 19.2f); lineTo(10f, 11.2f)
                moveTo(14.5f, 19.2f); lineTo(14.5f, 12.8f)
                moveTo(19f, 19.2f); lineTo(19f, 7.8f)
            }
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.45f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.2f, 10.2f)
                lineTo(10f, 6.4f)
                lineTo(14.3f, 8.6f)
                lineTo(19.2f, 4.4f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        strokeIcon("Flame") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12.2f, 3.5f)
                curveTo(12.2f, 7.2f, 17.5f, 9.2f, 17.5f, 14.2f)
                arcTo(5.5f, 5.5f, 0f, false, true, 6.5f, 14.2f)
                curveTo(6.5f, 11.4f, 8.2f, 9.4f, 9.4f, 8f)
                curveTo(9.4f, 10f, 10.6f, 10.8f, 11.2f, 10.8f)
                curveTo(10.6f, 8.4f, 11.2f, 5.8f, 12.2f, 3.5f)
                close()
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        strokeIcon("ChevronUp") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 14.5f); lineTo(12f, 9f); lineTo(17.5f, 14.5f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 9.5f); lineTo(12f, 15f); lineTo(17.5f, 9.5f)
            }
        }
    }

    // Minimalist literary feather quill icon for Author Biography frontispiece
    val FeatherQuill: ImageVector by lazy {
        strokeIcon("FeatherQuill") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.55f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20.2f, 3.8f)
                curveTo(15.5f, 3.8f, 10.6f, 6.2f, 7.6f, 10.4f)
                lineTo(5f, 19f)
                lineTo(13.6f, 16.4f)
                curveTo(17.8f, 13.4f, 20.2f, 8.5f, 20.2f, 3.8f)
                close()
                moveTo(15f, 9f); lineTo(5f, 19f)
                moveTo(16.5f, 13.5f); lineTo(11f, 13.5f)
            }
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4f); lineTo(12f, 15.2f)
                moveTo(7.5f, 11.2f); lineTo(12f, 15.7f); lineTo(16.5f, 11.2f)
                moveTo(5f, 19.2f); lineTo(19f, 19.2f)
            }
        }
    }
}
