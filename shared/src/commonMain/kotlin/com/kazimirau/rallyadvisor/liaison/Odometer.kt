package com.kazimirau.rallyadvisor.liaison

/** A trip meter: distance in millimetres, shown in hundredths of a kilometre, wrapping to zero after 999.99 km. */
data class Odometer(val mm: Long = 0L) {
    init {
        require(mm in 0 until WRAP_MM) { "odometer out of range: $mm" }
    }

    val hundredths: Int get() = hundredthsIn(DistanceUnit.Km)

    /** Whole hundredths of [unit] (rounded down), for the display and the editor. */
    fun hundredthsIn(unit: DistanceUnit): Int = (mm * 100 / unit.mmPerUnit).toInt()

    /** Adds a distance; a negative step is ignored. */
    fun add(deltaMm: Long): Odometer = Odometer((mm + deltaMm.coerceAtLeast(0L)) % WRAP_MM)

    fun display(unit: DistanceUnit = DistanceUnit.Km): String {
        val h = hundredthsIn(unit)
        return "${h / 100}.${(h % 100).toString().padStart(2, '0')}"
    }

    companion object {
        const val WRAP_MM = 1_000_000_000L   // 1000 km

        /**
         * Rounds up to the next millimetre, so what was typed reads back the same ([hundredthsIn] rounds down).
         * 999.99 miles is more than the wrap, so the result is held just under it.
         */
        fun fromHundredths(hundredths: Int, unit: DistanceUnit = DistanceUnit.Km): Odometer =
            Odometer(((hundredths.coerceIn(0, 99_999).toLong() * unit.mmPerUnit + 99) / 100).coerceAtMost(WRAP_MM - 1))
    }
}
