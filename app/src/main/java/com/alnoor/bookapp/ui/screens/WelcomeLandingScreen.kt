package com.alnoor.bookapp.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.model.AppLanguage
import com.alnoor.bookapp.domain.model.ReaderSettings
import com.alnoor.bookapp.domain.model.ReaderTheme
import com.alnoor.bookapp.ui.components.AnimatedCalligraphyFlourish
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.InteractiveEditorial3DCanvas
import com.alnoor.bookapp.ui.components.KineticEditorialHeadline
import com.alnoor.bookapp.ui.components.QafHaptics
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily
import com.alnoor.bookapp.ui.theme.UiLatinFontFamily
import com.alnoor.bookapp.ui.theme.paletteFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class LandingSlideSpec(
    val eyebrowEn: String,
    val eyebrowAr: String,
    val headlineEn: String,
    val accentEn: String,
    val headlineAr: String,
    val accentAr: String,
    val bodyEn: String,
    val bodyAr: String,
)

private val LANDING_SLIDES = listOf(
    LandingSlideSpec(
        eyebrowEn = "COLLECTED WORKS · 84 EDITIONS",
        eyebrowAr = "الأعمال الكاملة · ٨٤ إصداراً",
        headlineEn = "A quiet sanctuary for timeless reading",
        accentEn = "sanctuary",
        headlineAr = "ملاذٌ هادئ لقراءةٍ عميقةٍ بلا تشتيت",
        accentAr = "هادئ",
        bodyEn = "Explore the complete Arabic, Turkish, and global works of M. Fethullah Gülen in a calm, distraction-free print edition. Spin the 3D folio above.",
        bodyAr = "تصفّح المؤلفات العربية والتركية والعالمية للأستاذ محمد فتح الله كولن بتصميم ورقي هادئ مريح للعين. يمكنك تدوير الكتاب ثلاثي الأبعاد بالأعلى.",
    ),
    LandingSlideSpec(
        eyebrowEn = "SYNCHRONIZED STUDIO AUDIO",
        eyebrowAr = "صوتٌ متزامن مع النص",
        headlineEn = "Read and listen in one seamless breath",
        accentEn = "seamless",
        headlineAr = "اقرأ واستمع في نَفَسٍ واحد متناغم",
        accentAr = "متناغم",
        bodyEn = "Word-synced narration follows your page smoothly with background lock-screen controls, instant paragraph seek, and zero stutter.",
        bodyAr = "تسجيلات صوتية متزامنة مع الفقرات بدقة عالية، مع تحكم في الخلفية وشاشة القفل وانتقال فوري لأي فقرة.",
    ),
    LandingSlideSpec(
        eyebrowEn = "PRIVATE & OFFLINE BY DESIGN",
        eyebrowAr = "خصوصية تامة وقراءة دون إنترنت",
        headlineEn = "Highlight phrases, take notes, stay offline",
        accentEn = "phrases,",
        headlineAr = "ظلّل عباراتك ودوّن تأملاتك بحرية تامة",
        accentAr = "تأملاتك",
        bodyEn = "Zero accounts, zero tracking. Long-press any word to sweep organic ink highlights, write reflections locally on your device, and save full books offline.",
        bodyAr = "بلا حسابات ولا تتبّع. اضغط مطولاً على أي كلمة لتظليل العبارات وكتابة ملاحظاتك محلياً على جهازك وحفظ الكتب كاملة دون إنترنت.",
    ),
    LandingSlideSpec(
        eyebrowEn = "MAKE IT YOURS",
        eyebrowAr = "هيّئ مجلس قراءتك",
        headlineEn = "Choose your language and paper calm",
        accentEn = "calm",
        headlineAr = "اختر لغتك ومظهر الورق المريح لك",
        accentAr = "المريح",
        bodyEn = "Switch anytime in Settings. Everything is ready—no sign-in required.",
        bodyAr = "يمكنك التعديل في أي وقت من الإعدادات. كل شيء جاهز دون الحاجة لتسجيل دخول.",
    ),
)

/**
 * Crisp ~1.15s signature brand splash for returning launches:
 * Renders the rotating 3D open folio emblem, kinetic author wordmark, and hand-drawn brass calligraphy
 * flourish while the catalog warms silently underneath.
 */
