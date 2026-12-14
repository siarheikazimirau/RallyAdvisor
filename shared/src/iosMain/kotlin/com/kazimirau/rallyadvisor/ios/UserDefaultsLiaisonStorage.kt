package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.liaison.LiaisonSnapshot
import com.kazimirau.rallyadvisor.liaison.LiaisonStorage
import com.kazimirau.rallyadvisor.liaison.Odometer

/**
 * The twin of `SharedPrefsLiaisonStorage`: a missing, mistyped or out-of-range odometer loads as null; a bad arrival
 * or Stop flag is ignored on its own.
 */
class UserDefaultsLiaisonStorage(prefsName: String = DEFAULT_PREFS_NAME) : LiaisonStorage {
    private val prefs = NsPrefs(prefsName)

    override fun load(): LiaisonSnapshot? {
        val odo1 = prefs.getLong(KEY_ODO1)?.takeIf { it in 0 until Odometer.WRAP_MM } ?: return null
        val odo2 = prefs.getLong(KEY_ODO2)?.takeIf { it in 0 until Odometer.WRAP_MM } ?: return null
        return LiaisonSnapshot(odo1, odo2, prefs.getLong(KEY_ARRIVAL), prefs.getBoolean(KEY_STOPPED) ?: false)
    }

    override fun save(snapshot: LiaisonSnapshot) {
        prefs.putLong(KEY_ODO1, snapshot.odometer1Mm)
        prefs.putLong(KEY_ODO2, snapshot.odometer2Mm)
        val arrival = snapshot.arrivalMillis
        if (arrival != null) prefs.putLong(KEY_ARRIVAL, arrival) else prefs.remove(KEY_ARRIVAL)
        prefs.putBoolean(KEY_STOPPED, snapshot.stoppedByUser)
    }

    companion object {
        const val DEFAULT_PREFS_NAME = "liaison"
        private const val KEY_ODO1 = "odo1_mm"
        private const val KEY_ODO2 = "odo2_mm"
        private const val KEY_ARRIVAL = "arrival_ms"
        private const val KEY_STOPPED = "stopped_by_user"
    }
}
