package com.frankensosege.frankentools.measurement

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** 단위는 모두 m. */
data class Distances(
    val representative: Float,
    val surface: Float,
    val center: Float,
)

/** 단위는 모두 m. */
data class Dimensions(
    val width: Float,
    val height: Float,
    val depth: Float,
)

object GeometryEstimator {

    private const val MAD_TO_SIGMA = 1.4826f
    private const val SURFACE_PERCENTILE = 0.05f
    private const val JACOBI_MAX_ITERATIONS = 50
    private const val JACOBI_EPSILON = 1e-14
    private const val RIGHT_ANGLE_STEPS = 180

    /**
     * 마스크 내 깊이 중앙값 ± k×MAD 밖의 픽셀을 제거한 뒤 최대 연결 성분만 남김.
     * [minSigmaMeters]는 평면처럼 MAD가 0에 가까울 때 과도한 제거를 막는 하한임.
     */
    fun removeOutliers(
        depth: DepthMap,
        mask: ObjectMask,
        k: Float = 3f,
        minSigmaMeters: Float = 0.01f,
        linkRadius: Int = 2,
    ): ObjectMask {
        if (mask.count == 0) return mask
        val depths = maskedDepths(depth, mask)
        val median = medianOfSorted(depths)
        val limit = k * max(MAD_TO_SIGMA * madOf(depths, median), minSigmaMeters)
        val kept = BooleanArray(mask.pixels.size) { index ->
            mask.pixels[index] && abs(depth.depthMeters(index) - median) <= limit
        }
        return largestComponent(ObjectMask(mask.width, mask.height, kept), linkRadius)
    }

    fun largestComponent(mask: ObjectMask, linkRadius: Int = 2): ObjectMask {
        val size = mask.pixels.size
        val visited = BooleanArray(size)
        val queue = IntArray(size)
        var bestPixels = IntArray(0)

        for (start in 0 until size) {
            if (!mask.pixels[start] || visited[start]) continue
            var head = 0
            var tail = 0
            visited[start] = true
            queue[tail++] = start
            while (head < tail) {
                val current = queue[head++]
                val cx = current % mask.width
                val cy = current / mask.width
                for (y in (cy - linkRadius).coerceAtLeast(0)..(cy + linkRadius).coerceAtMost(mask.height - 1)) {
                    for (x in (cx - linkRadius).coerceAtLeast(0)..(cx + linkRadius).coerceAtMost(mask.width - 1)) {
                        val index = y * mask.width + x
                        if (!mask.pixels[index] || visited[index]) continue
                        visited[index] = true
                        queue[tail++] = index
                    }
                }
            }
            if (tail > bestPixels.size) bestPixels = queue.copyOf(tail)
        }

        val result = BooleanArray(size)
        bestPixels.forEach { result[it] = true }
        return ObjectMask(mask.width, mask.height, result)
    }

