package com.kazimirau.rallyadvisor.android

import android.content.Context
import com.kazimirau.rallyadvisor.liaison.LiaisonSnapshot
import com.kazimirau.rallyadvisor.liaison.LiaisonStorage
import com.kazimirau.rallyadvisor.liaison.Odometer

/**
 * Stores the odometers, the arrival instant and the user's Stop. A missing, mistyped or out-of-range odometer loads as
 * null (the model then starts from zero); a bad arrival or Stop flag is ignored on its own. [prefsName] lets tests use a file of their own.
 */
class SharedPrefsLiaisonStorage(context: Context, prefsName: String = DEFAULT_PREFS_NAME) : LiaisonStorage {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun load(): LiaisonSnapshot? {
        val all = prefs.all
        val odo1 = (all[KEY_ODO1] as? Long)?.takeIf { it in 0 until Odometer.WRAP_MM } ?: return null
        val odo2 = (all[KEY_ODO2] as? Long)?.takeIf { it in 0 until Odometer.WRAP_MM } ?: return null
        return LiaisonSnapshot(odo1, odo2, all[KEY_ARRIVAL] as? Long, all[KEY_STOPPED] as? Boolean ?: false)
    }

    override fun save(snapshot: LiaisonSnapshot) {
        val arrival = snapshot.arrivalMillis
        prefs.edit().apply {
            putLong(KEY_ODO1, snapshot.odometer1Mm)
            putLong(KEY_ODO2, snapshot.odometer2Mm)
            if (arrival != null) putLong(KEY_ARRIVAL, arrival) else remove(KEY_ARRIVAL)
            putBoolean(KEY_STOPPED, snapshot.stoppedByUser)
        }.apply()
    }

    companion object {
        /** The file the app really uses. Renaming it would silently drop every user's odometers. */
        const val DEFAULT_PREFS_NAME = "liaison"
        private const val KEY_ODO1 = "odo1_mm"
        private const val KEY_ODO2 = "odo2_mm"
        private const val KEY_ARRIVAL = "arrival_ms"
        private const val KEY_STOPPED = "stopped_by_user"
    }
}
