package com.frankensosege.frankentools.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaskFillerTest {

    private val identity = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f,
    )

    private val size = 20

    private fun mask(predicate: (Int, Int) -> Boolean) =
        ObjectMask(size, size, BooleanArray(size * size) { predicate(it % size, it / size) })

    private fun snapshotOf(mask: ObjectMask) = DepthSnapshot(
        depth = DepthMap(
            width = size,
            height = size,
            depthMillimeters = ShortArray(size * size) { if (mask.pixels[it]) 1000 else 0 },
            confidence = ByteArray(size * size) { 255.toByte() },
        ),
        intrinsics = PinholeIntrinsics(100f, 100f, 10f, 10f, size, size),
        cameraToWorld = identity,
    )

    @Test
    fun fillEnclosed_fillsInteriorHole() {
        val ring = mask { x, y -> x in 5..14 && y in 5..14 && !(x in 8..10 && y in 8..10) }
        val filled = MaskFiller.fillEnclosed(ring)
        assertEquals(100, filled.count)
        assertTrue(filled.contains(9, 9))
    }

    @Test
    fun fillEnclosed_keepsConcaveOutline() {
        val shape = mask { x, y -> (x in 2..4 && y in 2..12) || (x in 2..12 && y in 10..12) }
        val filled = MaskFiller.fillEnclosed(shape)
        assertEquals(shape.count, filled.count)
        assertFalse(filled.contains(10, 4))
    }

    @Test
    fun displayCloud_fillsHolesWithNeighborDepthAndKeepsMeasuredPoints() {
        val ring = mask { x, y -> x in 5..14 && y in 5..14 && !(x in 8..10 && y in 8..10) }
        val cloud = MaskFiller.displayCloud(snapshotOf(ring), ring)
        assertEquals(100, cloud.count)
        for (i in 0 until cloud.count) {
            assertEquals(-1.0f, cloud.world[i * 3 + 2], 0.001f)
        }
    }
}
