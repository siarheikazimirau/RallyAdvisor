package com.kazimirau.rallyadvisor.android

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.kazimirau.rallyadvisor.recce.OrientationSample
import com.kazimirau.rallyadvisor.recce.OrientationSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow

/**
 * One [OrientationSample] per gyroscope event, carrying the latest gravity-sensor vector.
 * Sensors are registered when the flow is collected and unregistered when the collector is cancelled.
 */
class AndroidOrientationSource(context: Context) : OrientationSource {
    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gravity: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val gyroscope: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    override val isAvailable: Boolean get() = gravity != null && gyroscope != null

    override fun samples(): Flow<OrientationSample> {
        if (!isAvailable) return emptyFlow()
        return callbackFlow {
            var gx = 0f
            var gy = 0f
            var gz = 0f
            var haveGravity = false
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_GRAVITY -> {
                            gx = event.values[0]
                            gy = event.values[1]
                            gz = event.values[2]
                            haveGravity = true
                        }
                        Sensor.TYPE_GYROSCOPE -> if (haveGravity) {
                            trySend(OrientationSample(event.timestamp, gx, gy, gz, event.values[2]))
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, gravity, SensorManager.SENSOR_DELAY_GAME)
            sensorManager.registerListener(listener, gyroscope, SensorManager.SENSOR_DELAY_GAME)
            awaitClose { sensorManager.unregisterListener(listener) }
        }
    }
}
