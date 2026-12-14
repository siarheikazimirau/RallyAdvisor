package com.kazimirau.rallyadvisor.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.Foundation.NSNumber
import platform.Foundation.NSUserDefaults

/**
 * One `NSUserDefaults` suite, read with the strictness of Android's `SharedPreferences.all`: a getter returns null when
 * the key is missing or holds a value of another type. A plist has one integer type and one real type, so an `Int` and a
 * `Long` are told apart only by range, and a `Float` is a real number.
 */
@OptIn(ExperimentalForeignApi::class)
internal class NsPrefs(private val suiteName: String) {
    private val defaults = NSUserDefaults(suiteName = suiteName)

    private enum class Kind { Bool, Integer, Real, Other }

    private fun NSNumber.kind(): Kind = when (objCType?.toKString()) {
        "c", "B" -> Kind.Bool
        "q", "Q", "l", "L", "i", "I", "s", "S" -> Kind.Integer
        "f", "d" -> Kind.Real
        else -> Kind.Other
    }

    private fun number(key: String): NSNumber? = defaults.objectForKey(key) as? NSNumber

    fun getBoolean(key: String): Boolean? = number(key)?.takeIf { it.kind() == Kind.Bool }?.boolValue

    fun getLong(key: String): Long? = number(key)?.takeIf { it.kind() == Kind.Integer }?.longValue

    fun getInt(key: String): Int? = getLong(key)?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()

    fun getFloat(key: String): Float? = number(key)?.takeIf { it.kind() == Kind.Real }?.floatValue

    fun getString(key: String): String? = defaults.objectForKey(key) as? String

    fun putBoolean(key: String, value: Boolean) = defaults.setBool(value, forKey = key)

    fun putInt(key: String, value: Int) = defaults.setInteger(value.toLong(), forKey = key)

    fun putLong(key: String, value: Long) = defaults.setInteger(value, forKey = key)

    fun putFloat(key: String, value: Float) = defaults.setFloat(value, forKey = key)

    fun putString(key: String, value: String) = defaults.setObject(value, forKey = key)

    fun remove(key: String) = defaults.removeObjectForKey(key)

    /** Every value of this suite as the codecs expect it: Boolean, Int (Long when it does not fit), Float or String. */
    fun all(): Map<String, Any> {
        val domain = NSUserDefaults.standardUserDefaults.persistentDomainForName(suiteName) ?: return emptyMap()
        val out = HashMap<String, Any>()
        for ((k, v) in domain) {
            val key = k as? String ?: continue
            when {
                v is String -> out[key] = v
                v is NSNumber -> when (v.kind()) {
                    Kind.Bool -> out[key] = v.boolValue
                    Kind.Integer -> out[key] = v.longValue.let { if (it in Int.MIN_VALUE..Int.MAX_VALUE) it.toInt() else it }
                    Kind.Real -> out[key] = v.floatValue
                    Kind.Other -> Unit
                }
            }
        }
        return out
    }

    /** Writes every entry of a codec's map. The codecs produce only Boolean, Int and String values; anything else is a bug. */
    fun putAll(entries: Map<String, Any>) {
        for ((key, value) in entries) {
            when (value) {
                is Boolean -> putBoolean(key, value)
                is Int -> putInt(key, value)
                is String -> putString(key, value)
                else -> error("Unexpected value type for $key: ${value::class}")
            }
        }
    }
}