@Composable
fun EditorialBrandSplashOverlay(
    onFinished: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val isRtl = !strings.isEnglish

    val exitAlpha = remember { Animatable(1f) }
    val subtitleAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            delay(280L)
            subtitleAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        delay(1080L)
        exitAlpha.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            InteractiveEditorial3DCanvas(
                sceneIndex = 0,
                enableTouchOrbit = false,
                modifier = Modifier.size(210.dp),
            )

            KineticEditorialHeadline(
                text = strings.authorDisplay,
                accentWord = null,
                triggerKey = "brand_splash",
                fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else LiteraryArabicFontFamily,
                fontSize = if (strings.isEnglish) 27.sp else 30.sp,
                lineHeight = if (strings.isEnglish) 34.sp else 40.sp,
                isRtl = isRtl,
                centered = true,
            )

            AnimatedCalligraphyFlourish(
                triggerKey = "brand_splash",
                width = 112.dp,
            )

            Text(
                text = if (strings.isEnglish) "Collected Works" else "المكتبة الرقمية الشاملة",
                fontFamily = uiFont,
                fontSize = 13.sp,
                letterSpacing = if (strings.isEnglish) 1.4.sp else 0.sp,
                color = palette.inkSecondary,
                modifier = Modifier.graphicsLayer { alpha = subtitleAlpha.value },
            )
        }
    }
}

/**
 * First-Time User Cinematic 3D + Editorial Doodle Landing Page:
 * - Real-time interactive 3D Three.js-style sculptural canvas (touch & spin in 3D!) + PathMeasure doodles
 * - Staggered 3D perspective kinetic headlines with hand-drawn brass underline
 * - Live Language (English / العربية) & Paper Theme (Soft White / Full Dark) instant setup on Slide 4
 * - Fully adaptive: stacked vertical editorial layout on phones, bespoke 2-pane composition on tablets
 */
@Composable
fun FirstTimeLandingScreen(
    settings: ReaderSettings,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (ReaderTheme) -> Unit,
    onComplete: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { LANDING_SLIDES.size })
    val activePage = pagerState.currentPage
    val isLastPage = activePage == LANDING_SLIDES.lastIndex
    val isRtlUi = !strings.isEnglish

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (adaptive.useTwoPaneLayout) 1140.dp else 580.dp)
                .fillMaxSize()
                .padding(horizontal = adaptive.horizontalPadding),
        ) {
            // 1. Quiet Top Brand & Skip Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = BookIcons.FeatherQuill,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.authorDisplay,
                        fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else LiteraryArabicFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.inkPrimary,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Instant Language pill right in top corner so Arabic/English readers feel at home immediately!
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.surfaceSubtle)
                            .qafBounceClick(pressedScale = 0.94f) {
                                QafHaptics.tick(context, view)
                                val next = if (settings.language == AppLanguage.ENGLISH) AppLanguage.ARABIC else AppLanguage.ENGLISH
                                onSetLanguage(next)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = if (strings.isEnglish) "العربية" else "EN",
                            fontFamily = if (strings.isEnglish) UiArabicFontFamily else UiLatinFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.accent,
                        )
                    }

                    if (!isLastPage) {
                        Text(
                            text = if (strings.isEnglish) "Skip" else "تخطي",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = palette.inkMuted,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    QafHaptics.tick(context, view)
                                    onComplete()
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // 2. Main Responsive Stage: 2-Pane Cinematic Layout on Tablets | Vertical Full-Bleed on Phones
            if (adaptive.useTwoPaneLayout) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left 52%: Interactive 3D Sculptural & Doodle Canvas
                    Box(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        InteractiveEditorial3DCanvas(
                            sceneIndex = activePage,
                            enableTouchOrbit = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp),
                        )
                    }

                    // Right 48%: Swipable Kinetic Typography + Setup Controls
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight(),
                    ) { page ->
                        LandingCopyAndSetupColumn(
                            page = page,
                            isCurrentPage = page == activePage,
                            settings = settings,
                            isRtlUi = isRtlUi,
                            centered = false,
                            onSetLanguage = onSetLanguage,
                            onSetTheme = onSetTheme,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            } else {
                // Phone & Medium Portrait: Upper Interactive 3D Canvas + Lower Swipable Editorial Copy
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.50f),
                    contentAlignment = Alignment.Center,
                ) {
                    InteractiveEditorial3DCanvas(
                        sceneIndex = activePage,
                        enableTouchOrbit = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.50f),
                ) { page ->
                    LandingCopyAndSetupColumn(
                        page = page,
                        isCurrentPage = page == activePage,
                        settings = settings,
                        isRtlUi = isRtlUi,
                        centered = true,
                        onSetLanguage = onSetLanguage,
                        onSetTheme = onSetTheme,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // 3. Bottom Navigation Strip: Organic Animated Progress Dots + Sculpted Primary CTA Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Organic Pill Page Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(LANDING_SLIDES.size) { idx ->
                        val selected = idx == activePage
                        val dotW by animateDpAsState(
                            targetValue = if (selected) 26.dp else 7.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "landing_dot_$idx",
                        )
                        Box(
                            modifier = Modifier
                                .width(dotW)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(if (selected) palette.accent else palette.divider)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    QafHaptics.tick(context, view)
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                },
                        )
                    }
                }

                QafPrimaryCapsule(
                    label = if (isLastPage) {
                        if (strings.isEnglish) "Enter Library" else "دخول المكتبة"
                    } else {
                        if (strings.isEnglish) "Continue" else "التالي"
                    },
                    onClick = {
                        QafHaptics.navClick(context, view)
                        if (isLastPage) {
                            onComplete()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(activePage + 1) }
                        }
                    },
                    height = 48.dp,
                    modifier = Modifier.widthIn(min = 148.dp),
                )
            }
        }
    }
}

