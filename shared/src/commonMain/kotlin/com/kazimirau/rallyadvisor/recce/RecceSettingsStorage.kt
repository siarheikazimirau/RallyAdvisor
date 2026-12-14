package com.kazimirau.rallyadvisor.recce

/** Persists the Recce app settings. See [RecceSettingsCodec] for the format. */
interface RecceSettingsStorage {
    /** The stored settings; any missing or invalid field falls back to its default, so this never fails. */
    fun load(): RecceSettings

    fun save(settings: RecceSettings)
}
