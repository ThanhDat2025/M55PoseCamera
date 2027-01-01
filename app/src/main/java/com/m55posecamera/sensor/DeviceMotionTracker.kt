package com.m55posecamera.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

data class MotionState(
    val rollDegrees: Float = 0f,
    val isLevel: Boolean = true,
    val isSteady: Boolean = true
)

/**
 * Tracks phone tilt (Horizon Leveler) and hand stability using the Galaxy M55 5G's hardware sensors.
 * Helps users keep horizons straight and maximize sharpness with OIS in low light.
 */
class DeviceMotionTracker(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gravitySensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _motionState = MutableStateFlow(MotionState())
    val motionState: StateFlow<MotionState> = _motionState.asStateFlow()

    private var smoothedRoll = 0f
    private var lastMag = 9.81f
    private var jitterAccum = 0f

    fun start() {
        gravitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Calculate portrait tilt angle relative to vertical gravity vector
        val rawRoll = Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
        val clampedRoll = rawRoll.coerceIn(-45f, 45f)

        // Smooth low-pass filter so the leveler glides effortlessly
        smoothedRoll = smoothedRoll * 0.82f + clampedRoll * 0.18f

        // Simple hand-stability metric
        val mag = sqrt(x * x + y * y + z * z)
        val delta = abs(mag - lastMag)
        lastMag = mag
        jitterAccum = jitterAccum * 0.8f + delta * 0.2f

        _motionState.value = MotionState(
            rollDegrees = smoothedRoll,
            isLevel = abs(smoothedRoll) <= 1.6f,
            isSteady = jitterAccum < 0.28f
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
