package com.frankensosege.frankentools.measurement

object CoordinateTransformer {

    /** 깊이 픽셀(u, v, 깊이 m) → 컴퓨터 비전 규약 카메라 좌표(x 오른쪽, y 아래, z 전방). */
    fun backProject(
        u: Float,
        v: Float,
        depthMeters: Float,
        intrinsics: PinholeIntrinsics,
        out: FloatArray,
        offset: Int,
    ) {
        out[offset] = (u - intrinsics.cx) * depthMeters / intrinsics.fx
        out[offset + 1] = (v - intrinsics.cy) * depthMeters / intrinsics.fy
        out[offset + 2] = depthMeters
    }

    /**
     * 비전 규약 카메라 좌표 → ARCore 카메라 규약(x 오른쪽, y 위, -z 전방)으로 바꾼 뒤
     * 카메라→월드 행렬(4x4 열 우선, Pose.toMatrix 형식)을 적용함.
     */
    fun cameraToWorld(
        matrix: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        out: FloatArray,
        offset: Int,
    ) {
        val px = x
        val py = -y
        val pz = -z
        out[offset] = matrix[0] * px + matrix[4] * py + matrix[8] * pz + matrix[12]
        out[offset + 1] = matrix[1] * px + matrix[5] * py + matrix[9] * pz + matrix[13]
        out[offset + 2] = matrix[2] * px + matrix[6] * py + matrix[10] * pz + matrix[14]
    }
}