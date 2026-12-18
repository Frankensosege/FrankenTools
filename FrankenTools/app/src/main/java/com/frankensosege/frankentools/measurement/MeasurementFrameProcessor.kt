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

    /** 첫 프레임 취득 후 깊이 프레임을 추가 수집하는 중인 터치. GL 스레드에서만 접근함. */
    private class Collecting(
        val tap: PendingTap,
        val first: TapCapture.Ready,
        val maps: MutableList<DepthMap>,
        val startNanos: Long,
    )

    private var collecting: Collecting? = null

    @Volatile
    private var worldPoints: FloatArray? = null

    @Volatile
    private var centerWorld: FloatArray? = null

    @Volatile
    private var pixelPitchMeters = 0f

    private val _overlay = MutableStateFlow<OverlayPoints?>(null)
    val overlay: StateFlow<OverlayPoints?> = _overlay.asStateFlow()

    private val viewMatrix = FloatArray(MATRIX_SIZE)
    private val projectionMatrix = FloatArray(MATRIX_SIZE)

    /** [viewX], [viewY]는 GL 뷰 기준 픽셀 좌표임. 처리 전에 다시 호출하면 마지막 요청만 유지함. */
    fun requestTap(viewX: Float, viewY: Float, onCapture: (TapCapture) -> Unit) {
        pending.set(PendingTap(viewX, viewY, nanoTime() + TAP_TIMEOUT_NANOS, onCapture))
    }

    /** [pixelPitchMeters]는 깊이 픽셀 한 칸의 실제 크기(대표 거리 / fx). 0이면 칸 크기를 알 수 없음. */
    fun showPoints(cloud: PointCloud, pixelPitchMeters: Float = 0f) {
        this.pixelPitchMeters = pixelPitchMeters
        centerWorld = centroidOf(cloud)
        worldPoints = OverlayProjector.subsample(cloud.world, cloud.count, MAX_OVERLAY_POINTS)
    }

    private fun centroidOf(cloud: PointCloud): FloatArray? {
        if (cloud.count == 0) return null
        val sum = DoubleArray(3)
        for (i in 0 until cloud.count) {
            for (axis in 0..2) sum[axis] += cloud.world[i * 3 + axis]
        }
        return FloatArray(3) { (sum[it] / cloud.count).toFloat() }
    }

    fun clear() {
        pending.set(null)
        worldPoints = null
        centerWorld = null
        _overlay.value = null
    }

    fun onFrame(frame: Frame) {
        processTap(frame)
        updateOverlay(frame)
    }

    private fun processTap(frame: Frame) {
        val tap = pending.get()
        if (tap == null) {
            collecting = null
            return
        }
        val active = collecting?.takeIf { it.tap === tap }
        if (active == null) {
            collecting = null
            startCapture(frame, tap)
        } else {
            collect(frame, tap, active)
        }
    }

    private fun startCapture(frame: Frame, tap: PendingTap) {
        val result = acquireCapture(frame, tap)
        when {
            result == null -> {
                if (nanoTime() > tap.deadlineNanos && pending.compareAndSet(tap, null)) {
                    tap.onCapture(TapCapture.DepthNotReady)
                }
            }
            result is TapCapture.Ready -> {
                collecting = Collecting(tap, result, mutableListOf(result.snapshot.depth), nanoTime())
            }
            else -> if (pending.compareAndSet(tap, null)) tap.onCapture(result)
        }
    }

    /** 새 깊이 프레임을 모아 [FUSION_FRAMES]장 또는 [FUSION_WINDOW_NANOS]가 차면 융합해 전달함. */
    private fun collect(frame: Frame, tap: PendingTap, active: Collecting) {
        depthProvider.acquire(frame)?.let { map ->
            val last = active.maps.last()
            val changed = !last.depthMillimeters.contentEquals(map.depthMillimeters) ||
                !last.confidence.contentEquals(map.confidence)
            if (changed) active.maps.add(map)
        }
        val finished = active.maps.size >= FUSION_FRAMES || nanoTime() - active.startNanos > FUSION_WINDOW_NANOS
        if (!finished) return

        collecting = null
        val first = active.first
        val fused = DepthFusion.fuse(active.maps, DepthDefaults.MIN_CONFIDENCE)
        val ready = TapCapture.Ready(
            snapshot = DepthSnapshot(fused, first.snapshot.intrinsics, first.snapshot.cameraToWorld),
            seedX = first.seedX,
            seedY = first.seedY,
            screenRightX = first.screenRightX,
            screenRightY = first.screenRightY,
        )
        if (pending.compareAndSet(tap, null)) tap.onCapture(ready)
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
        val center = centerWorld
        val pitch = if (center != null && pixelPitchMeters > 0f) {
            OverlayProjector.pixelPitch(center, pixelPitchMeters, viewMatrix, projectionMatrix)
        } else {
            null
        }
        val result = if (pitch != null) OverlayPoints(projected.count, projected.xy, pitch[0], pitch[1]) else projected
        // 계산 중 clear()가 호출된 경우 이전 점을 되살리지 않음
        if (worldPoints === points) _overlay.value = result
    }

    private companion object {
        const val TAP_TIMEOUT_NANOS = 2_000_000_000L
        const val FUSION_FRAMES = 8
        const val FUSION_WINDOW_NANOS = 700_000_000L
        const val DIRECTION_PROBE_PX = 100f
        const val MAX_OVERLAY_POINTS = 4000
        const val MATRIX_SIZE = 16
        const val NEAR_METERS = 0.1f
        const val FAR_METERS = 10f
    }
}
