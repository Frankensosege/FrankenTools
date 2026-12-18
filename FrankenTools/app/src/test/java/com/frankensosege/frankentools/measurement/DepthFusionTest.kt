package com.frankensosege.frankentools.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class DepthFusionTest {

    private fun map(depth: IntArray, confidence: IntArray) = DepthMap(
        width = 3,
        height = 1,
        depthMillimeters = ShortArray(3) { depth[it].toShort() },
        confidence = ByteArray(3) { confidence[it].toByte() },
    )

    @Test
    fun fuse_fillsHolesAcrossFramesAndUsesMedian() {
        val a = map(intArrayOf(1000, 1200, 1500), intArrayOf(255, 30, 255))
        val b = map(intArrayOf(1010, 1210, 0), intArrayOf(200, 200, 255))
        val fused = DepthFusion.fuse(listOf(a, b), minConfidence = 64)

        assertEquals(1005, fused.depthMillimeters[0].toInt())
        assertEquals(1210, fused.depthMillimeters[1].toInt())
        assertEquals(1500, fused.depthMillimeters[2].toInt())
        assertEquals(255, fused.confidenceAt(1))
    }

    @Test
    fun fuse_keepsPixelInvalidWhenNoSampleIsReliable() {
        val a = map(intArrayOf(1000, 1200, 1500), intArrayOf(255, 10, 255))
        val b = map(intArrayOf(1000, 1250, 1500), intArrayOf(255, 20, 255))
        val fused = DepthFusion.fuse(listOf(a, b), minConfidence = 64)

        assertEquals(0, fused.depthMillimeters[1].toInt())
        assertEquals(0, fused.confidenceAt(1))
    }

    @Test
    fun fuse_singleMapIsReturnedAsIs() {
        val only = map(intArrayOf(1000, 0, 1500), intArrayOf(255, 0, 255))
        assertSame(only, DepthFusion.fuse(listOf(only), minConfidence = 64))
    }
}
