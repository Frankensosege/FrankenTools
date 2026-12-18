package com.frankensosege.frankentools.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OverlayPitchTest {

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
    fun pixelPitch_projectsCameraRightOffset() {
        val pitch = OverlayProjector.pixelPitch(floatArrayOf(0f, 0f, -1f), 0.1f, identity, perspective)
        assertNotNull(pitch)
        assertEquals(0.05f, pitch!![0], 0.0001f)
        assertEquals(0f, pitch[1], 0.0001f)
    }

    @Test
    fun pixelPitch_returnsNullWhenCenterIsBehindCamera() {
        assertNull(OverlayProjector.pixelPitch(floatArrayOf(0f, 0f, 1f), 0.1f, identity, perspective))
    }
}
