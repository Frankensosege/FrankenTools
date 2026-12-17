package com.frankensosege.frankentools.measurement

import kotlin.math.max
import kotlin.math.sqrt

/** Phase 4 잠정값. Phase 6 실기기 검증 후 확정함. */
data class SupportPlaneOptions(
    val minConfidence: Int = DepthDefaults.MIN_CONFIDENCE,
    val bandHalfMeters: Float = 0.015f,
    val removalMarginMeters: Float = 0.015f,
    val minPlanePoints: Int = 30,
    val minPlaneFraction: Float = 0.15f,
    /** 수평 두 방향 중 좁은 쪽의 표준편차 하한. 수직 면의 얇은 수평 단면을 받침면으로 오인하지 않기 위함. */
    val minHorizontalStdMeters: Float = 0.015f,
    val maxBelowFraction: Float = 0.05f,
    val minPointsAbove: Int = 50,
)

/**
 * ARCore 월드 좌표의 Y축(중력 반대 방향)을 이용해 대상 아래의 수평 받침면을 찾음.
 * 조건: 면으로 퍼진 밀집 높이이고, 그 아래에 점이 거의 없으며, 그 위에 대상 점이 있고, 터치 지점이 면 위에 있음.
 */
class SupportPlaneRemover(
    private val options: SupportPlaneOptions = SupportPlaneOptions(),
) {
    /** 받침면의 월드 Y(m)를 반환함. 조건을 만족하는 면이 없으면 null. */
    fun detect(snapshot: DepthSnapshot, mask: ObjectMask, seedX: Int, seedY: Int): Float? {
        val usable = ObjectMask(
            mask.width,
            mask.height,
            BooleanArray(mask.pixels.size) { mask.pixels[it] && isUsable(snapshot.depth, it) },
        )
        val cloud = GeometryEstimator.buildCloud(snapshot, usable)
        if (cloud.count < options.minPlanePoints + options.minPointsAbove) return null

        val heights = FloatArray(cloud.count) { cloud.world[it * 3 + 1] }
        heights.sort()
        val required = max(options.minPlanePoints, (cloud.count * options.minPlaneFraction).toInt())

        var start = 0
        var end = 0
        while (start < heights.size) {
            while (end < heights.size && heights[end] - heights[start] <= 2 * options.bandHalfMeters) end++
            if (start > cloud.count * options.maxBelowFraction) return null
            if (end - start >= required) {
                val planeY = densestCenter(heights, start)
                if (isHorizontallySpread(cloud, planeY)) {
                    val above = heights.count { it > planeY + options.removalMarginMeters }
                    if (above < options.minPointsAbove) return null
                    val seedHeight = seedHeight(snapshot, usable, seedX, seedY) ?: return null
                    return if (seedHeight > planeY + options.removalMarginMeters) planeY else null
                }
            }
            start++
        }
        return null
    }

    /** 받침면 높이(+여유) 이하의 픽셀을 신뢰도 0으로 만든 깊이 맵 사본을 반환함. 원본은 변경하지 않음. */
    fun exclude(snapshot: DepthSnapshot, planeY: Float): DepthMap {
        val map = snapshot.depth
        val confidence = map.confidence.copyOf()
        val camera = FloatArray(3)
        val world = FloatArray(3)
        for (index in confidence.indices) {
            val z = map.depthMeters(index)
            if (z <= 0f) continue
            worldOf(snapshot, index, z, camera, world)
            if (world[1] <= planeY + options.removalMarginMeters) confidence[index] = 0
        }
        return DepthMap(map.width, map.height, map.depthMillimeters, confidence)
    }

    /** [start]에서 시작하는 창을 위로 조금씩 옮기며 점이 가장 많은 창의 중앙값을 면 높이로 선택함. */
    private fun densestCenter(sorted: FloatArray, start: Int): Float {
        val window = 2 * options.bandHalfMeters
        var bestStart = start
        var bestEnd = start
        var i = start
        var j = start
        while (i < sorted.size && sorted[i] - sorted[start] <= window) {
            while (j < sorted.size && sorted[j] - sorted[i] <= window) j++
            if (j - i > bestEnd - bestStart) {
                bestStart = i
                bestEnd = j
            }
            i++
        }
        return sorted[(bestStart + bestEnd - 1) / 2]
    }

    private fun isHorizontallySpread(cloud: PointCloud, planeY: Float): Boolean {
        var n = 0
        var sx = 0.0
        var sz = 0.0
        var sxx = 0.0
        var szz = 0.0
        var sxz = 0.0
        for (i in 0 until cloud.count) {
            val y = cloud.world[i * 3 + 1]
            if (y < planeY - options.bandHalfMeters || y > planeY + options.bandHalfMeters) continue
            val x = cloud.world[i * 3].toDouble()
            val z = cloud.world[i * 3 + 2].toDouble()
            n++
            sx += x
            sz += z
            sxx += x * x
            szz += z * z
            sxz += x * z
        }
        if (n < options.minPlanePoints) return false
        val varX = sxx / n - (sx / n) * (sx / n)
        val varZ = szz / n - (sz / n) * (sz / n)
        val covXZ = sxz / n - (sx / n) * (sz / n)
        val half = (varX - varZ) / 2
        val smaller = (varX + varZ) / 2 - sqrt(half * half + covXZ * covXZ)
        return sqrt(max(smaller, 0.0)) >= options.minHorizontalStdMeters
    }

    private fun seedHeight(snapshot: DepthSnapshot, usable: ObjectMask, seedX: Int, seedY: Int): Float? {
        var best = -1
        var bestDistance = Int.MAX_VALUE
        for (index in usable.pixels.indices) {
            if (!usable.pixels[index]) continue
            val dx = index % usable.width - seedX
            val dy = index / usable.width - seedY
            val distance = dx * dx + dy * dy
            if (distance < bestDistance) {
                bestDistance = distance
                best = index
            }
        }
        if (best < 0) return null
        val world = FloatArray(3)
        worldOf(snapshot, best, snapshot.depth.depthMeters(best), FloatArray(3), world)
        return world[1]
    }

    private fun worldOf(snapshot: DepthSnapshot, index: Int, z: Float, camera: FloatArray, world: FloatArray) {
        val width = snapshot.depth.width
        CoordinateTransformer.backProject(index % width + 0.5f, index / width + 0.5f, z, snapshot.intrinsics, camera, 0)
        CoordinateTransformer.cameraToWorld(snapshot.cameraToWorld, camera[0], camera[1], camera[2], world, 0)
    }

    private fun isUsable(map: DepthMap, index: Int): Boolean =
        map.confidenceAt(index) >= options.minConfidence && map.depthMeters(index) > 0f
}
