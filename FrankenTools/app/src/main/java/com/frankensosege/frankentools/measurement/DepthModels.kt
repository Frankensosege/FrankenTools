package com.frankensosege.frankentools.measurement

/** 깊이 이미지의 mm 값(0=무효)과 신뢰도(0~255)를 행 우선 배열로 보관함. */
class DepthMap(
    val width: Int,
    val height: Int,
    val depthMillimeters: ShortArray,
    val confidence: ByteArray,
) {
    fun depthMeters(index: Int): Float = (depthMillimeters[index].toInt() and 0xFFFF) / 1000f

    fun confidenceAt(index: Int): Int = confidence[index].toInt() and 0xFF
}

data class PinholeIntrinsics(
    val fx: Float,
    val fy: Float,
    val cx: Float,
    val cy: Float,
    val width: Int,
    val height: Int,
) {
    /** 다른 해상도 이미지용으로 초점거리·주점을 비율 스케일링함. */
    fun scaledTo(newWidth: Int, newHeight: Int): PinholeIntrinsics {
        val scaleX = newWidth.toFloat() / width
        val scaleY = newHeight.toFloat() / height
        return PinholeIntrinsics(
            fx = fx * scaleX,
            fy = fy * scaleY,
            cx = cx * scaleX,
            cy = cy * scaleY,
            width = newWidth,
            height = newHeight,
        )
    }
}

/** 깊이 이미지 한 장과 정합된 intrinsics(깊이 해상도 기준), 카메라→월드 4x4 열 우선 행렬. */
class DepthSnapshot(
    val depth: DepthMap,
    val intrinsics: PinholeIntrinsics,
    val cameraToWorld: FloatArray,
)

/** 깊이 이미지 좌표 영역. right/bottom은 포함하지 않음. */
data class DepthRegion(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val pixelCount: Int get() = (right - left).coerceAtLeast(0) * (bottom - top).coerceAtLeast(0)

    fun clampedTo(width: Int, height: Int): DepthRegion = DepthRegion(
        left = left.coerceIn(0, width),
        top = top.coerceIn(0, height),
        right = right.coerceIn(0, width),
        bottom = bottom.coerceIn(0, height),
    )

    companion object {
        fun full(width: Int, height: Int): DepthRegion = DepthRegion(0, 0, width, height)

        /** 짧은 변 기준 [fraction] 비율의 정사각형을 이미지 중앙에 배치함. */
        fun centered(width: Int, height: Int, fraction: Float): DepthRegion {
            val side = (minOf(width, height) * fraction).toInt().coerceAtLeast(1)
            val left = (width - side) / 2
            val top = (height - side) / 2
            return DepthRegion(left, top, left + side, top + side)
        }
    }
}