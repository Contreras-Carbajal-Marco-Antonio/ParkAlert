package mx.edu.utez.parkalert.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sqrt

/**
 * Escucha el ACELERÓMETRO mientras la pantalla está visible y avisa cuando detecta
 * un patrón de pasos (el conductor se bajó del auto y empezó a caminar).
 * Así la app puede preguntarle si va a desocupar su lugar.
 */
@Composable
fun MovementDetector(
    enabled: Boolean = true,
    onWalkingDetected: () -> Unit
) {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onWalkingDetected)

    DisposableEffect(enabled) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (!enabled || sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose { }
        }

        val detector = WalkingPatternDetector { callback() }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                detector.onSample(event.values[0], event.values[1], event.values[2], event.timestamp)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }
}

/**
 * Detector sencillo de pasos:
 * 1. Separa la gravedad con un filtro pasa-bajas.
 * 2. Cuenta picos de aceleración lineal (con histéresis para no contar dos veces el mismo).
 * 3. Si hay [stepsRequired] pasos en [windowMs], se considera que la persona camina.
 */
class WalkingPatternDetector(
    private val stepsRequired: Int = 6,
    private val windowMs: Long = 5_000,
    private val cooldownMs: Long = 60_000,
    private val onWalking: () -> Unit
) {
    private val gravity = FloatArray(3)
    private var gravityInitialized = false
    private var aboveThreshold = false
    private val stepTimes = ArrayDeque<Long>()
    private var lastTriggerMs = -cooldownMs

    fun onSample(x: Float, y: Float, z: Float, timestampNs: Long) {
        val values = floatArrayOf(x, y, z)
        if (!gravityInitialized) {
            values.copyInto(gravity)
            gravityInitialized = true
            return
        }
        for (i in 0..2) gravity[i] = ALPHA * gravity[i] + (1 - ALPHA) * values[i]
        val lx = x - gravity[0]
        val ly = y - gravity[1]
        val lz = z - gravity[2]
        val magnitude = sqrt(lx * lx + ly * ly + lz * lz)
        val nowMs = timestampNs / 1_000_000

        if (!aboveThreshold && magnitude > STEP_HIGH) {
            aboveThreshold = true
            registerStep(nowMs)
        } else if (aboveThreshold && magnitude < STEP_LOW) {
            aboveThreshold = false
        }
    }

    private fun registerStep(nowMs: Long) {
        stepTimes.addLast(nowMs)
        while (stepTimes.isNotEmpty() && nowMs - stepTimes.first() > windowMs) stepTimes.removeFirst()
        if (stepTimes.size >= stepsRequired && nowMs - lastTriggerMs > cooldownMs) {
            lastTriggerMs = nowMs
            stepTimes.clear()
            onWalking()
        }
    }

    private companion object {
        const val ALPHA = 0.8f
        const val STEP_HIGH = 1.8f   // m/s²
        const val STEP_LOW = 0.8f    // m/s²
    }
}
