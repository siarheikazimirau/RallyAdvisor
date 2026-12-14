package com.kazimirau.rallyadvisor.android

import android.content.SharedPreferences

/** Writes every entry of a codec's map. The codecs produce only Boolean, Int and String values; anything else is a bug. */
internal fun SharedPreferences.Editor.putAll(entries: Map<String, Any>) {
    for ((key, value) in entries) {
        when (value) {
            is Boolean -> putBoolean(key, value)
            is Int -> putInt(key, value)
            is String -> putString(key, value)
            else -> error("Unexpected value type for $key: ${value::class}")
        }
    }
}
