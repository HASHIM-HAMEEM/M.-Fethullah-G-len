package com.alnoor.bookapp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive Three.js-inspired 3D sculptural hero canvas + progressive hand-drawn ink doodles.
 *
 * - Runs at native 120Hz via [withFrameNanos] with zero allocations of particle clouds.
 * - Supports live touch-drag 3D orbiting with smooth spring-back inertia.
 * - Morphs cleanly across landing scenes:
 *   - `0`: Sculpted 3D Open Folio Book + Celestial Rub-el-Hizb Halo + Ink Quill Doodles
 *   - `1`: Parametric 3D Harmonic Acoustic Wave Ribbon + Audio Ripple Doodles
 *   - `2`: 3D Floating Bookmark Prism + 4-Color Highlight Ribbon Doodles
 *   - `3`: Calm Sanctuary Open Book + Luminous Constellation + Calligraphy Flourish
 */
@Composable
fun InteractiveEditorial3DCanvas(
    sceneIndex: Int,
    enableTouchOrbit: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val scope = rememberCoroutineScope()

    val particles = remember { Editorial3DSceneEngine.generateFibonacciParticles(56) }
    var timeSec by remember { mutableFloatStateOf(0f) }

    // Interactive Three.js OrbitControls-style user drag offsets with smooth spring return
    val userYaw = remember { Animatable(0f) }
    val userPitch = remember { Animatable(0f) }

    // Progressive PathMeasure doodle ink-drawing progress re-triggered smoothly per scene
    val doodleProgress = remember { Animatable(0f) }
    val sceneScale = remember { Animatable(0.86f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                timeSec = ((now - startNanos) / 1_000_000_000.0).toFloat()
            }
        }
    }

    LaunchedEffect(sceneIndex) {
        doodleProgress.snapTo(0f)
        sceneScale.snapTo(0.88f)
        launch {
            doodleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            )
        }
        launch {
            sceneScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
    }

    val touchModifier = if (enableTouchOrbit) {
        Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = {
                    scope.launch {
                        userYaw.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 120f))
                    }
                    scope.launch {
                        userPitch.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 120f))
                    }
                },
                onDragCancel = {
                    scope.launch {
                        userYaw.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 120f))
                    }
                    scope.launch {
                        userPitch.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 120f))
                    }
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    scope.launch {
                        userYaw.snapTo((userYaw.value + dragAmount.x * 0.0085f).coerceIn(-1.45f, 1.45f))
                        userPitch.snapTo((userPitch.value - dragAmount.y * 0.0075f).coerceIn(-0.95f, 0.95f))
                    }
                },
            )
        }
    } else {
        Modifier
    }

    val highlightColors = remember(palette.isDark) {
        listOf(
            palette.highlightSwatch(com.alnoor.bookapp.domain.model.HighlightColor.GOLD),
            palette.highlightSwatch(com.alnoor.bookapp.domain.model.HighlightColor.SAGE),
            palette.highlightSwatch(com.alnoor.bookapp.domain.model.HighlightColor.SKY),
            palette.highlightSwatch(com.alnoor.bookapp.domain.model.HighlightColor.ROSE),
        )
    }

    Box(
        modifier = modifier.then(touchModifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val minDim = min(size.width, size.height)
            val fovScale = minDim * 1.18f * sceneScale.value

            // 1. Soft Volumetric Ambient Light Halo (Emerald + Burnished Brass Three.js PointLight feel)
            val breath = 0.92f + 0.08f * sin(timeSec * 1.1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.12f),
                        palette.audioAccent.copy(alpha = if (palette.isDark) 0.11f else 0.07f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = minDim * 0.56f * breath,
                ),
                radius = minDim * 0.56f * breath,
                center = Offset(cx, cy),
            )

            // 2. Compute smooth auto-orbit + live touch-orbit Euler angles
            val baseYaw = when (sceneIndex) {
                1 -> sin(timeSec * 0.42f) * 0.34f
                2 -> timeSec * 0.44f
                else -> sin(timeSec * 0.36f) * 0.38f + 0.14f
            }
            val basePitch = when (sceneIndex) {
                1 -> 0.22f + cos(timeSec * 0.38f) * 0.08f
                2 -> 0.18f + sin(timeSec * 0.45f) * 0.10f
                else -> 0.30f + cos(timeSec * 0.32f) * 0.07f
            }
            val rotY = baseYaw + userYaw.value
            val rotX = basePitch + userPitch.value

            // 3. Project & Depth-Sort Fibonacci 3D Luminous Particles (far particles behind sculpture)
            val particleRotY = timeSec * 0.14f + userYaw.value * 0.55f
            val particleRotX = 0.2f + userPitch.value * 0.45f

            val projectedParticles = particles.map { p ->
                val drift = Editorial3DSceneEngine.Vec3(
                    x = p.base.x + sin(timeSec * 0.8f + p.phase) * 0.04f,
                    y = p.base.y + cos(timeSec * 0.7f + p.phase) * 0.04f,
                    z = p.base.z,
                )
                val r = Editorial3DSceneEngine.rotate(drift, particleRotX, particleRotY)
                p to Editorial3DSceneEngine.project(r, cx, cy, fovScale, cameraDistance = 4.2f)
            }.sortedBy { it.second.z }

            // Draw far-half particles behind the 3D geometry
            for ((p, proj) in projectedParticles) {
                if (proj.z >= 0f) continue
                drawParticle3D(p, proj, palette.accent, palette.audioAccent, highlightColors, sceneIndex, palette.isDark)
            }

            // 4. Generate & Depth-Sort 3D Sculptural Geometry for the active scene
            val rawSegments = when (sceneIndex) {
                0 -> Editorial3DSceneEngine.generateOpenBookSegments(timeSec) +
                    Editorial3DSceneEngine.generateCelestialRings(timeSec, radius = 1.24f)
                1 -> Editorial3DSceneEngine.generateAcousticWaveSegments(timeSec) +
                    Editorial3DSceneEngine.generateCelestialRings(timeSec, radius = 1.28f)
                2 -> Editorial3DSceneEngine.generateBookmarkSanctuarySegments(timeSec)
                else -> Editorial3DSceneEngine.generateOpenBookSegments(timeSec) +
                    Editorial3DSceneEngine.generateCelestialRings(timeSec, radius = 1.18f)
            }

            val projectedSegs = rawSegments.map { seg ->
                val ra = Editorial3DSceneEngine.rotate(seg.a, rotX, rotY)
                val rb = Editorial3DSceneEngine.rotate(seg.b, rotX, rotY)
                val pa = Editorial3DSceneEngine.project(ra, cx, cy, fovScale, cameraDistance = 3.7f)
                val pb = Editorial3DSceneEngine.project(rb, cx, cy, fovScale, cameraDistance = 3.7f)
                Triple(seg, pa, pb)
            }.sortedBy { (_, pa, pb) -> (pa.z + pb.z) * 0.5f }

            for ((seg, pa, pb) in projectedSegs) {
                val avgAlpha = ((pa.depthAlpha + pb.depthAlpha) * 0.5f).coerceIn(0.14f, 1f)
                val strokeColor = when {
                    seg.accent && sceneIndex == 1 -> palette.audioAccent
                    seg.accent -> palette.accent
                    else -> palette.inkPrimary
                }
                val baseW = (seg.weight * ((pa.scale + pb.scale) * 0.5f)).dp.toPx()

                // Subtle volumetric light bloom on accent wireframe edges
                if (seg.accent) {
                    drawLine(
                        color = strokeColor.copy(alpha = avgAlpha * (if (palette.isDark) 0.24f else 0.14f)),
                        start = Offset(pa.x, pa.y),
                        end = Offset(pb.x, pb.y),
                        strokeWidth = baseW * 3.2f,
                        cap = StrokeCap.Round,
                    )
                }
                drawLine(
                    color = strokeColor.copy(alpha = avgAlpha * (if (seg.accent) 0.92f else 0.44f)),
                    start = Offset(pa.x, pa.y),
                    end = Offset(pb.x, pb.y),
                    strokeWidth = baseW.coerceAtLeast(1.1f),
                    cap = StrokeCap.Round,
                )
            }

            // 5. Draw near-half luminous 3D particles in front of sculpture (true 3D depth parallax!)
            for ((p, proj) in projectedParticles) {
                if (proj.z < 0f) continue
                drawParticle3D(p, proj, palette.accent, palette.audioAccent, highlightColors, sceneIndex, palette.isDark)
            }

            // 6. Hand-Drawn Editorial Ink Doodles animated progressively via PathMeasure!
            drawEditorialDoodles(
                sceneIndex = sceneIndex,
                progress = doodleProgress.value,
                timeSec = timeSec,
                cx = cx,
                cy = cy,
                minDim = minDim,
                accentColor = palette.accent,
                brassColor = palette.audioAccent,
                inkColor = palette.inkSecondary,
                highlightColors = highlightColors,
            )
        }
    }
}

