package com.alnoor.bookapp.ui.components

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin real-time 3D math & procedural mesh generator inspired by Three.js:
 * - Perspective camera projection with z-depth scale & atmospheric depth fade
 * - Exact Euler X/Y/Z 3D rotation matrices (supports live touch drag-to-orbit!)
 * - Procedural 3D geometries:
 *   1. Sculpted 3D Open Book Folio with organically curving, breathing pages
 *   2. Fibonacci-sphere luminous celestial particle cloud
 *   3. 3D Geometric Rub-el-Hizb / Orbital Astrolabe rings
 *   4. Parametric 3D Harmonic Acoustic Wave Ribbon (synchronized audio scene)
 *   5. 3D Floating Bookmark Prism & Constellation Halo (private notes & offline scene)
 */
object Editorial3DSceneEngine {

    data class Vec3(val x: Float, val y: Float, val z: Float)

    data class ProjectedPoint(
        val x: Float,
        val y: Float,
        val z: Float,
        val scale: Float,
        val depthAlpha: Float,
    )

    data class Particle3D(
        val base: Vec3,
        val radiusPx: Float,
        val phase: Float,
        val isAccent: Boolean,
        val colorBucket: Int,
    )

    data class Segment3D(
        val a: Vec3,
        val b: Vec3,
        val accent: Boolean = false,
        val weight: Float = 1f,
    )

    fun rotate(v: Vec3, rotX: Float, rotY: Float, rotZ: Float = 0f): Vec3 {
        // Rotate around Y (yaw)
        val cy = cos(rotY)
        val sy = sin(rotY)
        val x1 = v.x * cy + v.z * sy
        val z1 = -v.x * sy + v.z * cy

        // Rotate around X (pitch)
        val cx = cos(rotX)
        val sx = sin(rotX)
        val y2 = v.y * cx - z1 * sx
        val z2 = v.y * sx + z1 * cx

        // Rotate around Z (roll)
        if (rotZ == 0f) return Vec3(x1, y2, z2)
        val cz = cos(rotZ)
        val sz = sin(rotZ)
        val x3 = x1 * cz - y2 * sz
        val y3 = x1 * sz + y2 * cz
        return Vec3(x3, y3, z2)
    }

    fun project(
        v: Vec3,
        centerX: Float,
        centerY: Float,
        fovScale: Float,
        cameraDistance: Float = 3.8f,
    ): ProjectedPoint {
        val safeDenom = (cameraDistance - v.z).coerceAtLeast(0.65f)
        val factor = fovScale / safeDenom
        val depthNorm = ((v.z + 1.8f) / 3.6f).coerceIn(0f, 1f)
        return ProjectedPoint(
            x = centerX + v.x * factor,
            y = centerY + v.y * factor,
            z = v.z,
            scale = (cameraDistance / safeDenom).coerceIn(0.45f, 1.85f),
            depthAlpha = (0.20f + 0.80f * depthNorm).coerceIn(0.15f, 1f),
        )
    }

    /**
     * Generates evenly distributed 3D particles on concentric Fibonacci spheres (classic Three.js starfield / ink motes).
     */
    fun generateFibonacciParticles(count: Int = 56): List<Particle3D> {
        val goldenAngle = (PI * (3.0 - sqrt(5.0))).toFloat()
        return List(count) { i ->
            val t = (i + 0.5f) / count.toFloat()
            val y = 1f - 2f * t
            val rSlice = sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = goldenAngle * i
            val shellRadius = 1.08f + (i % 5) * 0.14f
            Particle3D(
                base = Vec3(
                    x = cos(theta) * rSlice * shellRadius,
                    y = y * shellRadius * 0.88f,
                    z = sin(theta) * rSlice * shellRadius,
                ),
                radiusPx = 1.6f + (i % 4) * 0.85f,
                phase = i * 0.37f,
                isAccent = i % 3 == 0,
                colorBucket = i % 4,
            )
        }
    }

