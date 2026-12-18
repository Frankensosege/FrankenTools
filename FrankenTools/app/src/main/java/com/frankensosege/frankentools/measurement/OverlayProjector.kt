package com.frankensosege.frankentools.measurement

/** 화면 정규화 좌표(0~1, 좌상단 원점)의 점 목록. [xy]는 count * 2 길이(x, y 순)임. */
class OverlayPoints(
    val count: Int,
    val xy: FloatArray,
    /** 깊이 픽셀 한 칸의 화면 크기(정규화 좌표 변화량). 0이면 알 수 없음. */
    val pitchX: Float = 0f,
    val pitchY: Float = 0f,
)

object OverlayProjector {

    /**
     * 월드 좌표 점을 4x4 열 우선 view·projection 행렬로 투영함.
     * 카메라 뒤쪽 또는 화면 밖의 점은 제외함.
     */
    fun project(
        world: FloatArray,
        count: Int,
        view: FloatArray,
        projection: FloatArray,
    ): OverlayPoints {
        val out = FloatArray(count * 2)
        val eye = FloatArray(4)
        val clip = FloatArray(4)
        var n = 0
        for (i in 0 until count) {
            transform(view, world[i * 3], world[i * 3 + 1], world[i * 3 + 2], 1f, eye)
            transform(projection, eye[0], eye[1], eye[2], eye[3], clip)
            val w = clip[3]
            if (w <= 0f) continue
            val x = (clip[0] / w + 1f) / 2f
            val y = (1f - clip[1] / w) / 2f
            if (x < 0f || x > 1f || y < 0f || y > 1f) continue
            out[n * 2] = x
            out[n * 2 + 1] = y
            n++
        }
        return OverlayPoints(n, out.copyOf(n * 2))
    }

    /**
     * [center]에서 카메라 오른쪽으로 [pitchMeters]만큼 떨어진 점의 화면 변위(정규화)를 반환함.
     * 깊이 픽셀 한 칸을 채워 그릴 크기를 구하는 데 사용함. 중심이 화면 밖이면 null.
     */
    fun pixelPitch(center: FloatArray, pitchMeters: Float, view: FloatArray, projection: FloatArray): FloatArray? {
        val shifted = floatArrayOf(
            center[0] + view[0] * pitchMeters,
            center[1] + view[4] * pitchMeters,
            center[2] + view[8] * pitchMeters,
        )
        val a = project(center, 1, view, projection)
        val b = project(shifted, 1, view, projection)
        if (a.count == 0 || b.count == 0) return null
        return floatArrayOf(kotlin.math.abs(b.xy[0] - a.xy[0]), kotlin.math.abs(b.xy[1] - a.xy[1]))
    }

    /** 점 수가 [maxPoints]를 넘으면 균등 간격으로 솎아냄. */
    fun subsample(world: FloatArray, count: Int, maxPoints: Int): FloatArray {
        if (count <= maxPoints) return world.copyOf(count * 3)
        val out = FloatArray(maxPoints * 3)
        for (i in 0 until maxPoints) {
            val source = (i.toLong() * count / maxPoints).toInt()
            world.copyInto(out, i * 3, source * 3, source * 3 + 3)
        }
        return out
    }

    private fun transform(m: FloatArray, x: Float, y: Float, z: Float, w: Float, out: FloatArray) {
        for (row in 0..3) {
            out[row] = m[row] * x + m[4 + row] * y + m[8 + row] * z + m[12 + row] * w
        }
    }
}