private fun DrawScope.drawParticle3D(
    p: Editorial3DSceneEngine.Particle3D,
    proj: Editorial3DSceneEngine.ProjectedPoint,
    accent: Color,
    brass: Color,
    highlightColors: List<Color>,
    sceneIndex: Int,
    isDark: Boolean,
) {
    val color = when {
        sceneIndex == 2 -> highlightColors[p.colorBucket % highlightColors.size]
        p.isAccent -> brass
        else -> accent
    }
    val r = (p.radiusPx * proj.scale).coerceIn(1.2f, 5.5f)
    val alpha = proj.depthAlpha * (if (isDark) 0.85f else 0.65f)
    // Soft bokeh glow halo
    drawCircle(
        color = color.copy(alpha = alpha * 0.24f),
        radius = r * 2.8f,
        center = Offset(proj.x, proj.y),
    )
    drawCircle(
        color = color.copy(alpha = alpha),
        radius = r,
        center = Offset(proj.x, proj.y),
    )
}

private fun DrawScope.drawEditorialDoodles(
    sceneIndex: Int,
    progress: Float,
    timeSec: Float,
    cx: Float,
    cy: Float,
    minDim: Float,
    accentColor: Color,
    brassColor: Color,
    inkColor: Color,
    highlightColors: List<Color>,
) {
    if (progress <= 0.01f) return
    val bob = sin(timeSec * 1.7f) * 4.dp.toPx()
    val r = minDim * 0.42f

    // Doodle 1: Organic sweeping calligraphy ribbon arc around top-left / bottom-right
    val flourish = Path().apply {
        when (sceneIndex) {
            1 -> {
                // Hand-sketched musical / acoustic treble-like ribbon swirl
                moveTo(cx - r * 0.92f, cy - r * 0.42f + bob)
                cubicTo(
                    cx - r * 0.72f, cy - r * 0.88f + bob,
                    cx - r * 0.35f, cy - r * 0.72f + bob,
                    cx - r * 0.42f, cy - r * 0.50f + bob,
                )
                cubicTo(
                    cx - r * 0.48f, cy - r * 0.32f + bob,
                    cx - r * 0.16f, cy - r * 0.65f + bob,
                    cx + r * 0.08f, cy - r * 0.78f + bob,
                )
            }
            2 -> {
                // Organic curved highlighter swoosh & pen loop
                moveTo(cx - r * 0.84f, cy + r * 0.66f - bob * 0.6f)
                cubicTo(
                    cx - r * 0.32f, cy + r * 0.88f - bob * 0.6f,
                    cx + r * 0.38f, cy + r * 0.82f - bob * 0.6f,
                    cx + r * 0.84f, cy + r * 0.54f - bob * 0.6f,
                )
            }
            else -> {
                // Hand-drawn feather-quill editorial swirl ribbon
                moveTo(cx - r * 0.88f, cy + r * 0.56f + bob * 0.5f)
                cubicTo(
                    cx - r * 0.96f, cy + r * 0.22f + bob * 0.5f,
                    cx - r * 0.64f, cy + r * 0.26f + bob * 0.5f,
                    cx - r * 0.62f, cy + r * 0.44f + bob * 0.5f,
                )
                cubicTo(
                    cx - r * 0.60f, cy + r * 0.66f + bob * 0.5f,
                    cx - r * 0.18f, cy + r * 0.88f + bob * 0.5f,
                    cx + r * 0.42f, cy + r * 0.74f + bob * 0.5f,
                )
            }
        }
    }
    drawTrimmedPath(
        path = flourish,
        progress = progress,
        color = brassColor.copy(alpha = 0.78f),
        strokeWidth = 2.dp.toPx(),
    )

    // Doodle 2: Delicate sketched 4-point literary sparkles twinkling gently
    val sparkleAlpha = ((progress - 0.25f) / 0.75f).coerceIn(0f, 1f)
    if (sparkleAlpha > 0.02f) {
        val twinkle1 = 0.72f + 0.28f * sin(timeSec * 2.6f)
        val twinkle2 = 0.72f + 0.28f * cos(timeSec * 2.1f + 1.2f)
        drawHandSketchedStar(
            center = Offset(cx + r * 0.78f, cy - r * 0.64f - bob * 0.7f),
            radius = 10.dp.toPx() * twinkle1,
            color = brassColor.copy(alpha = 0.85f * sparkleAlpha),
            strokeWidth = 1.6.dp.toPx(),
        )
        drawHandSketchedStar(
            center = Offset(cx - r * 0.80f, cy - r * 0.52f + bob * 0.6f),
            radius = 7.dp.toPx() * twinkle2,
            color = accentColor.copy(alpha = 0.75f * sparkleAlpha),
            strokeWidth = 1.4.dp.toPx(),
        )
        drawHandSketchedStar(
            center = Offset(cx + r * 0.68f, cy + r * 0.62f + bob * 0.4f),
            radius = 6.dp.toPx() * twinkle1,
            color = inkColor.copy(alpha = 0.50f * sparkleAlpha),
            strokeWidth = 1.2.dp.toPx(),
        )
    }

    // Doodle 3: Scene-specific bespoke hand-sketched motif (Quill / Sound Arcs / 4-Color Marker Strokes)
    val motifProgress = ((progress - 0.18f) / 0.82f).coerceIn(0f, 1f)
    if (motifProgress > 0.01f) {
        when (sceneIndex) {
            1 -> {
                // Sketched concentric acoustic sound-wave ripple arcs on right margin
                for (arcIdx in 0..2) {
                    val arcR = (12 + arcIdx * 9).dp.toPx()
                    val arcCenter = Offset(cx + r * 0.74f, cy - r * 0.18f + bob * 0.5f)
                    val arcPath = Path().apply {
                        moveTo(arcCenter.x - arcR * 0.3f, arcCenter.y - arcR * 0.72f)
                        quadraticTo(arcCenter.x + arcR * 0.55f, arcCenter.y, arcCenter.x - arcR * 0.3f, arcCenter.y + arcR * 0.72f)
                    }
                    val pulse = 0.55f + 0.45f * sin(timeSec * 3.0f - arcIdx * 0.7f)
                    drawTrimmedPath(
                        path = arcPath,
                        progress = motifProgress,
                        color = accentColor.copy(alpha = 0.65f * pulse),
                        strokeWidth = 1.7.dp.toPx(),
                    )
                }
            }
            2 -> {
                // 4 short hand-drawn organic highlight marker strokes floating delicately at top-right
                for (k in 0..3) {
                    val sx = cx + r * 0.46f
                    val sy = cy - r * 0.72f + k * 9.dp.toPx() - bob * 0.4f
                    val len = (32 - k * 4).dp.toPx()
                    val strokePath = Path().apply {
                        moveTo(sx, sy)
                        quadraticTo(sx + len * 0.5f, sy - 2.5.dp.toPx(), sx + len, sy + 1.dp.toPx())
                    }
                    drawTrimmedPath(
                        path = strokePath,
                        progress = ((motifProgress - k * 0.12f) / 0.6f).coerceIn(0f, 1f),
                        color = highlightColors[k].copy(alpha = 0.72f),
                        strokeWidth = 4.5.dp.toPx(),
                    )
                }
            }
            else -> {
                // Delicate hand-drawn open-book marginalia bird / feather-nib doodle at top-right
                val quill = Path().apply {
                    val qx = cx + r * 0.52f
                    val qy = cy - r * 0.72f - bob * 0.5f
                    moveTo(qx, qy + 26.dp.toPx())
                    cubicTo(
                        qx + 8.dp.toPx(), qy + 8.dp.toPx(),
                        qx + 22.dp.toPx(), qy - 4.dp.toPx(),
                        qx + 34.dp.toPx(), qy - 10.dp.toPx(),
                    )
                    cubicTo(
                        qx + 26.dp.toPx(), qy + 6.dp.toPx(),
                        qx + 16.dp.toPx(), qy + 18.dp.toPx(),
                        qx, qy + 26.dp.toPx(),
                    )
                    moveTo(qx - 5.dp.toPx(), qy + 30.dp.toPx())
                    lineTo(qx + 24.dp.toPx(), qy + 1.dp.toPx())
                }
                drawTrimmedPath(
                    path = quill,
                    progress = motifProgress,
                    color = accentColor.copy(alpha = 0.75f),
                    strokeWidth = 1.6.dp.toPx(),
                )
            }
        }
    }
}

