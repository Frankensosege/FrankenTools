package com.frankensosege.frankentools.measurement

import kotlin.math.abs
import kotlin.math.max

/** Phase 4 잠정값. Phase 6 실기기 검증 후 확정함. */
data class RegionGrowingOptions(
    val minConfidence: Int = DepthDefaults.MIN_CONFIDENCE,
    val seedSearchRadius: Int = 4,
    /** Raw Depth의 빈 픽셀을 건너뛰기 위한 이웃 탐색 반경(픽셀). */
    val neighborRadius: Int = 2,
    val minStepMeters: Float = 0.03f,
    val relativeStep: Float = 0.03f,
    val maxSeedDeltaMeters: Float = 0.6f,
)

/**
 * 터치 지점에서 깊이가 연속적인 픽셀로 영역을 확장하는 임시 Segmenter(Phase 5에서 AI 모델로 교체).
 * 거리 범위(0.5~5m)는 여기서 적용하지 않음. 범위 밖 판정은 대표 거리 기준으로 품질 판정기가 수행함.
 */
class DepthRegionGrowingSegmenter(
    private val options: RegionGrowingOptions = RegionGrowingOptions(),
) : ObjectSegmenter {

    override fun segment(input: SegmentationInput): ObjectMask? {
        val map = input.depth
        if (input.seedX !in 0 until map.width || input.seedY !in 0 until map.height) return null
        val seed = findSeed(map, input.seedX, input.seedY) ?: return null
        val seedDepth = map.depthMeters(seed)

        val size = map.width * map.height
        val pixels = BooleanArray(size)
        val queue = IntArray(size)
        var head = 0
        var tail = 0
        pixels[seed] = true
        queue[tail++] = seed

        val r = options.neighborRadius
        while (head < tail) {
            val current = queue[head++]
            val cx = current % map.width
            val cy = current / map.width
            val depth = map.depthMeters(current)
            val tolerance = max(options.minStepMeters, depth * options.relativeStep)

            for (y in (cy - r).coerceAtLeast(0)..(cy + r).coerceAtMost(map.height - 1)) {
                for (x in (cx - r).coerceAtLeast(0)..(cx + r).coerceAtMost(map.width - 1)) {
                    val index = y * map.width + x
                    if (pixels[index] || !isUsable(map, index)) continue
                    val candidate = map.depthMeters(index)
                    if (abs(candidate - depth) > tolerance) continue
                    if (abs(candidate - seedDepth) > options.maxSeedDeltaMeters) continue
                    pixels[index] = true
                    queue[tail++] = index
                }
            }
        }
        return ObjectMask(map.width, map.height, pixels)
    }

    private fun isUsable(map: DepthMap, index: Int): Boolean =
        map.confidenceAt(index) >= options.minConfidence && map.depthMeters(index) > 0f

    /** 터치 픽셀에서 가장 가까운 유효 픽셀을 시작점으로 선택함. */
    private fun findSeed(map: DepthMap, sx: Int, sy: Int): Int? {
        var best: Int? = null
        var bestDistance = Int.MAX_VALUE
        val r = options.seedSearchRadius
        for (y in (sy - r).coerceAtLeast(0)..(sy + r).coerceAtMost(map.height - 1)) {
            for (x in (sx - r).coerceAtLeast(0)..(sx + r).coerceAtMost(map.width - 1)) {
                val index = y * map.width + x
                if (!isUsable(map, index)) continue
                val distance = (x - sx) * (x - sx) + (y - sy) * (y - sy)
                if (distance < bestDistance) {
                    bestDistance = distance
                    best = index
                }
            }
        }
        return best
    }
}
