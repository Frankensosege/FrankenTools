package com.frankensosege.frankentools.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager

data class SensorAvailability(
    val compass: Boolean,
    val level: Boolean,
    val gyroscope: Boolean,
) {
    companion object {
        val Assumed = SensorAvailability(compass = true, level = true, gyroscope = true)
    }
}

class SensorRepository(context: Context) {

    private val sensorManager: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun checkAvailability(): SensorAvailability {
        val manager = sensorManager
            ?: return SensorAvailability(compass = false, level = false, gyroscope = false)

        fun has(type: Int): Boolean = manager.getDefaultSensor(type) != null

        val accelerometer = has(Sensor.TYPE_ACCELEROMETER)
        return SensorAvailability(
            compass = has(Sensor.TYPE_ROTATION_VECTOR) ||
                    (accelerometer && has(Sensor.TYPE_MAGNETIC_FIELD)),
            level = accelerometer,
            gyroscope = has(Sensor.TYPE_GYROSCOPE),
        )
    }
}