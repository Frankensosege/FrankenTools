package com.frankensosege.frankentools.measurement

import java.util.Arrays

/**
 * 짧은 시간에 수집한 여러 Raw Depth 프레임을 픽셀별로 합쳐 신뢰도 부족으로 생긴 구멍을 줄임.
 * 기기가 거의 고정된 상태를 전제로 하며, 신뢰도가 [minConfidence] 이상인 샘플의 중앙값을 사용함.
 * 융합된 픽셀의 신뢰도는 255, 유효 샘플이 없는 픽셀은 깊이 0·신뢰도 0으로 둠.
 */
object DepthFusion {

    fun fuse(maps: List<DepthMap>, minConfidence: Int): DepthMap {
        require(maps.isNotEmpty()) { "maps must not be empty" }
        val first = maps[0]
        if (maps.size == 1) return first

        val size = first.width * first.height
        val depth = ShortArray(size)
        val confidence = ByteArray(size)
        val samples = IntArray(maps.size)
        val compatible = maps.filter { it.width == first.width && it.height == first.height }

        for (index in 0 until size) {
            var n = 0
            for (map in compatible) {
                if (map.confidenceAt(index) < minConfidence) continue
                val millimeters = map.depthMillimeters[index].toInt() and 0xFFFF
                if (millimeters > 0) samples[n++] = millimeters
            }
            if (n == 0) continue
            Arrays.sort(samples, 0, n)
            val median = if (n % 2 == 1) samples[n / 2] else (samples[n / 2 - 1] + samples[n / 2]) / 2
            depth[index] = median.toShort()
            confidence[index] = 255.toByte()
        }
        return DepthMap(first.width, first.height, depth, confidence)
    }
}
