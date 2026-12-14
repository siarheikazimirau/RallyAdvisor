package com.kazimirau.rallyadvisor.liaison

/**
 * Lets a platform location source feed [LiaisonModel] only while tracking runs: the model does not look at `tracking`,
 * so a late callback after Stop must not reach it (the same guard the Android service keeps with `receiving`).
 */
class GpsFeed(private val model: LiaisonModel) {
    var receiving: Boolean = false
        private set

    fun start(locationEnabled: Boolean) {
        receiving = true
        model.setPermission(true)
        model.setTracking(true)
        model.setLocationEnabled(locationEnabled)
    }

    fun offer(fix: GpsFix) {
        if (receiving) model.onFix(fix)
    }

    fun setLocationEnabled(on: Boolean) {
        if (receiving) model.setLocationEnabled(on)
    }

    /** Stop delivery first, then write out the unsaved distance, then report "not tracking". */
    fun stop() {
        receiving = false
        model.flush()
        model.setTracking(false)
    }
}
