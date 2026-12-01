package com.alnoor.bookapp.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.alnoor.bookapp.R
import com.alnoor.bookapp.domain.model.AppLanguage
import com.alnoor.bookapp.domain.model.HighlightColor
import com.alnoor.bookapp.domain.model.ReaderFontStyle
import com.alnoor.bookapp.domain.model.ReaderTheme

val UiLatinFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

val UiArabicFontFamily = FontFamily(
    Font(R.font.readex_pro_regular, FontWeight.Normal),
    Font(R.font.readex_pro_medium, FontWeight.Medium),
    Font(R.font.readex_pro_semibold, FontWeight.SemiBold),
    Font(R.font.readex_pro_bold, FontWeight.Bold),
)

val EditorialNaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic_regular, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic_medium, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic_bold, FontWeight.Bold),
)

val LiteraryArabicFontFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_regular, FontWeight.Medium),
    Font(R.font.amiri_bold, FontWeight.SemiBold),
    Font(R.font.amiri_bold, FontWeight.Bold),
)

@Immutable
data class EditorialPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceElevated: Color,
    val cardBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val ctaContainer: Color,
    val ctaContent: Color,
    val accent: Color,
    val accentSoft: Color,
    val quranInk: Color,
    val quranUnderline: Color,
    val divider: Color,
    val chromeBg: Color,
    val patternTint: Color,
    val highlightGold: Color,
    val highlightSage: Color,
    val highlightSky: Color,
    val highlightRose: Color,
    val danger: Color,
) {
    fun highlightFill(color: HighlightColor): Color = when (color) {
        HighlightColor.GOLD -> highlightGold
        HighlightColor.SAGE -> highlightSage
        HighlightColor.SKY -> highlightSky
        HighlightColor.ROSE -> highlightRose
    }

    fun highlightSwatch(color: HighlightColor): Color = when (color) {
        HighlightColor.GOLD -> Color(0xFFD9A53B)
        HighlightColor.SAGE -> Color(0xFF43946E)
        HighlightColor.SKY -> Color(0xFF4782B8)
        HighlightColor.ROSE -> Color(0xFFC25E70)
    }
}

/**
 * 1. Soft White — comfortable eye-friendly off-white Qaf light canvas (#FAFAFA) with crisp charcoal ink.
 */
private val QafSoftWhitePalette = EditorialPalette(
    isDark = false,
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFEEEEF1),
    surfaceSubtle = Color(0xFFF4F4F6),
    surfaceElevated = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE5E5EA),
    inkPrimary = Color(0xFF161618),
    inkSecondary = Color(0xFF6B6B74),
    inkMuted = Color(0xFF9A9AA4),
    ctaContainer = Color(0xFF18181B),
    ctaContent = Color(0xFFFFFFFF),
    accent = Color(0xFF18181B),
    accentSoft = Color(0xFFEEEEF1),
    quranInk = Color(0xFF121214),
    quranUnderline = Color(0xFFC4C4CC),
    divider = Color(0xFFEBEBEF),
    chromeBg = Color(0xF8FAFAFA),
    patternTint = Color(0xFFEAEAEF),
    highlightGold = Color(0x38ECC05F),
    highlightSage = Color(0x2E56AD82),
    highlightSky = Color(0x2E5C98CF),
    highlightRose = Color(0x2ED47284),
    danger = Color(0xFFD63636),
)

/**
 * 2. Full Dark — deep OLED-grade pure dark canvas (#050507) with crisp, glare-free off-white ink.
 */