    /** 마스크 내부의 유효 픽셀만 역투영함. 거리 범위로 점을 자르지 않음. */
    fun buildCloud(snapshot: DepthSnapshot, mask: ObjectMask): PointCloud {
        val map = snapshot.depth
        val camera = FloatArray(mask.count * 3)
        val world = FloatArray(mask.count * 3)
        var count = 0
        for (index in mask.pixels.indices) {
            if (!mask.pixels[index]) continue
            val z = map.depthMeters(index)
            if (z <= 0f) continue
            val offset = count * 3
            val u = index % map.width + 0.5f
            val v = index / map.width + 0.5f
            CoordinateTransformer.backProject(u, v, z, snapshot.intrinsics, camera, offset)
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

    fun distances(cloud: PointCloud): Distances {
        require(cloud.count > 0) { "cloud must not be empty" }
        val depths = FloatArray(cloud.count) { cloud.camera[it * 3 + 2] }
        depths.sort()
        val c = centroid(cloud)
        return Distances(
            representative = medianOfSorted(depths),
            surface = depths[((cloud.count - 1) * SURFACE_PERCENTILE).toInt()],
            center = sqrt(c[0] * c[0] + c[1] * c[1] + c[2] * c[2]).toFloat(),
        )
    }

    /**
     * PCA 3축 중 광축(z)과 가장 평행한 축을 깊이 축으로 두고, 그에 수직인 평면에서
     * 최소 면적 직사각형(OBB)을 탐색함. 정사각형 면처럼 두 고유값이 같아도 대각선 축이 선택되지 않음.
     *
     * [screenRightX], [screenRightY]는 "화면 오른쪽"을 깊이 이미지 좌표(x 오른쪽, y 아래)로 나타낸 방향임.
     * [pixelPitchMeters]는 픽셀 중심 간 범위가 양끝 반 픽셀씩 짧은 것을 보정하는 값임(가로·세로에만 적용).
     */
    fun dimensions(
        cloud: PointCloud,
        screenRightX: Float,
        screenRightY: Float,
        pixelPitchMeters: Float = 0f,
    ): Dimensions {
        require(cloud.count >= 3) { "at least 3 points are required" }
        val c = centroid(cloud)
        val axes = principalAxes(cloud, c)
        val depthIndex = axes.indices.maxByOrNull { abs(axes[it][2]) } ?: 2
        val depthAxis = axes[depthIndex]
        val inPlane = axes.filterIndexed { index, _ -> index != depthIndex }
        val a = inPlane[0]
        val b = inPlane[1]

        var bestArea = Double.POSITIVE_INFINITY
        var width = 0.0
        var height = 0.0
        for (step in 0 until RIGHT_ANGLE_STEPS) {
            val angle = step * (Math.PI / 2) / RIGHT_ANGLE_STEPS
            val u = DoubleArray(3) { cos(angle) * a[it] + sin(angle) * b[it] }
            val v = DoubleArray(3) { -sin(angle) * a[it] + cos(angle) * b[it] }
            val lengthU = extentAlong(cloud, u)
            val lengthV = extentAlong(cloud, v)
            val area = lengthU * lengthV
            if (area < bestArea) {
                bestArea = area
                val alignU = abs(u[0] * screenRightX + u[1] * screenRightY)
                val alignV = abs(v[0] * screenRightX + v[1] * screenRightY)
                width = if (alignU >= alignV) lengthU else lengthV
                height = if (alignU >= alignV) lengthV else lengthU
            }
        }
        return Dimensions(
            width = width.toFloat() + pixelPitchMeters,
            height = height.toFloat() + pixelPitchMeters,
            depth = extentAlong(cloud, depthAxis).toFloat(),
        )
    }

    /** 중앙값 대비 상대 깊이 분산(1.4826×MAD / 중앙값). */
    fun relativeDispersion(depth: DepthMap, mask: ObjectMask): Float {
        if (mask.count == 0) return 0f
        val depths = maskedDepths(depth, mask)
        val median = medianOfSorted(depths)
        if (median <= 0f) return 0f
        return MAD_TO_SIGMA * madOf(depths, median) / median
    }

    private fun maskedDepths(depth: DepthMap, mask: ObjectMask): FloatArray {
        val values = FloatArray(mask.count)
        var n = 0
        for (index in mask.pixels.indices) {
            if (mask.pixels[index]) values[n++] = depth.depthMeters(index)
        }
        values.sort()
        return values
    }

    private fun medianOfSorted(sorted: FloatArray): Float {
        val n = sorted.size
        return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2f
    }

    private fun madOf(values: FloatArray, median: Float): Float {
        val deviations = FloatArray(values.size) { abs(values[it] - median) }
        deviations.sort()
        return medianOfSorted(deviations)
    }

    private fun centroid(cloud: PointCloud): DoubleArray {
        val sum = DoubleArray(3)
        for (i in 0 until cloud.count) {
            for (axis in 0..2) sum[axis] += cloud.camera[i * 3 + axis]
        }
        return DoubleArray(3) { sum[it] / cloud.count }
    }

    private fun extentAlong(cloud: PointCloud, axis: DoubleArray): Double {
        var min = Double.POSITIVE_INFINITY
        var max = Double.NEGATIVE_INFINITY
        for (i in 0 until cloud.count) {
            val p = cloud.camera[i * 3] * axis[0] +
                cloud.camera[i * 3 + 1] * axis[1] +
                cloud.camera[i * 3 + 2] * axis[2]
            if (p < min) min = p
            if (p > max) max = p
        }
        return max - min
    }

    /** 3x3 공분산 행렬을 Jacobi 회전으로 대각화해 단위 고유벡터 3개를 반환함. */
    private fun principalAxes(cloud: PointCloud, c: DoubleArray): List<DoubleArray> {
        val m = Array(3) { DoubleArray(3) }
        for (i in 0 until cloud.count) {
            for (row in 0..2) {
                for (col in 0..2) {
                    m[row][col] += (cloud.camera[i * 3 + row] - c[row]) * (cloud.camera[i * 3 + col] - c[col])
                }
            }
        }
        for (row in 0..2) for (col in 0..2) m[row][col] /= cloud.count.toDouble()

        val vectors = Array(3) { row -> DoubleArray(3) { col -> if (row == col) 1.0 else 0.0 } }
        repeat(JACOBI_MAX_ITERATIONS) {
            var p = 0
            var q = 1
            if (abs(m[0][2]) > abs(m[p][q])) {
                p = 0
                q = 2
            }
            if (abs(m[1][2]) > abs(m[p][q])) {
                p = 1
                q = 2
            }
            if (abs(m[p][q]) < JACOBI_EPSILON) return@repeat

            val theta = 0.5 * kotlin.math.atan2(2 * m[p][q], m[q][q] - m[p][p])
            val cs = cos(theta)
            val sn = sin(theta)
            for (k in 0..2) {
                val kp = m[k][p]
                val kq = m[k][q]
                m[k][p] = cs * kp - sn * kq
                m[k][q] = sn * kp + cs * kq
            }
            for (k in 0..2) {
                val pk = m[p][k]
                val qk = m[q][k]
                m[p][k] = cs * pk - sn * qk
                m[q][k] = sn * pk + cs * qk
            }
            for (k in 0..2) {
                val kp = vectors[k][p]
                val kq = vectors[k][q]
                vectors[k][p] = cs * kp - sn * kq
                vectors[k][q] = sn * kp + cs * kq
            }
        }
        return List(3) { col -> DoubleArray(3) { row -> vectors[row][col] } }
    }
}
