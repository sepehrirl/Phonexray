package com.sepehrirl.phonexray.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.sepehrirl.phonexray.domain.HealthDataStatus
import com.sepehrirl.phonexray.domain.HealthTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Collections

class SensorHealthTestRunner(context: Context) {
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    suspend fun runObservation(windowMs: Long = DEFAULT_OBSERVATION_WINDOW_MS): HealthTestResult =
        withContext(Dispatchers.Main.immediate) {
            require(windowMs in 500L..10_000L)
            val candidates = sensorManager.getSensorList(Sensor.TYPE_ALL).filter {
                it.type in OBSERVABLE_SENSOR_TYPES
            }
            if (candidates.isEmpty()) {
                return@withContext HealthTestResult(
                    status = HealthDataStatus.UNSUPPORTED,
                    score = null,
                    confidence = 0f,
                    note = "No supported motion or environment sensors were exposed for this observation."
                )
            }

            val responsive = Collections.synchronizedSet(mutableSetOf<Int>())
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    event?.sensor?.let { responsive += it.id }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            val registered = candidates.filter { sensor ->
                runCatching {
                    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                }.getOrDefault(false)
            }

            if (registered.isEmpty()) {
                sensorManager.unregisterListener(listener)
                return@withContext HealthTestResult(
                    status = HealthDataStatus.ERROR,
                    score = null,
                    confidence = 0f,
                    note = "Android did not allow observation of the available sensors."
                )
            }

            try {
                delay(windowMs)
            } finally {
                sensorManager.unregisterListener(listener)
            }

            val responsiveSensors = registered.filter { it.id in responsive }
            val evidence = buildList {
                add("Observed events from ${responsiveSensors.size} of ${registered.size} registered sensors.")
                responsiveSensors.forEach { add("Responding: ${it.name}") }
                (registered - responsiveSensors.toSet()).forEach { add("No event observed: ${it.name}") }
            }
            if (responsiveSensors.isEmpty()) {
                return@withContext HealthTestResult(
                    status = HealthDataStatus.UNKNOWN,
                    score = null,
                    confidence = 0f,
                    evidence = evidence,
                    note = "No sensor event was observed. The device may have remained stationary or the vendor may suppress events; this is not evidence of sensor failure."
                )
            }
            val score = (responsiveSensors.size * 100f / registered.size).toInt().coerceIn(0, 100)
            HealthTestResult(
                status = HealthDataStatus.AVAILABLE,
                score = score,
                confidence = 0.55f,
                evidence = evidence,
                note = "This short observation checks whether selected sensors emit events. A missing event can be caused by a stationary device or vendor behavior and is not proof of hardware failure."
            )
        }

    companion object {
        const val DEFAULT_OBSERVATION_WINDOW_MS = 2_500L
        private val OBSERVABLE_SENSOR_TYPES = setOf(
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_LIGHT,
            Sensor.TYPE_PROXIMITY,
            Sensor.TYPE_PRESSURE,
            Sensor.TYPE_ROTATION_VECTOR
        )
    }
}
