package com.kazimirau.rallyadvisor.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.kazimirau.rallyadvisor.app.AppMode
import com.kazimirau.rallyadvisor.app.activeMode
import com.kazimirau.rallyadvisor.liaison.GpsStartAction
import com.kazimirau.rallyadvisor.liaison.LiaisonModel
import com.kazimirau.rallyadvisor.liaison.gpsStartAction
import com.kazimirau.rallyadvisor.liaison.isPermanentlyDenied

/** Asks for the location permission and starts or stops [LiaisonService]. Create it in `onCreate` (it registers a launcher). */
class LiaisonController(private val activity: ComponentActivity, private val model: LiaisonModel) {
    private val app get() = activity.application as RallyAdvisorApp
    private var rationaleBefore = false
    private var askedBefore = false

    private val launcher = activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        val granted = hasLocationPermission()
        model.setPermission(granted)
        if (granted) {
            clearPermissionFlags()
            // The user may have switched to Recce while the dialog was open.
            if (app.navigator.screen.value.activeMode == AppMode.Liaison) startService()
        } else {
            val rationaleAfter = ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
            app.gpsPermissionPermanentlyDenied = isPermanentlyDenied(rationaleBefore, rationaleAfter, askedBefore)
        }
    }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Liaison became active, or the app came back to the front: start unless the user stopped it or refused the permission. */
    fun ensureRunning() = start(auto = true)

    /** The user pressed Start GPS. */
    fun userStart() {
        model.clearUserStop()
        start(auto = false)
    }

    /** The user tapped the GPS button while tracking: the same as Stop in the notification (remembered, service stopped). */
    fun userStop() {
        model.stopByUser()
        stop()
    }

    fun stop() {
        activity.stopService(Intent(activity, LiaisonService::class.java))
    }

    private fun start(auto: Boolean) {
        val granted = hasLocationPermission()
        val action = gpsStartAction(auto, model.state.value.stoppedByUser, granted, app.gpsPermissionAsked, app.gpsPermissionPermanentlyDenied)
        when (action) {
            // A restored Stop (new process) shows "stopped", not "permission needed", when the permission is there.
            GpsStartAction.Wait -> model.setPermission(granted)
            GpsStartAction.Start -> {
                clearPermissionFlags()
                model.setPermission(true)
                startService()
            }
            GpsStartAction.OpenSettings -> activity.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${activity.packageName}")),
            )
            GpsStartAction.Ask -> {
                askedBefore = app.gpsPermissionAsked   // read before this request marks itself as asked
                app.gpsPermissionAsked = true
                rationaleBefore = ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
                launcher.launch(permissions())
            }
        }
    }

    private fun clearPermissionFlags() {
        app.gpsPermissionAsked = false
        app.gpsPermissionPermanentlyDenied = false
    }

    private fun startService() {
        ContextCompat.startForegroundService(activity, Intent(activity, LiaisonService::class.java))
    }

    private fun permissions(): Array<String> = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }.toTypedArray()
}