    /**
     * Generates a sculptural 3D Open Folio Book wireframe with gently curved pages and animated turning leaves.
     */
    fun generateOpenBookSegments(timeSec: Float): List<Segment3D> {
        val segments = mutableListOf<Segment3D>()
        val pageHeight = 0.72f
        val halfH = pageHeight / 2f
        val pageWidth = 0.92f
        val steps = 8

        // Spine line
        segments.add(Segment3D(Vec3(0f, -halfH, -0.05f), Vec3(0f, halfH, -0.05f), accent = true, weight = 1.6f))

        // Left & right sculpted cover leaves + layered pages
        val pageAngles = listOf(
            -0.24f, // back left cover
            -0.12f, // left inner leaf
            0.05f,  // right inner leaf
            0.22f,  // back right cover
        )

        pageAngles.forEachIndexed { leafIdx, baseLift ->
            val isLeft = leafIdx < 2
            val isCover = leafIdx == 0 || leafIdx == 3
            val dir = if (isLeft) -1f else 1f
            val breathe = sin(timeSec * 1.4f + leafIdx * 0.6f) * 0.03f
            val topPts = ArrayList<Vec3>(steps + 1)
            val botPts = ArrayList<Vec3>(steps + 1)

            for (s in 0..steps) {
                val u = s.toFloat() / steps.toFloat()
                val x = dir * u * pageWidth
                // Authentic organic parabolic book page arch
                val archZ = sin(u * PI.toFloat()) * (if (isCover) 0.10f else 0.24f) +
                    u * (if (isCover) -0.18f else (0.04f + baseLift * 0.35f)) +
                    breathe * u
                val tiltY = u * 0.04f * (if (isCover) 1.2f else 0.6f)
                topPts.add(Vec3(x, -halfH + tiltY, archZ))
                botPts.add(Vec3(x, halfH + tiltY, archZ))
            }

            // Outer top, bottom, and fore-edge borders
            for (s in 0 until steps) {
                segments.add(Segment3D(topPts[s], topPts[s + 1], accent = isCover, weight = if (isCover) 1.55f else 1.05f))
                segments.add(Segment3D(botPts[s], botPts[s + 1], accent = isCover, weight = if (isCover) 1.55f else 1.05f))
            }
            segments.add(Segment3D(topPts.last(), botPts.last(), accent = isCover, weight = if (isCover) 1.55f else 1.0f))

            // Delicate prose lines sketched onto the inner open pages
            if (!isCover) {
                for (row in 1..4) {
                    val vFrac = -halfH + (row.toFloat() / 5f) * pageHeight
                    val uStart = 0.16f
                    val uEnd = if (row == 4) 0.62f else 0.82f
                    val p0 = interpolateAlongCurve(dir, uStart, vFrac, pageWidth, baseLift, breathe)
                    val p1 = interpolateAlongCurve(dir, (uStart + uEnd) / 2f, vFrac, pageWidth, baseLift, breathe)
                    val p2 = interpolateAlongCurve(dir, uEnd, vFrac, pageWidth, baseLift, breathe)
                    segments.add(Segment3D(p0, p1, accent = false, weight = 0.72f))
                    segments.add(Segment3D(p1, p2, accent = false, weight = 0.72f))
                }
            }
        }

        // Animated 3D Turning Page gliding softly right -> left continuously
        val turnCycle = ((timeSec * 0.34f) % 1f)
        val smoothTurn = 0.5f - 0.5f * cos(turnCycle * PI.toFloat())
        val phi = smoothTurn * PI.toFloat() // 0 = right side, PI = left side
        val turnTop = ArrayList<Vec3>(steps + 1)
        val turnBot = ArrayList<Vec3>(steps + 1)
        for (s in 0..steps) {
            val u = s.toFloat() / steps.toFloat()
            val curl = sin(u * PI.toFloat()) * sin(phi) * 0.18f
            val px = cos(phi) * u * pageWidth
            val pz = sin(phi) * u * pageWidth * 0.78f + curl + 0.08f
            turnTop.add(Vec3(px, -halfH, pz))
            turnBot.add(Vec3(px, halfH, pz))
        }
        for (s in 0 until steps) {
            segments.add(Segment3D(turnTop[s], turnTop[s + 1], accent = true, weight = 1.25f))
            segments.add(Segment3D(turnBot[s], turnBot[s + 1], accent = true, weight = 1.25f))
        }
        segments.add(Segment3D(turnTop.last(), turnBot.last(), accent = true, weight = 1.25f))

        return segments
    }

    private fun interpolateAlongCurve(
        dir: Float,
        u: Float,
        y: Float,
        pageWidth: Float,
        baseLift: Float,
        breathe: Float,
    ): Vec3 {
        val x = dir * u * pageWidth
        val archZ = sin(u * PI.toFloat()) * 0.24f + u * (0.04f + baseLift * 0.35f) + breathe * u
        return Vec3(x, y + u * 0.025f, archZ)
    }

    /**
     * Generates a delicate 3D 8-point sacred geometry Rub-el-Hizb orbital ring (two interlocked tilted squares + halo).
     */
    fun generateCelestialRings(timeSec: Float, radius: Float = 1.22f): List<Segment3D> {
        val segs = mutableListOf<Segment3D>()
        val ringSteps = 32
        var prev: Vec3? = null
        for (i in 0..ringSteps) {
            val a = (i.toFloat() / ringSteps) * (2f * PI.toFloat())
            val p = Vec3(
                x = cos(a) * radius,
                y = sin(a) * radius * 0.36f,
                z = sin(a) * radius,
            )
            if (prev != null) {
                segs.add(Segment3D(prev, p, accent = i % 4 == 0, weight = 0.75f))
            }
            prev = p
        }

        // Two interlocked diamond squares (Rub-el-Hizb motif) rotating gently in 3D
        val starR = radius * 0.96f
        for (sq in 0..1) {
            val offset = sq * (PI.toFloat() / 4f) + timeSec * 0.16f
            val corners = List(4) { k ->
                val ang = offset + k * (PI.toFloat() / 2f)
                Vec3(
                    x = cos(ang) * starR,
                    y = sin(ang) * starR,
                    z = (if (sq == 0) 0.14f else -0.14f) * sin(timeSec * 0.7f + k),
                )
            }
            for (k in 0..3) {
                segs.add(Segment3D(corners[k], corners[(k + 1) % 4], accent = sq == 0, weight = 0.85f))
            }
        }
        return segs
    }

