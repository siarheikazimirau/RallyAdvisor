package com.kazimirau.rallyadvisor.recce

/**
 * Turns a [ScaleLibrary] into plain key/value entries and back. Keys: [KEY_VERSION], [KEY_COUNT], and per item `i`
 * `scales_v3_<i>_name`, `scales_v3_<i>_preset` (the [GradeScalePreset] enum name, or "" for none) and the config
 * entries of [GradeConfigCodec] re-keyed from `scale_v2_<rest>` to `scales_v3_<i>_<rest>`.
 */
object ScaleLibraryCodec {
    const val PREFIX = "scales_v3_"
    const val VERSION = 1
    private const val KEY_VERSION = PREFIX + "version"
    private const val KEY_COUNT = PREFIX + "count"
    private const val CONFIG_PREFIX = GradeConfigCodec.NEW_PREFIX
    private fun itemPrefix(i: Int) = "$PREFIX${i}_"

    fun encode(library: ScaleLibrary): Map<String, Any> {
        val entries = mutableMapOf<String, Any>()
        entries[KEY_VERSION] = VERSION
        entries[KEY_COUNT] = library.items.size
        library.items.forEachIndexed { i, item ->
            val p = itemPrefix(i)
            entries[p + "name"] = item.name
            entries[p + "preset"] = item.presetKey?.name ?: ""
            for ((key, value) in GradeConfigCodec.encode(item.config)) {
                entries[p + key.removePrefix(CONFIG_PREFIX)] = value
            }
        }
        return entries
    }

    /** The stored library, or null when anything is missing, mistyped or invalid; never throws. */
    fun decode(entries: Map<String, Any?>): ScaleLibrary? {
        if (entries[KEY_VERSION] != VERSION) return null
        val count = entries[KEY_COUNT] as? Int ?: return null
        if (count !in 1..ScaleLibrary.MAX_SCALES) return null
        val items = mutableListOf<NamedScale>()
        for (i in 0 until count) {
            val p = itemPrefix(i)
            val name = (entries[p + "name"] as? String)?.trim() ?: return null
            if (name.isEmpty() || name.length > ScaleLibrary.MAX_NAME_LENGTH) return null
            if (items.any { it.name.equals(name, ignoreCase = true) }) return null
            val presetName = entries[p + "preset"] as? String ?: return null
            val preset = if (presetName.isEmpty()) null
            else GradeScalePreset.entries.firstOrNull { it.name == presetName } ?: return null
            val configEntries = entries
                .filterKeys { it.startsWith(p) }
                .mapKeys { CONFIG_PREFIX + it.key.removePrefix(p) }
            val config = GradeConfigCodec.decode(configEntries) ?: return null
            items += NamedScale(name, config, preset)
        }
        return ScaleLibrary(items)
    }
}
