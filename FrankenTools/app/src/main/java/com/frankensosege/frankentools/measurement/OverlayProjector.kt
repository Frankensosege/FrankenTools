package com.frankensosege.frankentools.measurement

/** 화면 정규화 좌표(0~1, 좌상단 원점)의 점 목록. [xy]는 count * 2 길이(x, y 순)임. */
class OverlayPoints(
    val count: Int,
    val xy: FloatArray,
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