    /**
     * Generates a Three.js-style 3D Harmonic Acoustic Wave Ribbon (3 parallel undulating frequency ribbons).
     */
    fun generateAcousticWaveSegments(timeSec: Float): List<Segment3D> {
        val segs = mutableListOf<Segment3D>()
        val ribbonCount = 3
        val steps = 36
        for (r in 0 until ribbonCount) {
            val zOffset = (r - 1) * 0.34f
            val freq = 2.6f + r * 0.75f
            val amp = 0.34f - r * 0.05f
            val phase = timeSec * (2.2f + r * 0.45f) + r * 1.1f
            var prev: Vec3? = null
            for (i in 0..steps) {
                val u = (i.toFloat() / steps) * 2f - 1f // -1..1
                val envelope = cos(u * (PI.toFloat() / 2f)).coerceAtLeast(0f)
                val y = sin(u * freq * PI.toFloat() + phase) * amp * envelope +
                    cos(u * 1.6f * PI.toFloat() - phase * 0.6f) * 0.11f * envelope
                val p = Vec3(
                    x = u * 1.18f,
                    y = y,
                    z = zOffset + sin(u * PI.toFloat() + timeSec * 0.9f) * 0.18f,
                )
                if (prev != null) {
                    segs.add(Segment3D(prev, p, accent = r == 1, weight = if (r == 1) 1.75f else 1.05f))
                }
                prev = p
            }
        }
        // Subtle vertical harmonic resonance bars
        for (i in -6..6) {
            val u = i / 6.5f
            val env = cos(u * (PI.toFloat() / 2f)).coerceAtLeast(0f)
            val h = (0.14f + 0.32f * kotlin.math.abs(sin(u * 4.2f + timeSec * 2.5f))) * env
            segs.add(
                Segment3D(
                    Vec3(u * 1.05f, -h, 0f),
                    Vec3(u * 1.05f, h, 0f),
                    accent = i % 2 == 0,
                    weight = 1.15f,
                )
            )
        }
        return segs
    }

    /**
     * Generates a 3D Faceted Literary Prism & Bookmark Ribbon (private notes & offline sanctuary scene).
     */
    fun generateBookmarkSanctuarySegments(timeSec: Float): List<Segment3D> {
        val segs = mutableListOf<Segment3D>()
        // Sculpted 3D bookmark silhouette floating & gently twisting
        val w = 0.46f
        val topY = -0.78f
        val botY = 0.72f
        val notchY = 0.46f
        val depth = 0.11f

        val front = listOf(
            Vec3(-w, topY, depth),
            Vec3(w, topY, depth),
            Vec3(w, botY, depth),
            Vec3(0f, notchY, depth),
            Vec3(-w, botY, depth),
        )
        val back = front.map { Vec3(it.x, it.y, -depth) }

        for (i in front.indices) {
            val next = (i + 1) % front.size
            segs.add(Segment3D(front[i], front[next], accent = true, weight = 1.65f))
            segs.add(Segment3D(back[i], back[next], accent = false, weight = 0.9f))
            segs.add(Segment3D(front[i], back[i], accent = false, weight = 0.85f))
        }

        // 4 floating highlight ribbon bars orbiting gently around the bookmark
        for (k in 0..3) {
            val y = -0.36f + k * 0.24f
            val halfSpan = 0.28f - (k % 2) * 0.06f
            val zFloat = depth + 0.08f + sin(timeSec * 1.6f + k * 0.9f) * 0.05f
            segs.add(
                Segment3D(
                    Vec3(-halfSpan, y, zFloat),
                    Vec3(halfSpan, y, zFloat),
                    accent = k % 2 == 0,
                    weight = 2.2f,
                )
            )
        }

        // Protective tilted 3D sanctuary halo
        val ringSteps = 28
        var prev: Vec3? = null
        val r = 1.08f
        for (i in 0..ringSteps) {
            val a = (i.toFloat() / ringSteps) * (2f * PI.toFloat())
            val p = Vec3(
                x = cos(a) * r,
                y = sin(a) * r * 0.48f,
                z = sin(a) * r * 0.88f,
            )
            if (prev != null) segs.add(Segment3D(prev, p, accent = i % 3 == 0, weight = 0.85f))
            prev = p
        }
        return segs
    }

    /**
     * Helper computing normalized Fibonacci polar latitude angle (used by tests & spherical checks).
     */
    fun sphericalAngle(y: Float): Float = acos(y.coerceIn(-1f, 1f))
}
