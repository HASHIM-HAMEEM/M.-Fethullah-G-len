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

    val BookOpen: ImageVector by lazy {
        strokeIcon("BookOpen") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2.5f, 5.5f)
                curveTo(5.5f, 4f, 9f, 4f, 12f, 6f)
                curveTo(15f, 4f, 18.5f, 4f, 21.5f, 5.5f)
                verticalLineTo(18.5f)
                curveTo(18.5f, 17f, 15f, 17f, 12f, 19f)
                curveTo(9f, 17f, 5.5f, 17f, 2.5f, 18.5f)
                close()
                moveTo(12f, 6f)
                verticalLineTo(19f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(11f, 4.5f)
                arcTo(6.5f, 6.5f, 0f, true, true, 10.99f, 4.5f)
                close()
                moveTo(19.5f, 19.5f)
                lineTo(15.8f, 15.8f)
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

    val BookmarkOutline: ImageVector by lazy {
        strokeIcon("BookmarkOutline") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 4f)
                horizontalLineTo(17.5f)
                verticalLineTo(20f)
                lineTo(12f, 16.2f)
                lineTo(6.5f, 20f)
                close()
            }
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        strokeIcon("BookmarkFilled") {
            path(fill = strokeColor, pathFillType = PathFillType.NonZero) {
                moveTo(6.5f, 3.8f)
                horizontalLineTo(17.5f)
                verticalLineTo(20.5f)
                lineTo(12f, 16.5f)
                lineTo(6.5f, 20.5f)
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

    // Minimal monochrome sliders/settings icon matching Qaf's 1.65dp thin-stroke language
    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Top rail + knob
                moveTo(4f, 7f); lineTo(13f, 7f)
                moveTo(17f, 7f); lineTo(20f, 7f)
                moveTo(15f, 5f)
                arcTo(2f, 2f, 0f, true, true, 14.99f, 5f)
                close()
                // Middle rail + knob
                moveTo(4f, 12f); lineTo(7f, 12f)
                moveTo(11f, 12f); lineTo(20f, 12f)
                moveTo(9f, 10f)
                arcTo(2f, 2f, 0f, true, true, 8.99f, 10f)
                close()
                // Bottom rail + knob
                moveTo(4f, 17f); lineTo(14f, 17f)
                moveTo(18f, 17f); lineTo(20f, 17f)
                moveTo(16f, 15f)
                arcTo(2f, 2f, 0f, true, true, 15.99f, 15f)
                close()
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
}
