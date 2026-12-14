package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GradeConfigCodecTest {
    private val custom = GradeConfig(
        deadZoneDeg = 12f,
        gradeUpperBoundsDeg = listOf(30f, 80f),
        labels = listOf("FLAT", "a b", "H"),
        hysteresisDeg = 5f,
    )

    private fun newEntries(config: GradeConfig): MutableMap<String, Any?> = GradeConfigCodec.encode(config).toMutableMap()

    private fun oldEntries(deadZone: Any?, bounds: List<Any?>, hysteresis: Any?): MutableMap<String, Any?> {
        val m = mutableMapOf<String, Any?>()
        m["grade_dead_zone_deg"] = deadZone
        bounds.forEachIndexed { i, v -> m["grade_bound_${i + 1}_deg"] = v }
        m["grade_hysteresis_deg"] = hysteresis
        return m
    }

    private val legacyOld get() = oldEntries(15, listOf(45, 90, 150, 240, 360), 5)

    @Test
    fun everyPresetSurvivesARoundTrip() {
        for (preset in GradeScalePreset.entries) {
            assertEquals(preset.config(), GradeConfigCodec.decode(GradeConfigCodec.encode(preset.config())), preset.title)
        }
    }

    @Test
    fun aCustomScaleSurvivesARoundTripWithItsLabelsAndDefaultTimings() {
        val decoded = GradeConfigCodec.decode(GradeConfigCodec.encode(custom))
        assertEquals(custom, decoded)
        assertEquals(1000L, decoded!!.peakResetMs)
        assertEquals(500L, decoded.staleAfterMs)
    }

    @Test
    fun encodeWritesOnlyTheVersionedKeys() {
        assertEquals(
            mapOf<String, Any>(
                "scale_v2_version" to 1,
                "scale_v2_count" to 3,
                "scale_v2_dead_zone_deg" to 12,
                "scale_v2_hysteresis_deg" to 5,
                "scale_v2_bound_0_deg" to 30,
                "scale_v2_bound_1_deg" to 80,
                "scale_v2_label_0" to "FLAT",
                "scale_v2_label_1" to "a b",
                "scale_v2_label_2" to "H",
            ),
            GradeConfigCodec.encode(custom),
        )
    }

    @Test
    fun emptyOrUnrelatedEntriesGiveNull() {
        assertNull(GradeConfigCodec.decode(emptyMap()))
        assertNull(GradeConfigCodec.decode(mapOf("zero_offset_deg" to 1.5f)))
    }

    @Test
    fun theOldKeysMigrateToSixGradesLabelledSixDownToOne() {
        val migrated = GradeConfigCodec.decode(legacyOld)
        assertNotNull(migrated)
        assertEquals(LegacyConfig, migrated)
        assertEquals(listOf("6", "5", "4", "3", "2", "1"), migrated.labels)
        assertEquals(15f, migrated.deadZoneDeg)
        assertEquals(listOf(45f, 90f, 150f, 240f, 360f), migrated.gradeUpperBoundsDeg)
        assertEquals(5f, migrated.hysteresisDeg)
    }

    @Test
    fun invalidOldKeysGiveNull() {
        assertNull(GradeConfigCodec.decode(oldEntries(15, listOf(45, 40, 150, 240, 360), 5)))   // not increasing
        assertNull(GradeConfigCodec.decode(oldEntries(50, listOf(60, 70, 80, 90, 100), 5)))     // breaks the gap rule
        assertNull(GradeConfigCodec.decode(oldEntries(-1, listOf(45, 90, 150, 240, 360), 0)))   // negative
    }

    @Test
    fun aMissingOldKeyGivesNull() {
        for (key in legacyOld.keys) {
            val entries = legacyOld
            entries.remove(key)
            assertNull(GradeConfigCodec.decode(entries), "without $key")
        }
    }

    @Test
    fun aMistypedOldValueGivesNull() {
        for (wrong in listOf<Any>("five", 5L, 5.0f, true)) {
            val entries = legacyOld
            entries["grade_hysteresis_deg"] = wrong
            assertNull(GradeConfigCodec.decode(entries), "value $wrong (${wrong::class.simpleName})")
        }
    }

    @Test
    fun theNewFormatWinsOverTheOldKeys() {
        val entries = legacyOld
        entries.putAll(newEntries(GradeScalePreset.SIX_TO_ONE.config()))
        assertEquals(GradeScalePreset.SIX_TO_ONE.config(), GradeConfigCodec.decode(entries))
    }

    @Test
    fun aBrokenNewFormatDoesNotFallBackToTheOldKeys() {
        val entries = legacyOld
        entries.putAll(newEntries(GradeScalePreset.SIX_TO_ONE.config()))
        entries.remove("scale_v2_label_2")
        assertNull(GradeConfigCodec.decode(entries))
    }

    @Test
    fun anUnknownVersionGivesNull() {
        for (version in listOf<Any>(0, 2, "1", 1L)) {
            val entries = newEntries(GradeScalePreset.ONE_TO_SIX.config())
            entries["scale_v2_version"] = version
            assertNull(GradeConfigCodec.decode(entries), "version $version")
        }
    }

    @Test
    fun aGradeCountOutsideTwoToTwelveOrNotMatchingTheKeysGivesNull() {
        for (count in listOf(0, 1, 7, 13, -3)) {
            val entries = newEntries(GradeScalePreset.ONE_TO_SIX.config())
            entries["scale_v2_count"] = count
            assertNull(GradeConfigCodec.decode(entries), "count $count")
        }
    }

    @Test
    fun labelsThatBreakTheRulesGiveNull() {
        val cases = mapOf(
            "empty" to listOf("", "5", "4", "3", "2", "1"),
            "too long" to listOf("ABCDE", "5", "4", "3", "2", "1"),
            "leading space" to listOf(" 6", "5", "4", "3", "2", "1"),
            "duplicate" to listOf("6", "6", "4", "3", "2", "1"),
            "duplicate ignoring case" to listOf("a", "A", "4", "3", "2", "1"),
        )
        for ((name, labels) in cases) {
            val entries = newEntries(GradeScalePreset.ONE_TO_SIX.config())
            labels.forEachIndexed { i, label -> entries["scale_v2_label_$i"] = label }
            assertNull(GradeConfigCodec.decode(entries), name)
        }
    }

    @Test
    fun mistypedNewValuesGiveNull() {
        val wrong = mapOf<String, Any>(
            "scale_v2_label_0" to 6,
            "scale_v2_bound_0_deg" to "20",
            "scale_v2_dead_zone_deg" to 10L,
            "scale_v2_hysteresis_deg" to 4.0f,
            "scale_v2_count" to "6",
        )
        for ((key, value) in wrong) {
            val entries = newEntries(GradeScalePreset.ONE_TO_SIX.config())
            entries[key] = value
            assertNull(GradeConfigCodec.decode(entries), "$key as ${value::class.simpleName}")
        }
    }
}
