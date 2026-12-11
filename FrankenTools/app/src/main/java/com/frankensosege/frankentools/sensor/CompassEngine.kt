package com.frankensosege.frankentools.sensor

import android.hardware.SensorManager

enum class CompassDirection { N, NE, E, SE, S, SW, W, NW }

enum class CompassAccuracy {
    UNKNOWN,
    UNRELIABLE,
    LOW,
    MEDIUM,
    HIGH;

    val needsCalibration: Boolean get() = this == UNRELIABLE || this == LOW

    companion object {
        fun fromSensorStatus(status: Int): CompassAccuracy = when (status) {
            SensorManager.SENSOR_STATUS_UNRELIABLE -> UNRELIABLE
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> LOW
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> MEDIUM
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> HIGH
            else -> UNKNOWN
        }
    }
}

object CompassEngine {

    // 잠정값: Phase 6 실기기 검증 후 확정
    const val FIELD_MIN_MICRO_TESLA = 25f
    const val FIELD_MAX_MICRO_TESLA = 65f

    private const val FULL_CIRCLE = 360f
    private const val HALF_CIRCLE = 180f
    private const val DIRECTION_STEP = 45f
    private const val DEFAULT_SMOOTHING_ALPHA = 0.2f

    fun normalize(degrees: Float): Float {
        val remainder = degrees % FULL_CIRCLE
        val positive = if (remainder < 0f) remainder + FULL_CIRCLE else remainder
        return if (positive >= FULL_CIRCLE) 0f else positive
    }

    fun directionOf(azimuthDegrees: Float): CompassDirection {
        val index = ((normalize(azimuthDegrees) + DIRECTION_STEP / 2f) / DIRECTION_STEP).toInt() % 8
        return CompassDirection.entries[index]
    }

    fun toDisplayAzimuth(
        magneticAzimuth: Float,
        declination: Float,
        useTrueNorth: Boolean,
    ): Float = normalize(magneticAzimuth + if (useTrueNorth) declination else 0f)

    fun isInterference(fieldStrengthMicroTesla: Float?): Boolean =
        fieldStrengthMicroTesla != null &&
                (fieldStrengthMicroTesla < FIELD_MIN_MICRO_TESLA || fieldStrengthMicroTesla > FIELD_MAX_MICRO_TESLA)

    fun smoothAngle(
        previous: Float?,
        current: Float,
        alpha: Float = DEFAULT_SMOOTHING_ALPHA,
    ): Float {
        if (previous == null) return normalize(current)
        val delta = ((current - previous + 540f) % FULL_CIRCLE) - HALF_CIRCLE
        return normalize(previous + alpha * delta)
    }

    /** 표시용: 소수 첫째 자리까지 내림하여 0~359.9 범위를 보장함(359.96 → 359.9). */
    fun truncateToTenth(degrees: Float): Float = (normalize(degrees) * 10f).toInt() / 10f
}