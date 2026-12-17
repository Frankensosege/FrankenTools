package com.frankensosege.frankentools.measurement

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayProjectorTest {

    private val identity = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f,
    )

    /** w = -z인 단순 원근 투영(열 우선). */
    private val perspective = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, -1f, -1f,
        0f, 0f, 0f, 0f,
    )

    @Test
    fun project_mapsCenterAndUpperRight() {
        val world = floatArrayOf(0f, 0f, -1f, 0.5f, 0.5f, -1f)
        val result = OverlayProjector.project(world, 2, identity, perspective)
        assertEquals(2, result.count)
        assertArrayEquals(floatArrayOf(0.5f, 0.5f, 0.75f, 0.25f), result.xy, 0.0001f)
    }

    @Test
    fun project_dropsPointsBehindCameraAndOffScreen() {
        val world = floatArrayOf(0f, 0f, 1f, 5f, 0f, -1f)
        assertEquals(0, OverlayProjector.project(world, 2, identity, perspective).count)
    }

    @Test
    fun subsample_limitsPointCount() {
        val world = FloatArray(10 * 3) { it.toFloat() }
        assertArrayEquals(
            floatArrayOf(0f, 1f, 2f, 15f, 16f, 17f),
            OverlayProjector.subsample(world, 10, 2),
            0f,
        )
        assertEquals(30, OverlayProjector.subsample(world, 10, 20).size)
    }
}
