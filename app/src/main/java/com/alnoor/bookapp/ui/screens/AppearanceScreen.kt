package com.alnoor.bookapp.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.model.AppLanguage
import com.alnoor.bookapp.domain.model.LibraryMeta
import com.alnoor.bookapp.domain.model.ReaderFontStyle
import com.alnoor.bookapp.domain.model.ReaderSettings
import com.alnoor.bookapp.domain.model.ReaderTextAlign
import com.alnoor.bookapp.domain.model.ReaderTheme
import com.alnoor.bookapp.domain.model.ReadingMode
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafHaptics
import com.alnoor.bookapp.ui.components.QafSlidingSegmentedControl
import com.alnoor.bookapp.ui.components.QafSmoothSliderRow
import com.alnoor.bookapp.ui.components.QafToggleSwitch
import com.alnoor.bookapp.ui.components.SegmentedItem
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily
import com.alnoor.bookapp.ui.theme.UiLatinFontFamily
import com.alnoor.bookapp.ui.theme.fontFamilyFor
import com.alnoor.bookapp.ui.theme.paletteFor

/**
 * Refined Qaf Settings Studio:
 * - Sticky Live RTL Arabic Preview pinned cleanly below the header so every tweak is visible live
 * - 120Hz spring-sliding segmented controls (Language, Reading Mode, Arabic Alignment)
 * - Tactile miniature-page Theme cards with smooth crossfading palette transitions
 * - Visual Font Preview cards showing real Arabic script in each bundled typeface
 * - Custom 120Hz zero-jank monochrome sliders (local live state + committed persistence)
 * - Sleek monochrome spring toggle switch
 */
