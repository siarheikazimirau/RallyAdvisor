package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ScaleLibraryCodecTest {
    private val customConfig = GradeConfig(
        deadZoneDeg = 12f,
        gradeUpperBoundsDeg = listOf(30f, 80f),
        labels = listOf("FLAT", "a b", "H"),
        hysteresisDeg = 5f,
    )

    private fun entries(library: ScaleLibrary): MutableMap<String, Any?> = ScaleLibraryCodec.encode(library).toMutableMap()

    private fun seededEntries() = entries(ScaleLibrary.seeded())

    @Test
    fun roundTripOfSeededAndCustomLibraries() {
        val seeded = ScaleLibrary.seeded()
        assertEquals(seeded, ScaleLibraryCodec.decode(ScaleLibraryCodec.encode(seeded)))

        var full = seeded
        for (i in 1..6) full = full.saveAs("Copy $i", customConfig)
        assertEquals(10, full.items.size)
        assertEquals(full, ScaleLibraryCodec.decode(ScaleLibraryCodec.encode(full)))

        val withExtra = ScaleLibrary.initial(customConfig, "Custom")
        assertEquals(5, withExtra.items.size)
        assertEquals(withExtra, ScaleLibraryCodec.decode(ScaleLibraryCodec.encode(withExtra)))
    }

    @Test
    fun seededNamesAreAcceptedWhenDecoding() {
        val decoded = ScaleLibraryCodec.decode(seededEntries())
        assertNotNull(decoded)
        assertEquals(GradeScalePreset.entries.map { it.title }, decoded.items.map { it.name })
    }

    @Test
    fun exactKeyNames() {
        val e = seededEntries()
        assertEquals(1, e["scales_v3_version"])
        assertEquals(4, e["scales_v3_count"])
        assertEquals("1 to 6", e["scales_v3_0_name"])
        assertEquals("ONE_TO_SIX", e["scales_v3_0_preset"])
        assertEquals(10, e["scales_v3_0_dead_zone_deg"])
        assertEquals(20, e["scales_v3_0_bound_0_deg"])
        assertEquals("6", e["scales_v3_0_label_0"])
        assertFalse(e.keys.any { it.startsWith("scale_v2_") })
    }

    @Test
    fun copyHasEmptyPresetKey() {
        val library = ScaleLibrary.seeded().saveAs("Copy", customConfig)
        val e = entries(library)
        assertEquals("", e["scales_v3_4_preset"])
        assertNull(ScaleLibraryCodec.decode(e)!!.items[4].presetKey)
    }

    @Test
    fun corruptLibrariesLoadAsNull() {
        fun broken(change: MutableMap<String, Any?>.() -> Unit): ScaleLibrary? =
            ScaleLibraryCodec.decode(seededEntries().apply(change))

        assertNull(broken { remove("scales_v3_version") }, "missing version")
        assertNull(broken { put("scales_v3_version", 2) }, "version 2")
        assertNull(broken { put("scales_v3_count", 0) }, "count 0")
        assertNull(broken { put("scales_v3_count", 11) }, "count 11")
        assertNull(broken { put("scales_v3_count", "4") }, "count as String")
        assertNull(broken { remove("scales_v3_1_name") }, "missing name")
        assertNull(broken { put("scales_v3_1_name", "") }, "empty name")
        assertNull(broken { put("scales_v3_1_name", "   ") }, "blank name")
        assertNull(broken { put("scales_v3_1_name", "a".repeat(13)) }, "name too long")
        assertNull(broken { put("scales_v3_1_name", "1 TO 6") }, "names equal ignoring case")
        assertNull(broken { put("scales_v3_1_preset", "NO_SUCH_PRESET") }, "unknown preset")
        assertNull(broken { put("scales_v3_0_bound_0_deg", "20") }, "String bound")
        assertNull(broken { put("scales_v3_0_bound_0_deg", 500) }, "bounds not increasing")
        assertNull(broken { remove("scales_v3_2_label_1") }, "missing config key")
    }

    @Test
    fun emptyMapLoadsAsNull() {
        assertNull(ScaleLibraryCodec.decode(emptyMap()))
    }
}
