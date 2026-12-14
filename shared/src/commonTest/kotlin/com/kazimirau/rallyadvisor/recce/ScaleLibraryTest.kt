package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScaleLibraryTest {
    private val custom = GradeConfig(
        deadZoneDeg = 12f,
        gradeUpperBoundsDeg = listOf(30f, 80f),
        labels = listOf("A", "B", "C"),
        hysteresisDeg = 4f,
    )

    private fun full(): ScaleLibrary {
        var library = ScaleLibrary.seeded()
        for (i in 1..(ScaleLibrary.MAX_SCALES - library.items.size)) library = library.saveAs("S$i", custom)
        return library
    }

    @Test
    fun seededHasTheFourPresetsInOrder() {
        val library = ScaleLibrary.seeded()
        assertEquals(listOf("1 to 6", "6 to 1", "1 to 9", "9 to 1"), library.items.map { it.name })
        GradeScalePreset.entries.forEachIndexed { i, preset ->
            assertEquals(preset.config(), library.items[i].config)
            assertEquals(preset, library.items[i].presetKey)
        }
    }

    @Test
    fun initialAddsCustomOnlyWhenNothingMatches() {
        assertEquals(4, ScaleLibrary.initial(GradeScalePreset.SIX_TO_ONE.config(), "Custom").items.size)
        val library = ScaleLibrary.initial(custom, "Custom")
        assertEquals(5, library.items.size)
        assertEquals(NamedScale("Custom", custom, null), library.items.last())
    }

    @Test
    fun saveChangesTheItemItselfAndKeepsNameAndPresetKey() {
        val saved = ScaleLibrary.seeded().save(0, custom)
        assertEquals(NamedScale("1 to 6", custom, GradeScalePreset.ONE_TO_SIX), saved.items[0])
        assertEquals(ScaleLibrary.seeded().items.drop(1), saved.items.drop(1))
    }

    @Test
    fun saveAsAppendsACopyWithoutPresetKeyAndKeepsTheOriginal() {
        val original = ScaleLibrary.seeded()
        val saved = original.saveAs("  Night  ", custom)
        assertEquals(5, saved.items.size)
        assertEquals(NamedScale("Night", custom, null), saved.items.last())
        assertEquals(original.items[0], saved.items[0])
    }

    @Test
    fun canAddIsFalseAtTenAndSaveAsThenFails() {
        val library = full()
        assertEquals(ScaleLibrary.MAX_SCALES, library.items.size)
        assertFalse(library.canAdd)
        assertTrue(ScaleLibrary.seeded().canAdd)
        assertFailsWith<IllegalArgumentException> { library.saveAs("More", custom) }
    }

    @Test
    fun newScaleFromTheOneToSixPresetIsAnUnlinkedCopy() {
        val oneToSix = GradeScalePreset.ONE_TO_SIX.config()
        val library = ScaleLibrary.seeded().saveAs("Night", oneToSix)
        assertEquals(5, library.items.size)
        assertEquals(NamedScale("Night", oneToSix, null), library.items.last())
        assertFalse(library.canResetToDefault(4))
        assertTrue(library.canResetToDefault(0))
        val ten = full()
        assertFalse(ten.canAdd)
        assertFailsWith<IllegalArgumentException> { ten.saveAs("More", oneToSix) }
    }

    @Test
    fun canDeleteIsFalseWithOneItem() {
        assertTrue(ScaleLibrary.seeded().canDelete)
        assertFalse(ScaleLibrary(listOf(ScaleLibrary.seeded().items[0])).canDelete)
    }

    @Test
    fun deleteRemovesTheItem() {
        val deleted = ScaleLibrary.seeded().delete(1)
        assertEquals(listOf("1 to 6", "1 to 9", "9 to 1"), deleted.items.map { it.name })
    }

    @Test
    fun deleteFailsWithOneItem() {
        val single = ScaleLibrary(listOf(ScaleLibrary.seeded().items[0]))
        assertFailsWith<IllegalArgumentException> { single.delete(0) }
    }

    @Test
    fun indexAfterDeleteSelectsTheNeighbour() {
        val library = ScaleLibrary.seeded()
        assertEquals(2, library.indexAfterDelete(3))
        assertEquals(0, library.indexAfterDelete(0))
        assertEquals(1, library.indexAfterDelete(1))
    }

    @Test
    fun deleteKeepingSelectionOfTheSelectedScaleSelectsTheNeighbour() {
        val library = ScaleLibrary.seeded()
        val (after, selected) = library.deleteKeepingSelection(1, 1)
        assertEquals(listOf("1 to 6", "1 to 9", "9 to 1"), after.items.map { it.name })
        assertEquals(1, selected)
    }

    @Test
    fun deleteKeepingSelectionOfTheLastSelectedScaleSelectsTheNewLast() {
        val (after, selected) = ScaleLibrary.seeded().deleteKeepingSelection(3, 3)
        assertEquals(3, after.items.size)
        assertEquals(2, selected)
    }

    @Test
    fun deleteKeepingSelectionBeforeTheSelectedShiftsItDown() {
        val library = ScaleLibrary.seeded()
        val (after, selected) = library.deleteKeepingSelection(0, 2)
        assertEquals(listOf("6 to 1", "1 to 9", "9 to 1"), after.items.map { it.name })
        assertEquals(1, selected)
        assertEquals(library.items[2], after.items[selected])
    }

    @Test
    fun deleteKeepingSelectionAfterTheSelectedLeavesIt() {
        val library = ScaleLibrary.seeded()
        val (after, selected) = library.deleteKeepingSelection(3, 1)
        assertEquals(3, after.items.size)
        assertEquals(1, selected)
    }

    @Test
    fun indexOfConfigFindsTheFirstMatchAndNullWhenDeleted() {
        val library = ScaleLibrary.initial(custom, "Custom")
        assertEquals(1, library.indexOfConfig(GradeScalePreset.SIX_TO_ONE.config()))
        assertEquals(4, library.indexOfConfig(custom))
        assertNull(library.delete(4).indexOfConfig(custom))
    }

    @Test
    fun canResetToDefaultOnlyForPresetItems() {
        val library = ScaleLibrary.initial(custom, "Custom").saveAs("Night", custom)
        assertTrue(library.canResetToDefault(0))
        assertFalse(library.canResetToDefault(4))
        assertFalse(library.canResetToDefault(5))
    }

    @Test
    fun nameErrorRules() {
        val library = ScaleLibrary.seeded().saveAs("Night", custom)
        assertEquals(FieldMessage.EnterName(12), library.nameError(""))
        assertEquals(FieldMessage.EnterName(12), library.nameError("   "))
        assertNull(library.nameError("a".repeat(12)))
        assertEquals(FieldMessage.AtMostChars(12), library.nameError("a".repeat(13)))
        assertEquals(FieldMessage.AlreadyUsed, library.nameError(" night "))
        assertEquals(FieldMessage.AlreadyUsed, library.nameError("1 TO 6"))
        assertEquals(FieldMessage.AlreadyUsed, library.delete(0).nameError("1 TO 6"))
        assertEquals(FieldMessage.AlreadyUsed, library.nameError("ОТ 1 ДО 6", setOf("от 1 до 6")))
        assertNull(ScaleLibrary.seeded().nameError("Night"))
    }
}
