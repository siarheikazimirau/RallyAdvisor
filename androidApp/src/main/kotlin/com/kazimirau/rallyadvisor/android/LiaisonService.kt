package com.kazimirau.rallyadvisor.android

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.kazimirau.rallyadvisor.liaison.GpsFix
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Keeps GPS fixes flowing into the shared [com.kazimirau.rallyadvisor.liaison.LiaisonModel] while the app is minimised.
 * Started from the visible activity as a foreground service of type `location`, so the while-in-use permission is enough.
 */
class LiaisonService : Service() {
    private lateinit var locationManager: LocationManager
    private var receiving = false
    private val scope = MainScope()

    /** Holds the headset's "previous track" button while tracking runs, if the rider turned that on. */
    private lateinit var previousTrack: PreviousTrackButton

    private val model get() = (application as RallyAdvisorApp).liaisonModel

    // Not a lambda: before API 30 the other callbacks are abstract and the framework calls them.
    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            // The model does not look at `tracking`, so a late callback after Stop must not reach it.
            if (receiving) model.onFix(location.toGpsFix())
        }

        override fun onProviderEnabled(provider: String) {
            if (receiving && provider == LocationManager.GPS_PROVIDER) model.setLocationEnabled(true)
        }

        override fun onProviderDisabled(provider: String) {
            if (receiving && provider == LocationManager.GPS_PROVIDER) model.setLocationEnabled(false)
        }

        @Suppress("OVERRIDE_DEPRECATION")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        previousTrack = PreviousTrackButton(this) { model.tapReset() }
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID, getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW,
            )
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            model.stopByUser()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        // Never sticky: after a system kill the service must not come back by itself (no activity is visible then, and
        // starting a location foreground service from the background is refused on targetSdk 34+).
        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: SecurityException) {
            model.setPermission(false)
            stopSelf()
            return START_NOT_STICKY
        } catch (e: RuntimeException) {
            // e.g. ForegroundServiceStartNotAllowedException (API 31+): not allowed to start from the background.
            stopSelf()
            return START_NOT_STICKY
        }
        if (!startUpdates()) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startUpdates(): Boolean {
        if (receiving) return true
        return try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper())
            receiving = true
            scope.launch { (application as RallyAdvisorApp).navigator.previousTrackResets.collect(previousTrack::hold) }
            model.setPermission(true)
            model.setTracking(true)
            // The callbacks above fire only on a change, so read the setting once at the start.
            model.setLocationEnabled(locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER))
            true
        } catch (e: SecurityException) {
            model.setPermission(false)
            false
        } catch (e: IllegalArgumentException) {
            false   // no GPS provider on this device
        }
    }

    override fun onDestroy() {
        scope.cancel()
        previousTrack.hold(false)
        // Stop delivery first, then write out the unsaved distance, then report "not tracking".
        if (receiving) locationManager.removeUpdates(listener)
        receiving = false
        model.flush()
        model.setTracking(false)
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, launcherIntent(), PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, LiaisonService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(open)
            .addAction(0, getString(R.string.notification_stop), stop)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    /** Looks like the launcher's intent, so a tap brings the existing task forward instead of stacking a second activity. */
    private fun launcherIntent() =
        Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    private fun Location.toGpsFix() = GpsFix(
        timeMs = elapsedRealtimeNanos / 1_000_000L,
        latitude = latitude,
        longitude = longitude,
        accuracyM = if (hasAccuracy()) accuracy else Float.MAX_VALUE,
        speedMps = if (hasSpeed()) speed else null,
    )

    companion object {
        const val ACTION_STOP = "com.kazimirau.rallyadvisor.action.STOP_TRACKING"
        private const val CHANNEL_ID = "liaison_tracking"
        private const val NOTIFICATION_ID = 1
    }
}