@Composable
fun AppearanceScreen(
    libraryMeta: LibraryMeta,
    settings: ReaderSettings,
    onBack: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (ReaderTheme) -> Unit,
    onSetReadingMode: (ReadingMode) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onSetFontStyle: (ReaderFontStyle) -> Unit,
    onSetTextAlign: (ReaderTextAlign) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onOpenAuthor: () -> Unit,
    onReplayWelcome: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current

    // Local smooth preview values prevent SharedPreferences churn on every drag frame
    var liveFontSize by remember { mutableFloatStateOf(settings.fontSizeSp) }
    var liveLineHeight by remember { mutableFloatStateOf(settings.lineHeightMultiplier) }
    var previewLatin by remember(settings.language) { mutableStateOf(settings.language == AppLanguage.ENGLISH) }
    LaunchedEffect(settings.fontSizeSp) { liveFontSize = settings.fontSizeSp }
    LaunchedEffect(settings.lineHeightMultiplier) { liveLineHeight = settings.lineHeightMultiplier }

    val animFontSize by animateFloatAsState(
        targetValue = liveFontSize,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 550f),
        label = "prev_fs",
    )
    val animLineHeight by animateFloatAsState(
        targetValue = liveLineHeight,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 550f),
        label = "prev_lh",
    )

    val previewPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(
            modifier = paneModifier
                .background(palette.background)
                .padding(horizontal = 24.dp)
                .padding(top = 6.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.previewLabel,
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = palette.inkMuted,
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.surfaceSubtle)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        listOf(false to "عربي", true to "Latin").forEach { (isLat, lbl) ->
                            val active = previewLatin == isLat
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) palette.accentSoft else Color.Transparent)
                                    .qafBounceClick(pressedScale = 0.94f) {
                                        QafHaptics.tick(context, view)
                                        previewLatin = isLat
                                    }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = lbl,
                                    fontFamily = if (isLat) UiLatinFontFamily else UiArabicFontFamily,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 10.sp,
                                    color = if (active) palette.accent else palette.inkMuted,
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceSubtle)
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${strings.fontLabel(settings.fontStyle)}  ·  ${liveFontSize.toInt()}  ·  ${String.format(java.util.Locale.US, "%.2f×", liveLineHeight)}",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        color = palette.inkSecondary,
                    )
                }
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides if (previewLatin) LayoutDirection.Ltr else LayoutDirection.Rtl
            ) {
                val previewSizeSp = if (previewLatin) (animFontSize - 3.5f).coerceAtLeast(15f) else animFontSize
                val previewLineMult = if (previewLatin) (animLineHeight - 0.35f).coerceAtLeast(1.52f) else animLineHeight
                val previewFont = if (previewLatin) {
                    if (settings.fontStyle == ReaderFontStyle.MODERN) UiLatinFontFamily else EditorialSerifFontFamily
                } else {
                    fontFamilyFor(settings.fontStyle)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.84f,
                                stiffness = 420f,
                            )
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surfaceSubtle)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = if (previewLatin) {
                            "A calm page invites steady contemplation—every word set with balanced measure and unhurried air."
                        } else {
                            "إن سيرة رسول الله ﷺ قد كانت ولا تزال وستظل ميداناً مفتوحاً للتأمل والإلهام."
                        },
                        style = TextStyle(
                            fontFamily = previewFont,
                            fontSize = previewSizeSp.sp,
                            lineHeight = (previewSizeSp * previewLineMult).sp,
                            color = palette.inkPrimary,
                            textDirection = if (previewLatin) TextDirection.Ltr else TextDirection.Rtl,
                            textAlign = when {
                                previewLatin -> TextAlign.Start
                                settings.textAlign == ReaderTextAlign.JUSTIFY -> TextAlign.Justify
                                else -> TextAlign.Right
                            },
                        ),
                        maxLines = if (adaptive.useTwoPaneLayout) 6 else 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = if (adaptive.useTwoPaneLayout) 1040.dp else adaptive.maxFeedWidth)
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Harmonized Editorial Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QafCircleButton(
                icon = BookIcons.BackArrow,
                contentDescription = if (strings.isEnglish) "Back" else "رجوع",
                size = 40.dp,
                iconSize = 19.dp,
                onClick = onBack,
            )

            Text(
                text = strings.settings,
                fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else uiFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = palette.inkPrimary,
            )
        }

        val controlsPane: @Composable (Modifier) -> Unit = { ctrlModifier ->
        Box(modifier = ctrlModifier) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(top = 18.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                // SECTION 1: GENERAL (Language)
                SettingsGroup(title = strings.sectionGeneral) {
                    SettingsBlock(label = strings.language) {
                        QafSlidingSegmentedControl(
                            items = listOf(
                                SegmentedItem(
                                    value = AppLanguage.ENGLISH,
                                    label = AppLanguage.ENGLISH.label,
                                    fontFamily = UiLatinFontFamily,
                                ),
                                SegmentedItem(
                                    value = AppLanguage.ARABIC,
                                    label = AppLanguage.ARABIC.label,
                                    fontFamily = UiArabicFontFamily,
                                ),
                            ),
                            selected = settings.language,
                            onSelect = onSetLanguage,
                        )
                    }
                }

                // SECTION 2: APPEARANCE (2 Clean Theme Modes: Soft White & Full Dark)
                SettingsGroup(title = strings.sectionAppearance) {
                    SettingsBlock(label = strings.theme) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ReaderTheme.entries.forEach { theme ->
                                ThemePreviewCard(
                                    theme = theme,
                                    label = strings.themeLabel(theme),
                                    selected = settings.theme == theme,
                                    onClick = {
                                        QafHaptics.tick(context, view)
                                        onSetTheme(theme)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // SECTION 3: TYPOGRAPHY & READING
                SettingsGroup(title = strings.sectionReading) {
                    // Reading Mode (Scroll vs Full-Book Pages)
                    SettingsBlock(label = strings.readingMode) {
                        QafSlidingSegmentedControl(
                            items = listOf(
                                SegmentedItem(
                                    value = ReadingMode.SCROLL,
                                    label = strings.modeLabel(ReadingMode.SCROLL),
                                    icon = BookIcons.ScrollVertical,
                                ),
                                SegmentedItem(
                                    value = ReadingMode.PAGED,
                                    label = strings.modeLabel(ReadingMode.PAGED),
                                    icon = BookIcons.PagesHorizontal,
                                ),
                            ),
                            selected = settings.readingMode,
                            onSelect = onSetReadingMode,
                        )
                    }

                    // Visual Arabic Font Cards (live script sample per typeface!)
                    SettingsBlock(label = strings.font) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ReaderFontStyle.entries.forEach { style ->
                                FontPreviewCard(
                                    style = style,
                                    label = strings.fontLabel(style),
                                    selected = settings.fontStyle == style,
                                    onClick = {
                                        QafHaptics.tick(context, view)
                                        onSetFontStyle(style)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Smooth 120Hz Text Size Slider
                    QafSmoothSliderRow(
                        label = strings.fontSize,
                        valueText = "${liveFontSize.toInt()} sp",
                        value = liveFontSize,
                        valueRange = 15f..28f,
                        stepSize = 1f,
                        onPreviewValue = { liveFontSize = it },
                        onCommitValue = onSetFontSize,
                    )

                    // Smooth 120Hz Line Spacing Slider
                    QafSmoothSliderRow(
                        label = strings.lineSpacing,
                        valueText = String.format(java.util.Locale.US, "%.2f×", liveLineHeight),
                        value = liveLineHeight,
                        valueRange = 1.50f..2.30f,
                        stepSize = 0.05f,
                        onPreviewValue = { liveLineHeight = it },
                        onCommitValue = onSetLineHeight,
                    )

                    // Arabic Text Alignment
                    SettingsBlock(label = strings.alignment) {
                        QafSlidingSegmentedControl(
                            items = listOf(
                                SegmentedItem(
                                    value = ReaderTextAlign.START,
                                    label = strings.alignLabel(ReaderTextAlign.START),
                                    icon = BookIcons.AlignRight,
                                ),
                                SegmentedItem(
                                    value = ReaderTextAlign.JUSTIFY,
                                    label = strings.alignLabel(ReaderTextAlign.JUSTIFY),
                                    icon = BookIcons.AlignJustify,
                                ),
                            ),
                            selected = settings.textAlign,
                            onSelect = onSetTextAlign,
                        )
                    }
                }

                // SECTION 4: DISPLAY
                SettingsGroup(title = strings.sectionDisplay) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .qafBounceClick(
                                pressedScale = 0.99f,
                                onClick = {
                                    QafHaptics.tick(context, view)
                                    onSetKeepScreenOn(!settings.keepScreenOn)
                                },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.keepScreenOn,
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = palette.inkPrimary,
                            )
                            Text(
                                text = strings.keepScreenOnDesc,
                                fontFamily = uiFont,
                                fontSize = 12.sp,
                                color = palette.inkMuted,
                            )
                        }
                        QafToggleSwitch(
                            checked = settings.keepScreenOn,
                            onCheckedChange = onSetKeepScreenOn,
                        )
                    }
                }

                // About the Author Link Row (borderless tonal card)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surfaceSubtle)
                        .qafBounceClick(pressedScale = 0.98f) {
                            QafHaptics.tick(context, view)
                            onOpenAuthor()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = BookIcons.FeatherQuill,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = strings.aboutAuthor,
                                fontFamily = uiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = palette.inkPrimary,
                            )
                            Text(
                                text = "${strings.authorDisplay} · 1941–2024",
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                color = palette.inkMuted,
                            )
                        }
                    }
                    Icon(
                        imageVector = BookIcons.ChevronForward,
                        contentDescription = strings.aboutAuthor,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }

                // Quiet Replay Welcome Tour Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surfaceSubtle)
                        .qafBounceClick(pressedScale = 0.98f) {
                            QafHaptics.tick(context, view)
                            onReplayWelcome()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = BookIcons.BookOpen,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = if (strings.isEnglish) "Welcome Showcase" else "جولة الترحيب",
                                fontFamily = uiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = palette.inkPrimary,
                            )
                            Text(
                                text = if (strings.isEnglish) "Replay the 3D landing experience" else "إعادة عرض شاشة الترحيب التفاعلية",
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                color = palette.inkMuted,
                            )
                        }
                    }
                    Icon(
                        imageVector = BookIcons.ChevronForward,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }

                // Quiet Library Footer
                Text(
                    text = "${strings.libraryTitle}  ·  ${strings.libraryCountLabel(libraryMeta.totalBooks, libraryMeta.availableBooks)}",
                    fontFamily = uiFont,
                    fontSize = 11.sp,
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }

            // Subtle top scroll dissolve fade
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(12.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.background, Color.Transparent),
                        )
                    ),
            )
        }
        }

        if (adaptive.useTwoPaneLayout) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                previewPane(Modifier.weight(0.42f))
                controlsPane(Modifier.weight(0.58f).fillMaxSize())
            }
        } else {
            previewPane(Modifier.fillMaxWidth())
            controlsPane(Modifier.weight(1f).fillMaxWidth())
        }
    }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = title,
            fontFamily = uiFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = if (strings.isEnglish) 0.8.sp else 0.sp,
            color = palette.inkMuted,
        )
        content()
    }
}