@Composable
private fun LandingCopyAndSetupColumn(
    page: Int,
    isCurrentPage: Boolean,
    settings: ReaderSettings,
    isRtlUi: Boolean,
    centered: Boolean,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (ReaderTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current
    val view = LocalView.current
    val slide = LANDING_SLIDES[page]

    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (strings.isEnglish) slide.eyebrowEn else slide.eyebrowAr,
            fontFamily = uiFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = if (strings.isEnglish) 1.3.sp else 0.sp,
            color = palette.audioAccent,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )

        Spacer(Modifier.height(10.dp))

        KineticEditorialHeadline(
            text = if (strings.isEnglish) slide.headlineEn else slide.headlineAr,
            accentWord = if (strings.isEnglish) slide.accentEn else slide.accentAr,
            triggerKey = if (isCurrentPage) "slide_${page}_${strings.isEnglish}" else "idle_$page",
            fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else LiteraryArabicFontFamily,
            fontSize = if (strings.isEnglish) 27.sp else 29.sp,
            lineHeight = if (strings.isEnglish) 35.sp else 41.sp,
            isRtl = isRtlUi,
            centered = centered,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))

        AnimatedContent(
            targetState = if (strings.isEnglish) slide.bodyEn else slide.bodyAr,
            transitionSpec = {
                (fadeIn(tween(340)) + slideInVertically(tween(340)) { it / 4 }) togetherWith fadeOut(tween(150))
            },
            label = "landing_body_$page",
        ) { body ->
            Text(
                text = body,
                style = TextStyle(
                    fontFamily = uiFont,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    color = palette.inkSecondary,
                    textDirection = if (isRtlUi) TextDirection.Rtl else TextDirection.Ltr,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                ),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
            )
        }

        // Slide 4: Live Interactive Paper Theme & Language Choice (instant zero-friction personalization!)
        if (page == LANDING_SLIDES.lastIndex) {
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReaderTheme.entries.forEach { theme ->
                    val swatch = paletteFor(theme)
                    val selected = settings.theme == theme
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(swatch.surfaceSubtle)
                            .border(
                                width = if (selected) 2.dp else 0.85.dp,
                                color = if (selected) palette.accent else palette.divider,
                                shape = RoundedCornerShape(18.dp),
                            )
                            .qafBounceClick(pressedScale = 0.96f) {
                                QafHaptics.tick(context, view)
                                onSetTheme(theme)
                            }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(swatch.background)
                                .border(1.dp, swatch.divider, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = BookIcons.Check,
                                    contentDescription = null,
                                    tint = swatch.accent,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                        Text(
                            text = strings.themeLabel(theme),
                            fontFamily = uiFont,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = swatch.inkPrimary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppLanguage.entries.forEach { lang ->
                    val selected = settings.language == lang
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) palette.accentSoft else palette.surfaceSubtle)
                            .qafBounceClick(pressedScale = 0.96f) {
                                QafHaptics.tick(context, view)
                                onSetLanguage(lang)
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = lang.label,
                            fontFamily = if (lang == AppLanguage.ARABIC) UiArabicFontFamily else UiLatinFontFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (selected) palette.accent else palette.inkSecondary,
                        )
                    }
                }
            }
        }
    }
}
