package com.alnoor.bookapp.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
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

val EditorialSerifFontFamily: FontFamily = FontFamily.Serif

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

/**
 * Editorial Bookbindery Palette:
 * Preserves the crisp museum-paper & obsidian monochrome gallery canvas while introducing two
 * restrained, high-craft chromatic accents inspired by classical bookbinding:
 *  - Primary Reading Accent: Deep Cypress Emerald (`#1C4D3E` Light / `#52B394` Dark)
 *  - Secondary Audio & Gilding Accent: Burnished Antique Brass (`#A67122` Light / `#E0B05B` Dark)
 */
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
    val audioAccent: Color,
    val audioSurface: Color,
    val audioBorder: Color,
    val audioFocusFill: Color,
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
        HighlightColor.SAGE -> Color(0xFF3E8E6B)
        HighlightColor.SKY -> Color(0xFF4782B8)
        HighlightColor.ROSE -> Color(0xFFC25E70)
    }
}

/**
 * 1. Soft White — serene warm daylight paper (#FAF9F5), glare-free charcoal ink (#1A1B1E),
 *    Deep Cypress Emerald primary reading accent, and subtle Burnished Brass audio cues.
 */
private val QafSoftWhitePalette = EditorialPalette(
    isDark = false,
    background = Color(0xFFFAF9F5),
    surface = Color(0xFFF0EEE7),
    surfaceSubtle = Color(0xFFF4F2EC),
    surfaceElevated = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE3E0D7),
    inkPrimary = Color(0xFF1A1B1E),
    inkSecondary = Color(0xFF4F525A),
    inkMuted = Color(0xFF7B7E87),
    ctaContainer = Color(0xFF1C4D3E),
    ctaContent = Color(0xFFFAF9F5),
    accent = Color(0xFF1C4D3E),
    accentSoft = Color(0xFFE8F1ED),
    audioAccent = Color(0xFF9F6D22),
    audioSurface = Color(0xFFF6F1E6),
    audioBorder = Color(0xFFE8DCC4),
    audioFocusFill = Color(0x101C4D3E),
    quranInk = Color(0xFF141518),
    quranUnderline = Color(0xFFC8A96B),
    divider = Color(0xFFEBE8DF),
    chromeBg = Color(0xF5FAF9F5),
    patternTint = Color(0xFFECEAE3),
    highlightGold = Color(0x2EE2B142),
    highlightSage = Color(0x283E8E6B),
    highlightSky = Color(0x285090C8),
    highlightRose = Color(0x28D0687C),
    danger = Color(0xFFC43232),
)

/**
 * 2. Full Dark — calm deep obsidian canvas (#0E0F12) with zero-halation soft alabaster ink (#E6E7EB),
 *    Luminous Jade reading accent, and Warm Gilded Amber audio cues.
 */
private val QafFullDarkPalette = EditorialPalette(
    isDark = true,
    background = Color(0xFF0E0F12),
    surface = Color(0xFF1B1D22),
    surfaceSubtle = Color(0xFF14161A),
    surfaceElevated = Color(0xFF181A1F),
    cardBorder = Color(0xFF282B33),
    inkPrimary = Color(0xFFE6E7EB),
    inkSecondary = Color(0xFFA8ABB5),
    inkMuted = Color(0xFF767A87),
    ctaContainer = Color(0xFF236651),
    ctaContent = Color(0xFFF5FAF8),
    accent = Color(0xFF5EC2A3),
    accentSoft = Color(0xFF162923),
    audioAccent = Color(0xFFDFB262),
    audioSurface = Color(0xFF1D1A14),
    audioBorder = Color(0xFF362E1F),
    audioFocusFill = Color(0x1A5EC2A3),
    quranInk = Color(0xFFF2F3F6),
    quranUnderline = Color(0xFF6B5936),
    divider = Color(0xFF20222A),
    chromeBg = Color(0xF50E0F12),
    patternTint = Color(0xFF17191E),
    highlightGold = Color(0x30D9A53B),
    highlightSage = Color(0x2E469B72),
    highlightSky = Color(0x2E4C88BE),
    highlightRose = Color(0x2EC26174),
    danger = Color(0xFFF26868),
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
    val accent by animateColorAsState(target.accent, spec, label = "t_acc")
    val accentSoft by animateColorAsState(target.accentSoft, spec, label = "t_accs")
    val audioAccent by animateColorAsState(target.audioAccent, spec, label = "t_aud")
    val audioSurface by animateColorAsState(target.audioSurface, spec, label = "t_auds")
    val audioBorder by animateColorAsState(target.audioBorder, spec, label = "t_audb")
    val audioFocusFill by animateColorAsState(target.audioFocusFill, spec, label = "t_audf")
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
        accent = accent,
        accentSoft = accentSoft,
        audioAccent = audioAccent,
        audioSurface = audioSurface,
        audioBorder = audioBorder,
        audioFocusFill = audioFocusFill,
        divider = divider,
        patternTint = patternTint,
    )

    val strings = com.alnoor.bookapp.ui.stringsFor(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val direction = if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl
    val uiFont = if (isEnglish) UiLatinFontFamily else UiArabicFontFamily

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth.value
        val heightDp = maxHeight.value
        val adaptive = remember(widthDp, heightDp) {
            computeAdaptiveLayout(widthDp, heightDp)
        }
        CompositionLocalProvider(
            LocalEditorialPalette provides animatedPalette,
            LocalUiStrings provides strings,
            LocalUiFontFamily provides uiFont,
            LocalLayoutDirection provides direction,
            LocalAdaptiveLayout provides adaptive,
            content = content,
        )
    }
}
