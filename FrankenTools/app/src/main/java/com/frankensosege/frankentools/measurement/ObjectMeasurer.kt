package com.frankensosege.frankentools.measurement

sealed interface MeasurementResult {
    /** 터치 지점 주변에 사용 가능한 깊이가 없음. */
    data object NoTarget : MeasurementResult

    /** [dimensions]는 품질이 UNMEASURABLE이면 null임. */
    class Measured(
        val mask: ObjectMask,
        val distances: Distances,
        val dimensions: Dimensions?,
        val validPoints: Int,
        val validRatio: Float,
        val assessment: QualityAssessment,
    ) : MeasurementResult
}

/** Segmentation → Outlier 제거 → Point Cloud → 거리·OBB → 품질 판정 파이프라인. 워커 스레드에서 호출함. */
class ObjectMeasurer(
    private val segmenter: ObjectSegmenter = DepthRegionGrowingSegmenter(),
    private val evaluator: MeasurementQualityEvaluator = MeasurementQualityEvaluator(),
    private val minConfidence: Int = DepthDefaults.MIN_CONFIDENCE,
    private val planeRemover: SupportPlaneRemover = SupportPlaneRemover(),
) {
    fun measure(
        snapshot: DepthSnapshot,
        seedX: Int,
        seedY: Int,
        screenRightX: Float,
        screenRightY: Float,
    ): MeasurementResult {
        val map = snapshot.depth
        val initial = segmenter.segment(SegmentationInput(map, seedX, seedY)) ?: return MeasurementResult.NoTarget
        require(initial.width == map.width && initial.height == map.height) { "mask size must match depth size" }

        // 받침면이 검출되면 해당 픽셀을 제외한 깊이 맵에서 다시 분할함
        val planeY = planeRemover.detect(snapshot, initial, seedX, seedY)
        val targetMap = if (planeY != null) planeRemover.exclude(snapshot, planeY) else map
        val raw = if (planeY != null) {
            segmenter.segment(SegmentationInput(targetMap, seedX, seedY)) ?: return MeasurementResult.NoTarget
        } else {
            initial
        }

        // AI Segmenter의 마스크에는 무효 픽셀이 포함될 수 있으므로 유효 픽셀만 기하 계산에 사용함
        val usable = ObjectMask(map.width, map.height, BooleanArray(raw.pixels.size) { raw.pixels[it] && isUsable(targetMap, it) })
        val mask = GeometryEstimator.removeOutliers(map, usable)
        if (mask.count == 0) return MeasurementResult.NoTarget

        val cloud = GeometryEstimator.buildCloud(snapshot, mask)
        val distances = GeometryEstimator.distances(cloud)
        val ratio = validRatio(map, raw, mask)
        val assessment = evaluator.evaluate(
            validPoints = cloud.count,
            validRatio = ratio,
            representativeDistance = distances.representative,
            relativeDispersion = GeometryEstimator.relativeDispersion(map, mask),
        )
        val dimensions = if (assessment.quality == MeasurementQuality.UNMEASURABLE || cloud.count < 3) {
            null
        } else {
            GeometryEstimator.dimensions(
                cloud = cloud,
                screenRightX = screenRightX,
                screenRightY = screenRightY,
                pixelPitchMeters = distances.representative * 2f / (snapshot.intrinsics.fx + snapshot.intrinsics.fy),
            )
        }
        return MeasurementResult.Measured(mask, distances, dimensions, cloud.count, ratio, assessment)
    }

    private fun isUsable(map: DepthMap, index: Int): Boolean =
        map.confidenceAt(index) >= minConfidence && map.depthMeters(index) > 0f

    /**
     * 유효 비율 = 유효 점 / (유효 점 + 대상 내부의 무효 픽셀).
     * 대상 내부는 Segmenter 마스크에 포함되거나, 행과 열 양방향으로 유효 점 사이에 끼인 픽셀로 정의함.
     */
    private fun validRatio(map: DepthMap, raw: ObjectMask, mask: ObjectMask): Float {
        val rowMin = IntArray(map.height) { Int.MAX_VALUE }
        val rowMax = IntArray(map.height) { -1 }
        val colMin = IntArray(map.width) { Int.MAX_VALUE }
        val colMax = IntArray(map.width) { -1 }
        for (index in mask.pixels.indices) {
            if (!mask.pixels[index]) continue
            val x = index % map.width
            val y = index / map.width
            rowMin[y] = minOf(rowMin[y], x)
            rowMax[y] = maxOf(rowMax[y], x)
            colMin[x] = minOf(colMin[x], y)
            colMax[x] = maxOf(colMax[x], y)
        }
        var invalid = 0
        for (index in mask.pixels.indices) {
            if (mask.pixels[index] || isUsable(map, index)) continue
            val x = index % map.width
            val y = index / map.width
            val enclosed = x in rowMin[y]..rowMax[y] && y in colMin[x]..colMax[x]
            if (raw.pixels[index] || enclosed) invalid++
        }
        return mask.count.toFloat() / (mask.count + invalid)
    }
}
