package com.frankensosege.frankentools.measurement

import android.media.Image
import com.google.ar.core.Frame
import com.google.ar.core.exceptions.DeadlineExceededException
import com.google.ar.core.exceptions.NotYetAvailableException
import com.google.ar.core.exceptions.ResourceExhaustedException
import java.nio.ByteOrder

class ArCoreDepthProvider {

    /** Raw Depth(16비트 mm)와 Confidence(8비트)를 복사해 반환하고 Image는 즉시 해제함. */
    fun acquire(frame: Frame): DepthMap? = try {
        frame.acquireRawDepthImage16Bits().use { depthImage ->
            frame.acquireRawDepthConfidenceImage().use { confidenceImage ->
                DepthMap(
                    width = depthImage.width,
                    height = depthImage.height,
                    depthMillimeters = depthImage.readDepth(),
                    confidence = confidenceImage.readConfidence(depthImage.width, depthImage.height),
                )
            }
        }
    } catch (_: NotYetAvailableException) {
        null
    } catch (_: DeadlineExceededException) {
        null
    } catch (_: ResourceExhaustedException) {
        null
    }

    private fun Image.readDepth(): ShortArray {
        val plane = planes[0]
        val buffer = plane.buffer.order(ByteOrder.nativeOrder())
        val output = ShortArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                output[y * width + x] = buffer.getShort(y * plane.rowStride + x * plane.pixelStride)
            }
        }
        return output
    }

    private fun Image.readConfidence(targetWidth: Int, targetHeight: Int): ByteArray {
        val plane = planes[0]
        val buffer = plane.buffer
        val output = ByteArray(targetWidth * targetHeight)
        // 깊이 이미지와 동일 크기를 전제로 하며, 크기가 다르면 최소 영역만 채움
        val copyWidth = minOf(width, targetWidth)
        val copyHeight = minOf(height, targetHeight)
        for (y in 0 until copyHeight) {
            for (x in 0 until copyWidth) {
                output[y * targetWidth + x] = buffer.get(y * plane.rowStride + x * plane.pixelStride)
            }
        }
        return output
    }
}