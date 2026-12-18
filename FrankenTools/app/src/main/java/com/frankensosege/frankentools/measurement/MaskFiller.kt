package com.frankensosege.frankentools.measurement

import kotlin.math.max
import kotlin.math.min

/**
 * 표시 전용 마스크 보정. Raw Depth의 빈 픽셀(저신뢰도 등)로 생긴 구멍을 메워 사물 전체가 덮이게 함.
 * 치수·거리 계산에는 사용하지 않음(계산은 유효 픽셀만 사용).
 */
object MaskFiller {

    /** 행 방향과 열 방향 양쪽에서 마스크 픽셀 사이에 끼인 픽셀을 추가함. 오목한 외곽(L자 등)은 메우지 않음. */
    fun fillEnclosed(mask: ObjectMask): ObjectMask {
        val rowMin = IntArray(mask.height) { Int.MAX_VALUE }
        val rowMax = IntArray(mask.height) { -1 }
        val colMin = IntArray(mask.width) { Int.MAX_VALUE }
        val colMax = IntArray(mask.width) { -1 }
        for (index in mask.pixels.indices) {
            if (!mask.pixels[index]) continue
            val x = index % mask.width
            val y = index / mask.width
            rowMin[y] = min(rowMin[y], x)
            rowMax[y] = max(rowMax[y], x)
            colMin[x] = min(colMin[x], y)
            colMax[x] = max(colMax[x], y)
        }
        val filled = BooleanArray(mask.pixels.size) { index ->
            val x = index % mask.width
            val y = index / mask.width
            mask.pixels[index] || (x in rowMin[y]..rowMax[y] && y in colMin[x]..colMax[x])
        }
        return ObjectMask(mask.width, mask.height, filled)
    }

    /**
     * 구멍 픽셀의 깊이는 주변 마스크 픽셀 깊이의 중앙값으로 채워 표시용 월드 점군을 만듦.
     * 주변에 마스크 픽셀이 없는 구멍은 제외함.
     */
    fun displayCloud(snapshot: DepthSnapshot, mask: ObjectMask, searchRadius: Int = 6): PointCloud {
        val map = snapshot.depth
        val filled = fillEnclosed(mask)
        val camera = FloatArray(filled.count * 3)
        val world = FloatArray(filled.count * 3)
        val neighbors = FloatArray((2 * searchRadius + 1) * (2 * searchRadius + 1))
        var count = 0
        for (index in filled.pixels.indices) {
            if (!filled.pixels[index]) continue
            val x = index % map.width
            val y = index / map.width
            val depth = if (mask.pixels[index]) {
                map.depthMeters(index)
            } else {
                medianNeighborDepth(map, mask, x, y, searchRadius, neighbors)
            }
            if (depth <= 0f) continue
            val offset = count * 3
            CoordinateTransformer.backProject(x + 0.5f, y + 0.5f, depth, snapshot.intrinsics, camera, offset)
            CoordinateTransformer.cameraToWorld(
                snapshot.cameraToWorld,
                camera[offset],
                camera[offset + 1],
                camera[offset + 2],
                world,
                offset,
            )
            count++
        }
        return PointCloud(count, camera.copyOf(count * 3), world.copyOf(count * 3))
    }

    private fun medianNeighborDepth(
        map: DepthMap,
        mask: ObjectMask,
        x: Int,
        y: Int,
        radius: Int,
        buffer: FloatArray,
    ): Float {
        var n = 0
        for (ny in (y - radius).coerceAtLeast(0)..(y + radius).coerceAtMost(map.height - 1)) {
            for (nx in (x - radius).coerceAtLeast(0)..(x + radius).coerceAtMost(map.width - 1)) {
                val index = ny * map.width + nx
                if (mask.pixels[index]) buffer[n++] = map.depthMeters(index)
            }
        }
        if (n == 0) return 0f
        buffer.sort(0, n)
        return buffer[n / 2]
    }
}
