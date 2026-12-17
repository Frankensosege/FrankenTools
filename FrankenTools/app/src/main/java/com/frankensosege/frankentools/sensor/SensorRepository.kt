package com.frankensosege.frankentools.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import kotlin.math.sqrt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

data class SensorAvailability(
    val compass: Boolean,
    val level: Boolean,
    val gyroscope: Boolean,
) {
    companion object {
        val Assumed = SensorAvailability(compass = true, level = true, gyroscope = true)
    }
}

data class HeadingSample(
    val magneticAzimuth: Float,
    val accuracy: CompassAccuracy,
    val fieldStrengthMicroTesla: Float?,
)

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

    /** 자기 북쪽 기준 방위각 스트림. 수집 종료 즉시 리스너를 해제함. */
    fun headingUpdates(displayRotation: () -> Int): Flow<HeadingSample> = callbackFlow {
        val manager = sensorManager
        val rotationSensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetic = manager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val useRotationVector = rotationSensor != null
        if (manager == null || (!useRotationVector && (accelerometer == null || magnetic == null))) {
            close()
            return@callbackFlow
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false
        var fieldStrength: Float? = null
        var accuracy = CompassAccuracy.UNKNOWN
        var smoothed: Float? = null

        fun emitHeading() {
            val (axisX, axisY) = remapAxes(displayRotation())
            if (!SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remapped)) return
            SensorManager.getOrientation(remapped, orientation)
            val raw = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val next = CompassEngine.smoothAngle(smoothed, raw)
            smoothed = next
            trySend(HeadingSample(next, accuracy, fieldStrength))
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        emitHeading()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasGeomagnetic = true
                        fieldStrength = sqrt(
                            geomagnetic[0] * geomagnetic[0] +
                                    geomagnetic[1] * geomagnetic[1] +
                                    geomagnetic[2] * geomagnetic[2],
                        )
                        if (!useRotationVector && hasGravity && hasGeomagnetic &&
                            SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                        ) {
                            emitHeading()
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, newAccuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    accuracy = CompassAccuracy.fromSensorStatus(newAccuracy)
                }
            }
        }

        if (useRotationVector) {
            manager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            manager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        if (magnetic != null) {
            manager.registerListener(listener, magnetic, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose { manager.unregisterListener(listener) }
    }.conflate()

    /**
     * 후면 카메라 기준 자기 방위각 스트림(측정 HUD용). 기기를 세워 든 자세를 지원함.
     * 수집 종료 즉시 리스너를 해제함.
     */
    fun cameraHeadingUpdates(displayRotation: () -> Int): Flow<HeadingSample> = callbackFlow {
        val manager = sensorManager
        val rotationSensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetic = manager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (manager == null || (rotationSensor == null && (accelerometer == null || magnetic == null))) {
            close()
            return@callbackFlow
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        var hasGravity = false
        var smoothed: Float? = null

        fun emitHeading() {
            val raw = CameraHeading.azimuthDegrees(rotationMatrix, displayRotation())
            val next = CompassEngine.smoothAngle(smoothed, raw)
            smoothed = next
            trySend(HeadingSample(next, CompassAccuracy.UNKNOWN, null))
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        emitHeading()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        if (hasGravity &&
                            SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                        ) {
                            emitHeading()
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, newAccuracy: Int) = Unit
        }

        if (rotationSensor != null) {
            manager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            manager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
            manager.registerListener(listener, magnetic, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose { manager.unregisterListener(listener) }
    }.conflate()

    /** Roll/Pitch 스트림. 수집 종료 즉시 리스너를 해제함. */
    fun tiltUpdates(displayRotation: () -> Int): Flow<TiltSample> = callbackFlow {
        val manager = sensorManager
        val accelerometer = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (manager == null || accelerometer == null) {
            close()
            return@callbackFlow
        }

        var smoothed: TiltSample? = null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val raw = LevelEngine.tiltFromAccelerometer(
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2],
                    displayRotation = displayRotation(),
                )
                val next = LevelEngine.smooth(smoothed, raw)
                smoothed = next
                trySend(next)
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        manager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)

        awaitClose { manager.unregisterListener(listener) }
    }.conflate()
}

private fun remapAxes(displayRotation: Int): Pair<Int, Int> = when (displayRotation) {
    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
}