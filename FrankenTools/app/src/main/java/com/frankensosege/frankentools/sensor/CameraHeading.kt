package com.frankensosege.frankentools.sensor

import kotlin.math.atan2

object CameraHeading {

    private const val ROTATION_90 = 1
    private const val ROTATION_180 = 2
    private const val ROTATION_270 = 3

    /**
     * 후면 카메라가 향하는 자기 방위각(0~360°).
     * [matrix]는 SensorManager 3x3 회전 행렬(행 우선, 기기→월드 East/North/Up)이며,
     * [displayRotation]은 Surface.ROTATION_* 값임.
     *
     * 시선(-Z)과 화면 위쪽 축의 수평 성분을 더해 사용함. 기기를 세우면 시선이, 내려다보면 화면 위쪽이
     * 방위를 결정하므로 두 자세 모두에서 값이 연속됨.
     */
    fun azimuthDegrees(matrix: FloatArray, displayRotation: Int): Float {
        // 화면 위쪽에 해당하는 기기 축: (열 번호, 부호)
        val (column, sign) = when (displayRotation) {
            ROTATION_90 -> 0 to 1f
            ROTATION_180 -> 1 to -1f
            ROTATION_270 -> 0 to -1f
            else -> 1 to 1f
        }
        val east = -matrix[2] + sign * matrix[column]
        val north = -matrix[5] + sign * matrix[3 + column]
        return CompassEngine.normalize(Math.toDegrees(atan2(east.toDouble(), north.toDouble())).toFloat())
    }
}
