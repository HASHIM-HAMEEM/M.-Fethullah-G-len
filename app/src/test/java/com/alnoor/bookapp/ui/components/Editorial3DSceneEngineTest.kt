package com.alnoor.bookapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Editorial3DSceneEngineTest {

    @Test
    fun rotateAndProject_preservesFiniteDepthOrdering() {
        val near = Editorial3DSceneEngine.Vec3(0f, 0f, 1.0f)
        val far = Editorial3DSceneEngine.Vec3(0f, 0f, -1.0f)
        val pNear = Editorial3DSceneEngine.project(near, centerX = 200f, centerY = 200f, fovScale = 400f)
        val pFar = Editorial3DSceneEngine.project(far, centerX = 200f, centerY = 200f, fovScale = 400f)

        assertTrue(pNear.scale > pFar.scale)
        assertTrue(pNear.depthAlpha > pFar.depthAlpha)
        assertEquals(200f, pNear.x, 0.01f)
        assertEquals(200f, pNear.y, 0.01f)
    }

    @Test
    fun fibonacciParticles_andProceduralScenes_generateValidGeometry() {
        val particles = Editorial3DSceneEngine.generateFibonacciParticles(48)
        assertEquals(48, particles.size)
        assertTrue(particles.all { it.radiusPx > 0f && !it.base.x.isNaN() })

        val book = Editorial3DSceneEngine.generateOpenBookSegments(1.25f)
        val rings = Editorial3DSceneEngine.generateCelestialRings(1.25f)
        val wave = Editorial3DSceneEngine.generateAcousticWaveSegments(1.25f)
        val sanctuary = Editorial3DSceneEngine.generateBookmarkSanctuarySegments(1.25f)

        assertTrue(book.size > 40)
        assertTrue(rings.size > 30)
        assertTrue(wave.size > 80)
        assertTrue(sanctuary.size > 30)
    }
}