@Composable
private fun SettingsBlock(
    label: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = label,
            fontFamily = uiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = palette.inkPrimary,
        )
        content()
    }
}

/**
 * Tactile miniature-page theme card showing live ink contrast & animated selection ring.
 */
@Composable
private fun ThemePreviewCard(
    theme: ReaderTheme,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    val swatch = paletteFor(theme)

    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "th_bw",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.inkPrimary else palette.cardBorder,
        animationSpec = tween(180),
        label = "th_bc",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(16.dp))
                .qafBounceClick(pressedScale = 0.96f, onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            color = swatch.background,
            border = BorderStroke(borderWidth, borderColor),
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                // Spacious miniature page mockup for Soft White / Full Dark
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "النور",
                        style = TextStyle(
                            fontFamily = UiArabicFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = swatch.inkPrimary,
                            textDirection = TextDirection.Rtl,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(swatch.inkSecondary.copy(alpha = 0.45f)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(swatch.inkMuted.copy(alpha = 0.35f)),
                    )
                }

                // Crisp selection check badge
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(swatch.inkPrimary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = BookIcons.Check,
                            contentDescription = null,
                            tint = swatch.background,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = label,
            fontFamily = uiFont,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 12.sp,
            color = if (selected) palette.inkPrimary else palette.inkSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Tactile visual font selector showing an actual Arabic word rendered in each typeface.
 */
@Composable
private fun FontPreviewCard(
    style: ReaderFontStyle,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current

    val bg by animateColorAsState(
        targetValue = if (selected) palette.surfaceElevated else palette.surface,
        animationSpec = tween(180),
        label = "f_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.inkPrimary else Color.Transparent,
        animationSpec = tween(180),
        label = "f_bdr",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 1.6.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "f_bw",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
            .qafBounceClick(pressedScale = 0.95f, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "النور",
            style = TextStyle(
                fontFamily = fontFamilyFor(style),
                fontSize = 18.sp,
                color = if (selected) palette.inkPrimary else palette.inkSecondary,
                textDirection = TextDirection.Rtl,
            ),
        )
        Text(
            text = label,
            fontFamily = uiFont,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 11.sp,
            color = if (selected) palette.inkPrimary else palette.inkMuted,
        )
    }
}
