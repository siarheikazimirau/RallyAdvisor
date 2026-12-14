package com.kazimirau.rallyadvisor.liaison

/**
 * What Liaison Mode keeps between runs. Odometers in millimetres; the arrival as an instant (epoch milliseconds);
 * [stoppedByUser] is true after the user pressed Stop, until they press Start GPS or switch to Recce.
 */
data class LiaisonSnapshot(
    val odometer1Mm: Long,
    val odometer2Mm: Long,
    val arrivalMillis: Long?,
    val stoppedByUser: Boolean = false,
)

interface LiaisonStorage {
    /** The saved values, or null when nothing valid is stored. */
    fun load(): LiaisonSnapshot?

    fun save(snapshot: LiaisonSnapshot)
}
