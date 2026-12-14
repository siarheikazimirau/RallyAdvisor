package com.kazimirau.rallyadvisor.recce

/**
 * The Recce app settings: whether the volume buttons set the wheel straight, whether the peak is shown and for how
 * long it is held ([peakDelayMs]), and whether the angle is shown. The defaults keep the behaviour of earlier versions.
 */
data class RecceSettings(
    val volumeKeysSetStraight: Boolean = true,
    val showPeak: Boolean = true,
    val peakDelayMs: Int = DEFAULT_PEAK_DELAY_MS,
    val showAngle: Boolean = true,
) {
    init {
        require(peakDelayMs in MIN_PEAK_DELAY_MS..MAX_PEAK_DELAY_MS) { "peakDelayMs out of range: $peakDelayMs" }
    }

    companion object {
        const val MIN_PEAK_DELAY_MS = 100
        const val MAX_PEAK_DELAY_MS = 5000
        const val DEFAULT_PEAK_DELAY_MS = 1000
    }
}

/**
 * Parses a peak delay typed in seconds ("1", "0.1", "2,5", "5.00") into milliseconds. Digits with an optional "." or
 * "," followed by one or two digits; a digit is needed before the separator. Integer arithmetic only. Returns null for
 * anything else, including values outside 0.1 to 5 seconds; never throws.
 */
fun parsePeakDelaySeconds(text: String): Int? {
    val s = text.trim()
    if (s.isEmpty()) return null
    val sep = s.indexOfFirst { it == '.' || it == ',' }
    val whole = if (sep < 0) s else s.substring(0, sep)
    val fraction = if (sep < 0) "" else s.substring(sep + 1)
    if (whole.isEmpty() || !whole.all { it in '0'..'9' }) return null
    if (sep >= 0 && (fraction.length !in 1..2 || !fraction.all { it in '0'..'9' })) return null
    var seconds = 0
    for (c in whole) {
        seconds = seconds * 10 + (c - '0')
        // Past the largest allowed value: stop before the Int can overflow on a very long digit string.
        if (seconds > RecceSettings.MAX_PEAK_DELAY_MS / 1000) return null
    }
    val hundredths = when (fraction.length) {
        0 -> 0
        1 -> (fraction[0] - '0') * 10
        else -> (fraction[0] - '0') * 10 + (fraction[1] - '0')
    }
    val ms = seconds * 1000 + hundredths * 10
    return if (ms in RecceSettings.MIN_PEAK_DELAY_MS..RecceSettings.MAX_PEAK_DELAY_MS) ms else null
}

/** The peak delay in seconds as text: "." as separator, no trailing zeros ("1", "0.1", "1.25"). */
fun formatPeakDelaySeconds(ms: Int): String {
    val whole = ms / 1000
    val hundredths = (ms % 1000) / 10
    return when {
        hundredths == 0 -> "$whole"
        hundredths % 10 == 0 -> "$whole.${hundredths / 10}"
        else -> "$whole.${hundredths.toString().padStart(2, '0')}"
    }
}

/**
 * Turns [RecceSettings] into plain key/value entries and back. [decode] never throws: a missing, mistyped or
 * out-of-range value gives the default of that field only.
 */
object RecceSettingsCodec {
    const val KEY_VOLUME_KEYS_SET_STRAIGHT = "volume_keys_set_straight"
    const val KEY_SHOW_PEAK = "show_peak"
    const val KEY_PEAK_DELAY_MS = "peak_delay_ms"
    const val KEY_SHOW_ANGLE = "show_angle"

    fun encode(settings: RecceSettings): Map<String, Any> = mapOf(
        KEY_VOLUME_KEYS_SET_STRAIGHT to settings.volumeKeysSetStraight,
        KEY_SHOW_PEAK to settings.showPeak,
        KEY_PEAK_DELAY_MS to settings.peakDelayMs,
        KEY_SHOW_ANGLE to settings.showAngle,
    )

    fun decode(entries: Map<String, Any?>): RecceSettings {
        val defaults = RecceSettings()
        val delay = (entries[KEY_PEAK_DELAY_MS] as? Int)
            ?.takeIf { it in RecceSettings.MIN_PEAK_DELAY_MS..RecceSettings.MAX_PEAK_DELAY_MS }
        return RecceSettings(
            volumeKeysSetStraight = entries[KEY_VOLUME_KEYS_SET_STRAIGHT] as? Boolean ?: defaults.volumeKeysSetStraight,
            showPeak = entries[KEY_SHOW_PEAK] as? Boolean ?: defaults.showPeak,
            peakDelayMs = delay ?: defaults.peakDelayMs,
            showAngle = entries[KEY_SHOW_ANGLE] as? Boolean ?: defaults.showAngle,
        )
    }
}