private val QafFullDarkPalette = EditorialPalette(
    isDark = true,
    background = Color(0xFF050507),
    surface = Color(0xFF16161A),
    surfaceSubtle = Color(0xFF0E0E12),
    surfaceElevated = Color(0xFF121216),
    cardBorder = Color(0xFF23232A),
    inkPrimary = Color(0xFFF2F2F5),
    inkSecondary = Color(0xFF9A9AA5),
    inkMuted = Color(0xFF63636F),
    ctaContainer = Color(0xFFF2F2F5),
    ctaContent = Color(0xFF050507),
    accent = Color(0xFFF2F2F5),
    accentSoft = Color(0xFF1B1B20),
    quranInk = Color(0xFFFAFAFC),
    quranUnderline = Color(0xFF383842),
    divider = Color(0xFF1B1B20),
    chromeBg = Color(0xF8050507),
    patternTint = Color(0xFF141418),
    highlightGold = Color(0x3AD19E36),
    highlightSage = Color(0x3343946D),
    highlightSky = Color(0x334781B5),
    highlightRose = Color(0x33BA5B6D),
    danger = Color(0xFFEF6464),
)

fun paletteFor(theme: ReaderTheme): EditorialPalette = when (theme) {
    ReaderTheme.SOFT_WHITE -> QafSoftWhitePalette
    ReaderTheme.FULL_DARK -> QafFullDarkPalette
}

fun fontFamilyFor(style: ReaderFontStyle): FontFamily = when (style) {
    ReaderFontStyle.NASKH -> EditorialNaskhFontFamily
    ReaderFontStyle.MODERN -> UiArabicFontFamily
    ReaderFontStyle.AMIRI -> LiteraryArabicFontFamily
}

val LocalEditorialPalette = staticCompositionLocalOf { QafSoftWhitePalette }
val LocalUiStrings = staticCompositionLocalOf { com.alnoor.bookapp.ui.stringsFor(AppLanguage.ENGLISH) }
val LocalUiFontFamily = staticCompositionLocalOf { UiLatinFontFamily }

@Composable
fun AlNoorTheme(
    readerTheme: ReaderTheme,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit,
) {
    val target = paletteFor(readerTheme)
    val spec = tween<Color>(durationMillis = 240, easing = FastOutSlowInEasing)

    val background by animateColorAsState(target.background, spec, label = "t_bg")
    val surface by animateColorAsState(target.surface, spec, label = "t_surf")
    val surfaceSubtle by animateColorAsState(target.surfaceSubtle, spec, label = "t_sub")
    val surfaceElevated by animateColorAsState(target.surfaceElevated, spec, label = "t_elev")
    val cardBorder by animateColorAsState(target.cardBorder, spec, label = "t_bdr")
    val inkPrimary by animateColorAsState(target.inkPrimary, spec, label = "t_ink1")
    val inkSecondary by animateColorAsState(target.inkSecondary, spec, label = "t_ink2")
    val inkMuted by animateColorAsState(target.inkMuted, spec, label = "t_ink3")
    val ctaContainer by animateColorAsState(target.ctaContainer, spec, label = "t_cta")
    val ctaContent by animateColorAsState(target.ctaContent, spec, label = "t_ctac")
    val divider by animateColorAsState(target.divider, spec, label = "t_div")
    val patternTint by animateColorAsState(target.patternTint, spec, label = "t_pat")

    val animatedPalette = target.copy(
        background = background,
        surface = surface,
        surfaceSubtle = surfaceSubtle,
        surfaceElevated = surfaceElevated,
        cardBorder = cardBorder,
        inkPrimary = inkPrimary,
        inkSecondary = inkSecondary,
        inkMuted = inkMuted,
        ctaContainer = ctaContainer,
        ctaContent = ctaContent,
        accent = inkPrimary,
        accentSoft = surface,
        divider = divider,
        patternTint = patternTint,
    )

    val strings = com.alnoor.bookapp.ui.stringsFor(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val direction = if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl
    val uiFont = if (isEnglish) UiLatinFontFamily else UiArabicFontFamily

    CompositionLocalProvider(
        LocalEditorialPalette provides animatedPalette,
        LocalUiStrings provides strings,
        LocalUiFontFamily provides uiFont,
        LocalLayoutDirection provides direction,
        content = content,
    )
}
