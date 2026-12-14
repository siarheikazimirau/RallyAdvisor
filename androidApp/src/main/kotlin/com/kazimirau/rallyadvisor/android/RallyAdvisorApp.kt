package com.kazimirau.rallyadvisor.android

import android.app.Application
import com.kazimirau.rallyadvisor.app.AppNavigator
import com.kazimirau.rallyadvisor.liaison.DistanceTracker
import com.kazimirau.rallyadvisor.liaison.LiaisonModel
import com.kazimirau.rallyadvisor.recce.MonotonicClock

/** Owns the objects that must outlive the activity: the navigator and the Liaison model the GPS service feeds. */
class RallyAdvisorApp : Application() {
    private val gpsPrefs by lazy { getSharedPreferences(GPS_PERMISSION_PREFS, MODE_PRIVATE) }

    /** A location permission request was launched at some time, also in an earlier process. Wrong-typed values read as false. */
    var gpsPermissionAsked: Boolean
        get() = gpsPrefs.all[KEY_ASKED] as? Boolean ?: false
        set(value) = gpsPrefs.edit().putBoolean(KEY_ASKED, value).apply()

    /** The system no longer shows the permission dialog ("don't ask again"); persisted so a later process still knows. */
    var gpsPermissionPermanentlyDenied: Boolean
        get() = gpsPrefs.all[KEY_PERMANENTLY_DENIED] as? Boolean ?: false
        set(value) = gpsPrefs.edit().putBoolean(KEY_PERMANENTLY_DENIED, value).apply()

    val navigator: AppNavigator by lazy { AppNavigator(SharedPrefsAppSettingsStorage(this)) }

    val liaisonModel: LiaisonModel by lazy {
        LiaisonModel(
            storage = SharedPrefsLiaisonStorage(this),
            wallClock = AndroidWallClock,
            monotonic = MonotonicClock,
            tracker = DistanceTracker(),
        )
    }

    private companion object {
        const val GPS_PERMISSION_PREFS = "gps_permission"
        const val KEY_ASKED = "asked_ever"
        const val KEY_PERMANENTLY_DENIED = "permanently_denied"
    }
}
