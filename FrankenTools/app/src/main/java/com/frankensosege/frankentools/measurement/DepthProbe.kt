package com.frankensosege.frankentools.measurement

import android.util.Log
import com.frankensosege.frankentools.BuildConfig
import com.google.ar.core.Frame
import java.util.Locale
import kotlin.math.atan

/** Phase 3 검증용: 0.5초 간격으로 중앙 ROI 통계와 깊이 대역 점군 크기를 Logcat(tag: DepthProbe)에 출력함. */
class DepthProbe(
    private val controller: ArCoreSessionController,
    private val enabled: Boolean = BuildConfig.DEBUG,
    private val cameraProvider: CameraFrameProvider = CameraFrameProvider(),
    private val depthProvider: ArCoreDepthProvider = ArCoreDepthProvider(),
) {
    private var lastLogNanos = 0L
    private var intrinsicsLogged = false

    /** GL 스레드에서 호출함. */
    fun onFrame(frame: Frame) {
        if (!enabled || !controller.depthSupported) return
        val now = System.nanoTime()
        if (now - lastLogNanos < LOG_INTERVAL_NANOS) return
        lastLogNanos = now

        val cameraState = cameraProvider.acquire(frame) ?: return
        val depthMap = depthProvider.acquire(frame) ?: return
        val snapshot = DepthSnapshot(
            depth = depthMap,
            intrinsics = cameraState.intrinsics.scaledTo(depthMap.width, depthMap.height),
            cameraToWorld = cameraState.cameraToWorld,
        )

        if (!intrinsicsLogged) {
            intrinsicsLogged = true
            val tex = cameraState.intrinsics
            val k = snapshot.intrinsics
            val hfov = Math.toDegrees(2.0 * atan(k.width / (2.0 * k.fx)))
            val vfov = Math.toDegrees(2.0 * atan(k.height / (2.0 * k.fy)))
            log(
                "intrinsics tex=%dx%d (aspect %.3f) depth=%dx%d (aspect %.3f) fx=%.1f fy=%.1f hfov=%.1f vfov=%.1f".format(
                    Locale.US,
                    tex.width, tex.height, tex.width.toFloat() / tex.height,
                    k.width, k.height, k.width.toFloat() / k.height,
                    k.fx, k.fy, hfov, vfov,
                ),
            )
        }

        val roi = DepthRegion.centered(depthMap.width, depthMap.height, DepthDefaults.ROI_FRACTION)
        val roiCloud = PointCloudBuilder.build(snapshot, roi)
        val coverage = if (roi.pixelCount > 0) roiCloud.count * 100 / roi.pixelCount else 0
        if (roiCloud.count == 0) {
            log("depth=${depthMap.width}x${depthMap.height} roi valid=0/${roi.pixelCount} (0%)")
            return
        }
        val median = roiCloud.medianDepth()
        log(
            "depth=%dx%d roi valid=%d/%d (%d%%) dist=%.3fm".format(
                Locale.US, depthMap.width, depthMap.height, roiCloud.count, roi.pixelCount, coverage, median,
            ),
        )

        val band = BuildOptions(
            minDepthMeters = median - DepthDefaults.BAND_HALF_WIDTH_METERS,
            maxDepthMeters = median + DepthDefaults.BAND_HALF_WIDTH_METERS,
        )
        val bandCloud = PointCloudBuilder.build(snapshot, DepthRegion.full(depthMap.width, depthMap.height), band)
        log(
            "band pts=%d extentX=%.3fm extentY=%.3fm".format(
                Locale.US, bandCloud.count, bandCloud.extentX(), bandCloud.extentY(),
            ),
        )
    }

    private fun log(message: String) {
        Log.d(TAG, message)
    }

    private companion object {
        const val TAG = "DepthProbe"
        const val LOG_INTERVAL_NANOS = 500_000_000L
    }
}