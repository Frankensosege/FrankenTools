package com.frankensosege.frankentools.measurement

import org.junit.Assert.assertEquals
import org.junit.Test

class PointCloudBuilderTest {

    private val identity = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f,
    )

    private fun uniformMap(width: Int, height: Int, depthMm: Int, confidence: Int = 255) = DepthMap(
        width = width,
        height = height,
        depthMillimeters = ShortArray(width * height) { depthMm.toShort() },
        confidence = ByteArray(width * height) { confidence.toByte() },
    )

    @Test
    fun scaledTo_scalesFocalLengthAndPrincipalPoint() {
        val scaled = PinholeIntrinsics(500f, 500f, 320f, 240f, 640, 480).scaledTo(160, 120)
        assertEquals(125f, scaled.fx, 0.001f)
        assertEquals(125f, scaled.fy, 0.001f)
        assertEquals(80f, scaled.cx, 0.001f)
        assertEquals(60f, scaled.cy, 0.001f)
        assertEquals(160, scaled.width)
    }

    @Test
    fun centered_placesSquareAtImageCenter() {
        val region = DepthRegion.centered(width = 160, height = 90, fraction = 0.3f)
        assertEquals(DepthRegion(66, 31, 93, 58), region)
        assertEquals(729, region.pixelCount)
    }

    @Test
    fun build_excludesInvalidLowConfidenceAndOutOfRangePixels() {
        val map = DepthMap(
            width = 5,
            height = 1,
            depthMillimeters = shortArrayOf(0, 300, 1000, 6000, 2000),
            confidence = byteArrayOf(255.toByte(), 255.toByte(), 100, 255.toByte(), 200.toByte()),
        )
        val snapshot = DepthSnapshot(map, PinholeIntrinsics(100f, 100f, 2.5f, 0.5f, 5, 1), identity)
        val cloud = PointCloudBuilder.build(snapshot, DepthRegion.full(5, 1))
        assertEquals(1, cloud.count)
        assertEquals(2.0f, cloud.medianDepth(), 0.001f)
    }

    @Test
    fun build_planarSurface_extentMatchesPixelPitch() {
        val snapshot = DepthSnapshot(
            depth = uniformMap(11, 11, depthMm = 1000),
            intrinsics = PinholeIntrinsics(100f, 100f, 5.5f, 5.5f, 11, 11),
            cameraToWorld = identity,
        )
        val cloud = PointCloudBuilder.build(snapshot, DepthRegion.full(11, 11))
        assertEquals(121, cloud.count)
        assertEquals(1.0f, cloud.medianDepth(), 0.001f)
        assertEquals(0.10f, cloud.extentX(), 0.001f)
        assertEquals(0.10f, cloud.extentY(), 0.001f)
    }

    @Test
    fun cameraToWorld_flipsYZAndAppliesTranslation() {
        val out = FloatArray(3)
        CoordinateTransformer.cameraToWorld(identity, 0.1f, 0.2f, 1.0f, out, 0)
        assertEquals(0.1f, out[0], 0.0001f)
        assertEquals(-0.2f, out[1], 0.0001f)
        assertEquals(-1.0f, out[2], 0.0001f)

        val translated = identity.copyOf().also {
            it[12] = 1f
            it[13] = 2f
            it[14] = 3f
        }
        CoordinateTransformer.cameraToWorld(translated, 0.1f, 0.2f, 1.0f, out, 0)
        assertEquals(1.1f, out[0], 0.0001f)
        assertEquals(1.8f, out[1], 0.0001f)
        assertEquals(2.0f, out[2], 0.0001f)
    }
}