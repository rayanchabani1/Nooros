package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Genuine Qibla Bearing & Compass Sensor helper using SensorManager
 * (TYPE_ROTATION_VECTOR with ACCELEROMETER + MAGNETIC_FIELD fallback)
 * and DisplayManager axis remapping compliant with API 24-37+.
 */
object QiblaSensorEngine {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206

    fun computeQiblaBearingDegrees(latitude: Double, longitude: Double): Float {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LNG - longitude)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val theta = Math.toDegrees(atan2(y, x))
        return ((theta + 360.0) % 360.0).toFloat()
    }

    fun createCompassListener(
        context: Context,
        onHeadingChanged: (azimuthDegrees: Float) -> Unit,
        onAccuracyChanged: (lowAccuracy: Boolean) -> Unit
    ): Pair<SensorManager?, SensorEventListener>? {
        val sm = context.getSystemService(SensorManager::class.java) ?: return null
        val displayManager = context.getSystemService(DisplayManager::class.java)

        val rotationSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            return null
        }

        val rMatrix = FloatArray(9)
        val remappedR = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMag = false
        var smoothed = 0f
        var initialized = false

        fun emitAzimuthFromMatrix() {
            val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            val (axisX, axisY) = when (rotation) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(rMatrix, axisX, axisY, remappedR)
            SensorManager.getOrientation(remappedR, orientation)
            val rawDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
            if (!initialized) {
                smoothed = rawDeg
                initialized = true
            } else {
                var diff = rawDeg - smoothed
                if (diff > 180f) diff -= 360f
                if (diff < -180f) diff += 360f
                smoothed = ((smoothed + diff * 0.18f) + 360f) % 360f
            }
            onHeadingChanged(smoothed)
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rMatrix, event.values)
                        emitAzimuthFromMatrix()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, minOf(3, event.values.size))
                        hasGravity = true
                        if (hasMag && SensorManager.getRotationMatrix(rMatrix, null, gravity, geomagnetic)) {
                            emitAzimuthFromMatrix()
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, minOf(3, event.values.size))
                        hasMag = true
                        if (hasGravity && SensorManager.getRotationMatrix(rMatrix, null, gravity, geomagnetic)) {
                            emitAzimuthFromMatrix()
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                onAccuracyChanged(accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW)
            }
        }

        if (rotationSensor != null) {
            sm.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
        }

        return sm to listener
    }
}
