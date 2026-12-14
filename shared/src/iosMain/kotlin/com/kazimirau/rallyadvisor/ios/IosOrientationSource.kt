package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.recce.OrientationSample
import com.kazimirau.rallyadvisor.recce.OrientationSource
import com.kazimirau.rallyadvisor.recce.orientationSampleFromCoreMotion
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import platform.CoreMotion.CMMotionManager
import platform.Foundation.NSOperationQueue

/**
 * One [OrientationSample] per CoreMotion device-motion update (50 Hz). Updates start when the flow is collected and
 * stop when the collector is cancelled. The simulator has no gyroscope: there [isAvailable] is false.
 */
@OptIn(ExperimentalForeignApi::class)
class IosOrientationSource : OrientationSource {
    private val manager = CMMotionManager()

    override val isAvailable: Boolean get() = manager.deviceMotionAvailable

    override fun samples(): Flow<OrientationSample> {
        if (!isAvailable) return emptyFlow()
        return callbackFlow {
            manager.deviceMotionUpdateInterval = UPDATE_INTERVAL_S
            // A serial queue: samples must reach the estimator in order, or a late one is integrated with dt = 0.
            manager.startDeviceMotionUpdatesToQueue(NSOperationQueue().apply { maxConcurrentOperationCount = 1 }) { motion, error ->
                if (motion != null) {
                    val (gx, gy, gz) = motion.gravity.useContents { Triple(x, y, z) }
                    val rotationZ = motion.rotationRate.useContents { z }
                    trySend(orientationSampleFromCoreMotion(motion.timestamp, gx, gy, gz, rotationZ))
                } else if (error != null) {
                    close()
                }
            }
            awaitClose { manager.stopDeviceMotionUpdates() }
        }
    }

    private companion object {
        const val UPDATE_INTERVAL_S = 0.02
    }
}
