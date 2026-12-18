package com.frankensosege.frankentools.measurement

import android.util.Log
import com.frankensosege.frankentools.BuildConfig
import com.google.ar.core.Frame
import java.util.Locale

/** Phase 3 검증용: 0.5초 간격으로 중앙 ROI 통계와 깊이 대역 점군 크기를 Logcat(tag: DepthProbe)에 출력함. */
class DepthProbe(
    private val controller: ArCoreSessionController,
    private val enabled: Boolean = BuildConfig.DEBUG,
    private val cameraProvider: CameraFrameProvider = CameraFrameProvider(),
    private val depthProvider: ArCoreDepthProvider = ArCoreDepthProvider(),
) {
    private var lastLogNanos = 0L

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

        val roi = DepthRegion.centered(depthMap.width, depthMap.height, DepthDefaults.ROI_FRACTION)
        logConfidence(depthMap, roi)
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

    /** 중앙 ROI의 깊이 0(무효)과 신뢰도 구간별 픽셀 수를 출력함. 신뢰도 임계값 조정 근거로 사용함. */
    private fun logConfidence(depthMap: DepthMap, roi: DepthRegion) {
        var invalid = 0
        val buckets = IntArray(CONFIDENCE_BUCKETS)
        for (y in roi.top until roi.bottom) {
            for (x in roi.left until roi.right) {
                val index = y * depthMap.width + x
                if (depthMap.depthMillimeters[index].toInt() == 0) {
                    invalid++
                } else {
                    buckets[depthMap.confidenceAt(index) * CONFIDENCE_BUCKETS / CONFIDENCE_LEVELS]++
                }
            }
        }
        log(
            "roi conf: depth0=%d, c<64=%d, c64-127=%d, c128-191=%d, c192-255=%d".format(
                Locale.US, invalid, buckets[0], buckets[1], buckets[2], buckets[3],
            ),
        )
    }

    private fun log(message: String) {
        Log.d(TAG, message)
    }

    private companion object {
        const val TAG = "DepthProbe"
        const val LOG_INTERVAL_NANOS = 500_000_000L
        const val CONFIDENCE_BUCKETS = 4
        const val CONFIDENCE_LEVELS = 256
    }
}