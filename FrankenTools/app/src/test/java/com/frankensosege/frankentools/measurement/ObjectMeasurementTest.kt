package com.frankensosege.frankentools.measurement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class ObjectMeasurementTest {

    private val identity = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f,
    )

    private val width = 60
    private val height = 40

    private fun map(confidence: (Int, Int) -> Int = { _, _ -> 255 }, depthMm: (Int, Int) -> Int) = DepthMap(
        width = width,
        height = height,
        depthMillimeters = ShortArray(width * height) { depthMm(it % width, it / width).toShort() },
        confidence = ByteArray(width * height) { confidence(it % width, it / width).toByte() },
    )

    private fun snapshot(depth: DepthMap) =
        DepthSnapshot(depth, PinholeIntrinsics(100f, 100f, 30f, 20f, width, height), identity)

    private fun mask(predicate: (Int, Int) -> Boolean) =
        ObjectMask(width, height, BooleanArray(width * height) { predicate(it % width, it / width) })

    /** 30x20 픽셀, 1m 거리의 정면 평판과 2m 배경. */
    private fun frontPlate() = map { x, y -> if (x in 15 until 45 && y in 10 until 30) 1000 else 2000 }

    /** 원점 기준 회전된 평면 직사각형 점군(z = 1m). */
    private fun rectangleCloud(w: Float, h: Float, degrees: Double): PointCloud {
        val n = 21
        val points = FloatArray(n * n * 3)
        val rad = Math.toRadians(degrees)
        for (j in 0 until n) {
            for (i in 0 until n) {
                val px = (i / (n - 1f) - 0.5f) * w
                val py = (j / (n - 1f) - 0.5f) * h
                val offset = (j * n + i) * 3
                points[offset] = (px * cos(rad) - py * sin(rad)).toFloat()
                points[offset + 1] = (px * sin(rad) + py * cos(rad)).toFloat()
                points[offset + 2] = 1f
            }
        }
        return PointCloud(n * n, points, points.copyOf())
    }

    @Test
    fun regionGrowing_stopsAtDepthDiscontinuity() {
        val result = DepthRegionGrowingSegmenter().segment(SegmentationInput(frontPlate(), 30, 20))!!
        assertEquals(600, result.count)
        assertFalse(result.contains(14, 20))
    }

    @Test
    fun regionGrowing_bridgesSinglePixelHoles() {
        val depth = map { x, y -> if (x == 30) 0 else if (x in 15 until 45 && y in 10 until 30) 1000 else 2000 }
        val result = DepthRegionGrowingSegmenter().segment(SegmentationInput(depth, 20, 20))!!
        assertTrue(result.contains(29, 20))
        assertTrue(result.contains(31, 20))
        assertFalse(result.contains(30, 20))
    }

    @Test
    fun regionGrowing_usesNearestValidSeed() {
        val depth = map { x, y -> if (x == 30 && y == 20) 0 else if (x in 15 until 45 && y in 10 until 30) 1000 else 2000 }
        val result = DepthRegionGrowingSegmenter().segment(SegmentationInput(depth, 30, 20))!!
        assertEquals(599, result.count)
    }

    @Test
    fun regionGrowing_returnsNullWithoutUsableDepth() {
        assertNull(DepthRegionGrowingSegmenter().segment(SegmentationInput(map { _, _ -> 0 }, 30, 20)))
        assertNull(DepthRegionGrowingSegmenter().segment(SegmentationInput(frontPlate(), -1, 20)))
    }

    @Test
    fun removeOutliers_dropsBackgroundPixels() {
        val depth = frontPlate()
        val contaminated = mask { x, y -> (x in 15 until 45 && y in 10 until 30) || (x in 45 until 48 && y in 10 until 30) }
        val result = GeometryEstimator.removeOutliers(depth, contaminated)
        assertEquals(600, result.count)
        assertFalse(result.contains(46, 20))
    }

    @Test
    fun largestComponent_dropsDetachedIsland() {
        val input = mask { x, y -> (x in 5 until 25 && y in 5 until 25) || (x in 40 until 45 && y in 5 until 10) }
        val result = GeometryEstimator.largestComponent(input)
        assertEquals(400, result.count)
        assertFalse(result.contains(42, 7))
    }

    @Test
    fun distances_medianSurfaceAndCenter() {
        val points = FloatArray(101 * 3) { if (it % 3 == 2) 1f + (it / 3) * 0.01f else 0f }
        val result = GeometryEstimator.distances(PointCloud(101, points, points.copyOf()))
        assertEquals(1.50f, result.representative, 0.001f)
        assertEquals(1.05f, result.surface, 0.001f)
        assertEquals(1.50f, result.center, 0.001f)
    }

    @Test
    fun dimensions_axisAlignedRectangle() {
        val result = GeometryEstimator.dimensions(rectangleCloud(0.4f, 0.2f, 0.0), 1f, 0f)
        assertEquals(0.4f, result.width, 0.005f)
        assertEquals(0.2f, result.height, 0.005f)
        assertEquals(0f, result.depth, 0.005f)
    }

    @Test
    fun dimensions_screenRightAlongImageY_swapsWidthAndHeight() {
        val result = GeometryEstimator.dimensions(rectangleCloud(0.4f, 0.2f, 0.0), 0f, 1f)
        assertEquals(0.2f, result.width, 0.005f)
        assertEquals(0.4f, result.height, 0.005f)
    }

    @Test
    fun dimensions_rotatedRectangle() {
        val result = GeometryEstimator.dimensions(rectangleCloud(0.4f, 0.2f, 25.0), 1f, 0f)
        assertEquals(0.4f, result.width, 0.01f)
        assertEquals(0.2f, result.height, 0.01f)
    }

    @Test
    fun dimensions_rotatedSquare_isNotMeasuredAlongDiagonal() {
        val result = GeometryEstimator.dimensions(rectangleCloud(0.3f, 0.3f, 30.0), 1f, 0f)
        assertEquals(0.3f, result.width, 0.01f)
        assertEquals(0.3f, result.height, 0.01f)
    }

    @Test
    fun quality_boundaries() {
        val evaluator = MeasurementQualityEvaluator()
        fun quality(points: Int, ratio: Float, distance: Float, dispersion: Float = 0.01f) =
            evaluator.evaluate(points, ratio, distance, dispersion).quality

        assertEquals(MeasurementQuality.UNMEASURABLE, quality(49, 0.9f, 1f))
        assertEquals(MeasurementQuality.UNMEASURABLE, quality(300, 0.19f, 1f))
        assertEquals(MeasurementQuality.UNMEASURABLE, quality(300, 0.9f, 0.49f))
        assertEquals(MeasurementQuality.UNMEASURABLE, quality(300, 0.9f, 5.01f))
        assertEquals(MeasurementQuality.CAUTION, quality(50, 0.20f, 0.5f))
        assertEquals(MeasurementQuality.CAUTION, quality(199, 0.9f, 1f))
        assertEquals(MeasurementQuality.CAUTION, quality(300, 0.59f, 1f))
        assertEquals(MeasurementQuality.CAUTION, quality(300, 0.9f, 1f, dispersion = 0.09f))
        assertEquals(MeasurementQuality.GOOD, quality(200, 0.60f, 5f))
    }

    @Test
    fun measure_frontPlate_isGoodWithExpectedSize() {
        val result = ObjectMeasurer().measure(snapshot(frontPlate()), 30, 20, 1f, 0f) as MeasurementResult.Measured
        assertEquals(MeasurementQuality.GOOD, result.assessment.quality)
        assertEquals(1.0f, result.distances.representative, 0.001f)
        assertEquals(0.30f, result.dimensions!!.width, 0.01f)
        assertEquals(0.20f, result.dimensions!!.height, 0.01f)
    }

    @Test
    fun measure_lowConfidenceInterior_lowersValidRatio() {
        val depth = map(confidence = { x, y -> if (x in 24 until 36 && y in 14 until 26) 0 else 255 }) { x, y ->
            if (x in 15 until 45 && y in 10 until 30) 1000 else 2000
        }
        val result = ObjectMeasurer().measure(snapshot(depth), 17, 12, 1f, 0f) as MeasurementResult.Measured
        assertEquals(456, result.validPoints)
        assertEquals(0.76f, result.validRatio, 0.001f)
    }

    @Test
    fun measure_tooClose_isUnmeasurableWithoutDimensions() {
        val depth = map { x, y -> if (x in 15 until 45 && y in 10 until 30) 400 else 2000 }
        val result = ObjectMeasurer().measure(snapshot(depth), 30, 20, 1f, 0f) as MeasurementResult.Measured
        assertEquals(MeasurementQuality.UNMEASURABLE, result.assessment.quality)
        assertTrue(QualityReason.OUT_OF_RANGE in result.assessment.reasons)
        assertNull(result.dimensions)
    }

    @Test
    fun measure_noDepth_returnsNoTarget() {
        val result = ObjectMeasurer().measure(snapshot(map { _, _ -> 0 }), 30, 20, 1f, 0f)
        assertEquals(MeasurementResult.NoTarget, result)
    }
}
