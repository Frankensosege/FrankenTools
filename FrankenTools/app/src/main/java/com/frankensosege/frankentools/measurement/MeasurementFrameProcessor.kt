package com.frankensosege.frankentools.measurement

import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.TrackingState
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 터치 처리 결과. GL 스레드에서 만들어 ViewModel로 전달함. */
sealed interface TapCapture {
    /** 제한 시간 안에 추적 상태 또는 Raw Depth를 얻지 못함. */
    data object DepthNotReady : TapCapture

    /** 터치 지점이 깊이 이미지 밖임. */
    data object OutsideDepth : TapCapture

    class Ready(
        val snapshot: DepthSnapshot,
        val seedX: Int,
        val seedY: Int,
        val screenRightX: Float,
        val screenRightY: Float,
    ) : TapCapture
}

/**
 * 터치 좌표를 깊이 이미지 좌표로 변환해 스냅샷을 취득하고, 측정된 점군을 매 프레임 화면에 투영함.
 * [requestTap]/[showPoints]는 메인 또는 워커 스레드에서, [onFrame]은 GL 스레드에서 호출함.
 */
class MeasurementFrameProcessor(
    private val cameraProvider: CameraFrameProvider = CameraFrameProvider(),
    private val depthProvider: ArCoreDepthProvider = ArCoreDepthProvider(),
    private val nanoTime: () -> Long = System::nanoTime,
) {
    private class PendingTap(
        val viewX: Float,
        val viewY: Float,
        val deadlineNanos: Long,
        val onCapture: (TapCapture) -> Unit,
    )

    private val pending = AtomicReference<PendingTap?>(null)

    @Volatile
    private var worldPoints: FloatArray? = null

    private val _overlay = MutableStateFlow<OverlayPoints?>(null)
    val overlay: StateFlow<OverlayPoints?> = _overlay.asStateFlow()

    private val viewMatrix = FloatArray(MATRIX_SIZE)
    private val projectionMatrix = FloatArray(MATRIX_SIZE)

    /** [viewX], [viewY]는 GL 뷰 기준 픽셀 좌표임. 처리 전에 다시 호출하면 마지막 요청만 유지함. */
    fun requestTap(viewX: Float, viewY: Float, onCapture: (TapCapture) -> Unit) {
        pending.set(PendingTap(viewX, viewY, nanoTime() + TAP_TIMEOUT_NANOS, onCapture))
    }

    fun showPoints(cloud: PointCloud) {
        worldPoints = OverlayProjector.subsample(cloud.world, cloud.count, MAX_OVERLAY_POINTS)
    }

    fun clear() {
        pending.set(null)
        worldPoints = null
        _overlay.value = null
    }

    fun onFrame(frame: Frame) {
        processTap(frame)
        updateOverlay(frame)
    }

    private fun processTap(frame: Frame) {
        val tap = pending.get() ?: return
        val result = acquireCapture(frame, tap)
            ?: if (nanoTime() > tap.deadlineNanos) TapCapture.DepthNotReady else return
        if (pending.compareAndSet(tap, null)) tap.onCapture(result)
    }

    /** 아직 추적 중이 아니거나 Raw Depth가 없으면 null을 반환해 다음 프레임에 재시도함. */
    private fun acquireCapture(frame: Frame, tap: PendingTap): TapCapture? {
        val cameraState = cameraProvider.acquire(frame) ?: return null
        val depthMap = depthProvider.acquire(frame) ?: return null

        val view = floatArrayOf(tap.viewX, tap.viewY, tap.viewX + DIRECTION_PROBE_PX, tap.viewY)
        val texture = FloatArray(view.size)
        frame.transformCoordinates2d(Coordinates2d.VIEW, view, Coordinates2d.TEXTURE_NORMALIZED, texture)

        val seedX = (texture[0] * depthMap.width).toInt()
        val seedY = (texture[1] * depthMap.height).toInt()
        if (texture[0] < 0f || texture[1] < 0f || seedX !in 0 until depthMap.width || seedY !in 0 until depthMap.height) {
            return TapCapture.OutsideDepth
        }
        return TapCapture.Ready(
            snapshot = DepthSnapshot(
                depth = depthMap,
                intrinsics = cameraState.intrinsics.scaledTo(depthMap.width, depthMap.height),
                cameraToWorld = cameraState.cameraToWorld,
            ),
            seedX = seedX,
            seedY = seedY,
            screenRightX = (texture[2] - texture[0]) * depthMap.width,
            screenRightY = (texture[3] - texture[1]) * depthMap.height,
        )
    }

    private fun updateOverlay(frame: Frame) {
        val points = worldPoints
        val camera = frame.camera
        if (points == null || camera.trackingState != TrackingState.TRACKING) {
            _overlay.value = null
            return
        }
        camera.getViewMatrix(viewMatrix, 0)
        camera.getProjectionMatrix(projectionMatrix, 0, NEAR_METERS, FAR_METERS)
        val projected = OverlayProjector.project(points, points.size / 3, viewMatrix, projectionMatrix)
        // 계산 중 clear()가 호출된 경우 이전 점을 되살리지 않음
        if (worldPoints === points) _overlay.value = projected
    }

    private companion object {
        const val TAP_TIMEOUT_NANOS = 2_000_000_000L
        const val DIRECTION_PROBE_PX = 100f
        const val MAX_OVERLAY_POINTS = 1500
        const val MATRIX_SIZE = 16
        const val NEAR_METERS = 0.1f
        const val FAR_METERS = 10f
    }
}
