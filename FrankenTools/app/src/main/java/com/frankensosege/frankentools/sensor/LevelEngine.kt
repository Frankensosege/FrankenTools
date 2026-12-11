package com.frankensosege.frankentools.sensor

import android.view.Surface
import com.frankensosege.frankentools.data.model.LevelTolerance
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class TiltSample(
    val roll: Float,
    val pitch: Float,
)

object LevelEngine {

    private const val DEFAULT_SMOOTHING_ALPHA = 0.15f

    /**
     * 화면 기준 좌표(회전 반영) 가속도 → Roll/Pitch(도).
     * Roll: 오른쪽이 낮을 때 +, Pitch: 위쪽이 높을 때 +. (부호는 실기기 검증 대상, 7-4)
     */
    fun tiltFromAccelerometer(x: Float, y: Float, z: Float, displayRotation: Int): TiltSample {
        val (screenX, screenY) = when (displayRotation) {
            Surface.ROTATION_90 -> -y to x
            Surface.ROTATION_180 -> -x to -y
            Surface.ROTATION_270 -> y to -x
            else -> x to y
        }
        val roll = Math.toDegrees(atan2(-screenX.toDouble(), hypot(screenY.toDouble(), z.toDouble())))
        val pitch = Math.toDegrees(atan2(screenY.toDouble(), hypot(screenX.toDouble(), z.toDouble())))
        return TiltSample(roll = roll.toFloat(), pitch = pitch.toFloat())
    }

    fun smooth(
        previous: TiltSample?,
        current: TiltSample,
        alpha: Float = DEFAULT_SMOOTHING_ALPHA,
    ): TiltSample {
        if (previous == null) return current
        return TiltSample(
            roll = previous.roll + alpha * (current.roll - previous.roll),
            pitch = previous.pitch + alpha * (current.pitch - previous.pitch),
        )
    }

    fun isLevel(sample: TiltSample, tolerance: LevelTolerance): Boolean =
        abs(sample.roll) <= tolerance.degrees && abs(sample.pitch) <= tolerance.degrees
}