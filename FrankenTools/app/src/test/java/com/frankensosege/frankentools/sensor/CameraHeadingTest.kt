package com.frankensosege.frankentools.sensor

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraHeadingTest {

    @Test
    fun upright_cameraFacingNorth() {
        // X=동, Y=위, Z=남
        val matrix = floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)
        assertEquals(0f, CameraHeading.azimuthDegrees(matrix, 0), 0.01f)
    }

    @Test
    fun upright_cameraFacingEast() {
        // X=남, Y=위, Z=서
        val matrix = floatArrayOf(0f, 0f, -1f, -1f, 0f, 0f, 0f, 1f, 0f)
        assertEquals(90f, CameraHeading.azimuthDegrees(matrix, 0), 0.01f)
    }

    @Test
    fun flat_topEdgeFacingNorth() {
        val matrix = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        assertEquals(0f, CameraHeading.azimuthDegrees(matrix, 0), 0.01f)
    }

    @Test
    fun landscape90_flatWithScreenTopFacingNorth() {
        // 기기 X(화면 위)=북, Y=서, Z=위
        val matrix = floatArrayOf(0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
        assertEquals(0f, CameraHeading.azimuthDegrees(matrix, 1), 0.01f)
    }

    @Test
    fun landscape270_flatWithScreenTopFacingNorth() {
        // 기기 X=남(화면 위 = -X = 북), Y=동, Z=위
        val matrix = floatArrayOf(0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f)
        assertEquals(0f, CameraHeading.azimuthDegrees(matrix, 3), 0.01f)
    }
}
