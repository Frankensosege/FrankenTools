package com.frankensosege.frankentools.measurement

import com.google.ar.core.Frame
import com.google.ar.core.TrackingState

/** 텍스처 해상도 기준 intrinsics와 카메라→월드 행렬. */
class CameraFrameState(
    val intrinsics: PinholeIntrinsics,
    val cameraToWorld: FloatArray,
)

class CameraFrameProvider {

    /** 추적 중(TRACKING)일 때만 상태를 반환함. */
    fun acquire(frame: Frame): CameraFrameState? {
        val camera = frame.camera
        if (camera.trackingState != TrackingState.TRACKING) return null

        val textureIntrinsics = camera.textureIntrinsics
        val focalLength = textureIntrinsics.focalLength
        val principalPoint = textureIntrinsics.principalPoint
        val dimensions = textureIntrinsics.imageDimensions

        val matrix = FloatArray(MATRIX_SIZE)
        camera.pose.toMatrix(matrix, 0)
        return CameraFrameState(
            intrinsics = PinholeIntrinsics(
                fx = focalLength[0],
                fy = focalLength[1],
                cx = principalPoint[0],
                cy = principalPoint[1],
                width = dimensions[0],
                height = dimensions[1],
            ),
            cameraToWorld = matrix,
        )
    }

    private companion object {
        const val MATRIX_SIZE = 16
    }
}