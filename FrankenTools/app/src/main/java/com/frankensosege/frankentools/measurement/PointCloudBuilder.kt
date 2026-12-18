package com.frankensosege.frankentools.measurement

/** Phase 3 잠정값. Phase 6 실기기 검증 후 확정함. */
object DepthDefaults {
    const val MIN_CONFIDENCE = 64 // Phase 4 실기기 로그 기반으로 128에서 완화(잠정)
    const val MIN_DEPTH_METERS = 0.5f
    const val MAX_DEPTH_METERS = 5.0f
    const val ROI_FRACTION = 0.3f
    const val BAND_HALF_WIDTH_METERS = 0.07f
}

data class BuildOptions(
    val minDepthMeters: Float = DepthDefaults.MIN_DEPTH_METERS,
    val maxDepthMeters: Float = DepthDefaults.MAX_DEPTH_METERS,
    val minConfidence: Int = DepthDefaults.MIN_CONFIDENCE,
)

/** [camera]는 비전 규약 카메라 좌표, [world]는 월드 좌표이며 각각 count * 3 길이(x, y, z 순)임. */
class PointCloud(
    val count: Int,
    val camera: FloatArray,
    val world: FloatArray,
) {
    fun medianDepth(): Float {
        if (count == 0) return 0f
        val depths = FloatArray(count) { camera[it * 3 + 2] }
        depths.sort()
        return if (count % 2 == 1) {
            depths[count / 2]
        } else {
            (depths[count / 2 - 1] + depths[count / 2]) / 2f
        }
    }

    fun extentX(): Float = extent(axis = 0)

    fun extentY(): Float = extent(axis = 1)

    private fun extent(axis: Int): Float {
        if (count == 0) return 0f
        var min = Float.POSITIVE_INFINITY
        var max = Float.NEGATIVE_INFINITY
        for (i in 0 until count) {
            val value = camera[i * 3 + axis]
            if (value < min) min = value
            if (value > max) max = value
        }
        return max - min
    }
}

object PointCloudBuilder {

    fun build(
        snapshot: DepthSnapshot,
        region: DepthRegion,
        options: BuildOptions = BuildOptions(),
    ): PointCloud {
        val map = snapshot.depth
        val clamped = region.clampedTo(map.width, map.height)
        val capacity = clamped.pixelCount
        val camera = FloatArray(capacity * 3)
        val world = FloatArray(capacity * 3)
        var count = 0

        for (y in clamped.top until clamped.bottom) {
            for (x in clamped.left until clamped.right) {
                val index = y * map.width + x
                if (map.confidenceAt(index) < options.minConfidence) continue
                val depth = map.depthMeters(index)
                if (depth <= 0f || depth < options.minDepthMeters || depth > options.maxDepthMeters) continue

                val offset = count * 3
                // 픽셀 중심 좌표(+0.5)로 역투영함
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
        }
        return PointCloud(count = count, camera = camera.copyOf(count * 3), world = world.copyOf(count * 3))
    }
}