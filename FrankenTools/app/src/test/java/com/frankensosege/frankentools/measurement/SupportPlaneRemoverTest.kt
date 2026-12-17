package com.frankensosege.frankentools.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class SupportPlaneRemoverTest {

    private val width = 100
    private val height = 100

    /** 카메라가 월드 (0, 1, 0)에서 수직 아래를 보는 자세(열 우선). 월드 Y = 1 - 깊이. */
    private val topDown = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 0f, -1f, 0f,
        0f, 1f, 0f, 0f,
        0f, 1f, 0f, 1f,
    )

    private fun snapshot(depthMeters: (Int, Int) -> Float) = DepthSnapshot(
        depth = DepthMap(
            width = width,
            height = height,
            depthMillimeters = ShortArray(width * height) {
                (depthMeters(it % width, it / width) * 1000).roundToInt().toShort()
            },
            confidence = ByteArray(width * height) { 255.toByte() },
        ),
        intrinsics = PinholeIntrinsics(100f, 100f, 50f, 50f, width, height),
        cameraToWorld = topDown,
    )

    private val all = ObjectMask(width, height, BooleanArray(width * height) { true })

    private fun inBox(x: Int, y: Int) = x in 35 until 65 && y in 35 until 65

    /** 1.0m 아래의 책상 위에 높이 10cm 상자. */
    private val boxOnTable = snapshot { x, y -> if (inBox(x, y)) 0.9f else 1.0f }

    @Test
    fun detect_findsTableBelowObject() {
        val plane = SupportPlaneRemover().detect(boxOnTable, all, 50, 50)
        assertNotNull(plane)
        assertEquals(0f, plane!!, 0.01f)
    }

    @Test
    fun detect_returnsNullWhenTableItselfIsTouched() {
        assertNull(SupportPlaneRemover().detect(boxOnTable, all, 5, 5))
    }

    @Test
    fun detect_returnsNullForSingleFlatSurface() {
        assertNull(SupportPlaneRemover().detect(snapshot { _, _ -> 1.0f }, all, 50, 50))
    }

    @Test
    fun detect_returnsNullWhenManyPointsLieBelowThePlane() {
        // 위쪽 면(0.6m)만 평평하고 나머지는 깊이가 계속 변하는 경우
        val scene = snapshot { x, y -> if (y < 40) 0.6f else 0.6f + (y - 39) * 0.01f + x * 0f }
        val mask = ObjectMask(width, height, BooleanArray(width * height) { true })
        val plane = SupportPlaneRemover(SupportPlaneOptions(bandHalfMeters = 0.002f)).detect(scene, mask, 50, 10)
        assertNull(plane)
    }

    @Test
    fun exclude_zeroesPlaneConfidenceAndKeepsOriginal() {
        val excluded = SupportPlaneRemover().exclude(boxOnTable, 0f)
        assertEquals(0, excluded.confidenceAt(5 * width + 5))
        assertEquals(255, excluded.confidenceAt(50 * width + 50))
        assertEquals(255, boxOnTable.depth.confidenceAt(5 * width + 5))
    }

    @Test
    fun measurer_separatesBoxFromTouchingTable() {
        // 상자와 책상을 모두 잇는 Segmenter(혼입 상황 재현)
        val leaky = ObjectSegmenter { input ->
            ObjectMask(width, height, BooleanArray(width * height) { input.depth.confidenceAt(it) >= 128 })
        }
        val result = ObjectMeasurer(segmenter = leaky).measure(boxOnTable, 50, 50, 1f, 0f)
            as MeasurementResult.Measured
        assertTrue(result.mask.contains(50, 50))
        assertFalse(result.mask.contains(5, 5))
        assertEquals(900, result.mask.count)
    }
}