private fun DrawScope.drawTrimmedPath(
    path: Path,
    progress: Float,
    color: Color,
    strokeWidth: Float,
) {
    val clamped = progress.coerceIn(0f, 1f)
    if (clamped <= 0.001f) return
    val pm = PathMeasure()
    pm.setPath(path, false)
    val seg = Path()
    if (pm.getSegment(0f, pm.length * clamped, seg, true)) {
        drawPath(
            path = seg,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

private fun DrawScope.drawHandSketchedStar(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
) {
    val star = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(
        path = star,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/**
 * Three.js / WebGL-inspired staggered 3D word-rise headline with organic hand-drawn brass underline.
 * Animates whole words inside an RTL/LTR-safe [FlowRow] so Arabic cursive ligatures and diacritics
 * stay 100% intact while delivering crisp 3D perspective un-tilt (`rotationX`) and masked rise.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KineticEditorialHeadline(
    text: String,
    accentWord: String?,
    triggerKey: Any,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    isRtl: Boolean,
    centered: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val density = LocalDensity.current
    val words = remember(text) { text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() } }
    val underlineProgress = remember(triggerKey) { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        underlineProgress.snapTo(0f)
        delay((words.size * 48L + 160L).coerceAtMost(560L))
        underlineProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        )
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(
            space = if (isRtl) 6.dp else 7.dp,
            alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        words.forEachIndexed { idx, word ->
            val anim = remember(triggerKey, idx) { Animatable(0f) }
            LaunchedEffect(triggerKey, idx) {
                anim.snapTo(0f)
                delay(idx * 52L)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 280f,
                    ),
                )
            }
            val isHighlightedWord = !accentWord.isNullOrBlank() &&
                word.contains(accentWord, ignoreCase = true)

            Text(
                text = word,
                style = TextStyle(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    color = if (isHighlightedWord) palette.accent else palette.inkPrimary,
                    textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr,
                ),
                modifier = Modifier
                    .graphicsLayer {
                        val p = anim.value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 26.dp.toPx()
                        rotationX = (1f - p) * -32f
                        cameraDistance = 14f * density.density
                    }
                    .then(
                        if (isHighlightedWord) {
                            Modifier.drawBehind {
                                val u = underlineProgress.value
                                if (u > 0.01f) {
                                    val y = size.height - 2.dp.toPx()
                                    val swoosh = Path().apply {
                                        if (isRtl) {
                                            moveTo(size.width, y)
                                            quadraticTo(size.width * 0.5f, y - 3.5.dp.toPx(), 0f, y + 1.dp.toPx())
                                        } else {
                                            moveTo(0f, y)
                                            quadraticTo(size.width * 0.5f, y - 3.5.dp.toPx(), size.width, y + 1.dp.toPx())
                                        }
                                    }
                                    drawTrimmedPath(
                                        path = swoosh,
                                        progress = u,
                                        color = palette.audioAccent.copy(alpha = 0.85f),
                                        strokeWidth = 2.6.dp.toPx(),
                                    )
                                }
                            }
                        } else Modifier
                    ),
            )
        }
    }
}

/**
 * Progressive hand-drawn ink calligraphy flourish divider for Splash & Landing branding.
 */
@Composable
fun AnimatedCalligraphyFlourish(
    triggerKey: Any,
    width: Dp = 128.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val progress = remember(triggerKey) { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        delay(220L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing),
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
            .padding(horizontal = 4.dp),
    ) {
        val w = min(size.width, width.toPx())
        val startX = (size.width - w) / 2f
        val midY = size.height / 2f
        val path = Path().apply {
            moveTo(startX, midY + 2.dp.toPx())
            cubicTo(
                startX + w * 0.28f, midY - 6.dp.toPx(),
                startX + w * 0.42f, midY + 6.dp.toPx(),
                startX + w * 0.50f, midY,
            )
            cubicTo(
                startX + w * 0.58f, midY - 6.dp.toPx(),
                startX + w * 0.72f, midY + 6.dp.toPx(),
                startX + w, midY - 1.dp.toPx(),
            )
        }
        drawTrimmedPath(
            path = path,
            progress = progress.value,
            color = palette.audioAccent.copy(alpha = 0.85f),
            strokeWidth = 1.8.dp.toPx(),
        )
    }
}
