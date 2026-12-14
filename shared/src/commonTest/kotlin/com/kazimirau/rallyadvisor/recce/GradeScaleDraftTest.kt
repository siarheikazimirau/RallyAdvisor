package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GradeScaleDraftTest {
    private val six = GradeScaleDraft.from(GradeScalePreset.ONE_TO_SIX)

    private fun row(label: String, bound: String) = GradeRowDraft(label, bound)

    private fun draftOf(deadZone: String, labels: List<String>, bounds: List<String>, hysteresis: String) =
        GradeScaleDraft(deadZone, labels.mapIndexed { i, l -> row(l, bounds.getOrElse(i) { "" }) }, hysteresis)

    @Test
    fun everyPresetDraftIsValidAndBuildsThePreset() {
        for (preset in GradeScalePreset.entries) {
            val v = GradeScaleDraft.from(preset).validate()
            assertTrue(v.isValid, preset.title)
            assertEquals(preset.config(), v.config, preset.title)
            assertNull(v.deadZoneError)
            assertNull(v.hysteresisError)
            assertNull(v.formError)
            assertTrue(v.labelErrors.all { it == null } && v.boundErrors.all { it == null }, preset.title)
        }
    }

    @Test
    fun aDraftShowsTheRowsMildestFirstWithAnEmptyLastBound() {
        assertEquals("10", six.deadZone)
        assertEquals("4", six.hysteresis)
        assertEquals(listOf("6", "5", "4", "3", "2", "1"), six.rows.map { it.label })
        assertEquals(listOf("20", "33", "55", "90", "140", ""), six.rows.map { it.bound })
    }

    @Test
    fun theDefaultsDraftIsTheOneToSixPreset() {
        assertEquals(six, GradeScaleDraft.defaults)
        assertEquals(GradeConfig(), GradeScaleDraft.defaults.validate().config)
    }

    @Test
    fun aValidEditBuildsTheEditedConfigWithDefaultTimings() {
        val v = six.withDeadZone("12").withLabel(0, "FLAT").withBound(0, "25").withHysteresis("3").validate()
        assertTrue(v.isValid)
        assertEquals(
            gradeConfigFromWholeDegrees(12, listOf(25, 33, 55, 90, 140), 3, listOf("FLAT", "5", "4", "3", "2", "1")),
            v.config,
        )
        assertEquals(1000L, v.config!!.peakResetMs)
        assertEquals(500L, v.config!!.staleAfterMs)
    }

    @Test
    fun labelsAreTrimmedBeforeTheConfigIsBuilt() {
        val v = six.withLabel(0, " H ").validate()
        assertTrue(v.isValid)
        assertEquals("H", v.config!!.labels[0])
    }

    @Test
    fun anEmptyOrBlankLabelIsRejectedAtItsOwnRow() {
        for (index in six.rows.indices) {
            for (text in listOf("", "   ")) {
                val v = six.withLabel(index, text).validate()
                assertFalse(v.isValid, "row $index '$text'")
                assertEquals(
                    listOf(index),
                    v.labelErrors.withIndex().filter { it.value != null }.map { it.index },
                    "only row $index should have a label error",
                )
            }
        }
    }

    @Test
    fun fourCharactersAreAcceptedAndFiveAreRejected() {
        assertTrue(six.withLabel(0, "WWWW").validate().isValid)
        val v = six.withLabel(0, "WWWWW").validate()
        assertFalse(v.isValid)
        assertEquals(FieldMessage.AtMostChars(4), v.labelErrors[0])
    }

    @Test
    fun duplicateLabelsIgnoringCaseAreRejectedOnTheLaterRow() {
        val v = six.withLabel(0, "a").withLabel(5, "A").validate()
        assertFalse(v.isValid)
        assertNull(v.labelErrors[0])
        assertEquals(FieldMessage.AlreadyUsed, v.labelErrors[5])
    }

    @Test
    fun numberErrorsAreReportedAtTheirOwnField() {
        val emptyDeadZone = six.withDeadZone("").validate()
        assertEquals(FieldMessage.EnterWholeNumber, emptyDeadZone.deadZoneError)
        assertTrue(emptyDeadZone.boundErrors.all { it == null } && emptyDeadZone.hysteresisError == null)

        val decimal = six.withBound(2, "12.5").validate()
        assertEquals(FieldMessage.DigitsOnly, decimal.boundErrors[2])
        assertNull(decimal.deadZoneError)

        val tooLong = six.withHysteresis("10000").validate()
        assertEquals(FieldMessage.AtMostDigits(4), tooLong.hysteresisError)
        assertFalse(tooLong.isValid)
    }

    @Test
    fun theLastRowsBoundIsIgnored() {
        val v = six.withBound(5, "abc").validate()
        assertTrue(v.isValid)
        assertNull(v.boundErrors[5])
        assertEquals(GradeScalePreset.ONE_TO_SIX.config(), v.config)
    }

    @Test
    fun boundsThatDoNotIncreaseNameThePreviousGrade() {
        val v = six.withBound(1, "20").validate()   // bounds 20, 20, 55, ...
        assertFalse(v.isValid)
        assertEquals(FieldMessage.MustExceedGrade("6", 20), v.boundErrors[1])
        assertNull(v.boundErrors[2])   // 55 is larger than 20: fine
    }

    @Test
    fun aFirstBoundAtOrBelowTheGradeNothingAngleIsReportedOnTheFirstBound() {
        val v = six.withDeadZone("20").validate()   // the first bound is 20 too
        assertFalse(v.isValid)
        assertEquals(FieldMessage.MustExceedNothing(20), v.boundErrors[0])
    }

    @Test
    fun hysteresisMustBeBelowWhereGradeNothingEnds() {
        val v = six.withDeadZone("4").validate()   // hysteresis stays 4
        assertFalse(v.isValid)
        assertEquals(FieldMessage.HysteresisBelowNothing(4), v.hysteresisError)
        assertNotNull(six.withDeadZone("0").withHysteresis("0").validate().hysteresisError)
    }

    @Test
    fun hysteresisIsLimitedToLessThanHalfTheSmallestGap() {
        val base = draftOf("50", listOf("a", "b", "c", "d", "e", "f"), listOf("60", "70", "80", "90", "100"), "4")
        assertTrue(base.validate().isValid)   // 8 < 10
        val v = base.withHysteresis("5").validate()   // 10 < 10 is false
        assertFalse(v.isValid)
        assertEquals(FieldMessage.HysteresisTooLarge(smallestGap = 10, max = 4), v.hysteresisError)
    }

    @Test
    fun gradeNameIsTheLabelOrThePositionWhileTheLabelIsEmpty() {
        assertEquals("6", six.gradeName(0))
        assertEquals("3", six.withLabel(2, "  ").gradeName(2))
    }

    @Test
    fun addGradeAppendsASharpestRowAndSuggestsABoundForTheOldLastRow() {
        val added = six.addGrade()
        assertEquals(7, added.rows.size)
        assertEquals("210", added.rows[5].bound)   // 1.5 times 140
        assertEquals(GradeRowDraft("", ""), added.rows[6])
        val v = added.validate()
        assertFalse(v.isValid)   // the new label is still empty
        assertNotNull(v.labelErrors[6])
        assertNull(v.boundErrors[5])

        val named = added.withLabel(6, "X").validate()
        assertTrue(named.isValid)
        assertEquals(7, named.config!!.labels.size)
        assertEquals(210f, named.config!!.gradeUpperBoundsDeg.last())
    }

    @Test
    fun addGradeStopsAtTwelveGrades() {
        val twelve = GradeScaleDraft(
            deadZone = "20",
            rows = (0 until 12).map { row("G$it", if (it < 11) (30 + 10 * it).toString() else "") },
            hysteresis = "4",
        )
        assertTrue(twelve.validate().isValid)
        assertFalse(twelve.canAdd)
        assertEquals(twelve, twelve.addGrade())
        assertTrue(six.canAdd)
    }

    @Test
    fun insertGradeAfterPutsAnEmptyRowBelowTheTappedRowWithABoundHalfwayToTheNextOne() {
        val inserted = six.insertGradeAfter(1)
        assertEquals(listOf("6", "5", "", "4", "3", "2", "1"), inserted.rows.map { it.label })
        assertEquals(listOf("20", "33", "44", "55", "90", "140", ""), inserted.rows.map { it.bound })   // 44 = (33 + 55) / 2
        assertNull(inserted.validate().boundErrors[2])
        assertTrue(inserted.withLabel(2, "X").validate().isValid)
    }

    @Test
    fun insertGradeBeforeTheSharpestRowSuggestsABoundFromTheTappedRow() {
        val inserted = six.insertGradeAfter(4)
        assertEquals(listOf("6", "5", "4", "3", "2", "", "1"), inserted.rows.map { it.label })
        assertEquals(listOf("20", "33", "55", "90", "140", "210", ""), inserted.rows.map { it.bound })   // 1.5 times 140
    }

    @Test
    fun insertGradeAfterTheSharpestRowAppendsLikeAddGrade() {
        assertEquals(six.addGrade(), six.insertGradeAfter(5))
    }

    @Test
    fun insertGradeLeavesTheBoundEmptyWhenThereIsNoRoomOrNoNumberToStartFrom() {
        val tight = draftOf("10", listOf("A", "B", "C"), listOf("20", "21"), "4")
        assertEquals("", tight.insertGradeAfter(0).rows[1].bound)
        val typing = draftOf("10", listOf("A", "B", "C"), listOf("2x", "50"), "4")
        assertEquals("", typing.insertGradeAfter(0).rows[1].bound)
    }

    @Test
    fun insertGradeIgnoresABadIndexAndStopsAtTwelveGrades() {
        assertEquals(six, six.insertGradeAfter(-1))
        assertEquals(six, six.insertGradeAfter(6))
        val twelve = GradeScaleDraft(
            deadZone = "20",
            rows = (0 until 12).map { row("G$it", if (it < 11) (30 + 10 * it).toString() else "") },
            hysteresis = "4",
        )
        assertEquals(twelve, twelve.insertGradeAfter(3))
    }

    @Test
    fun insertGradeBeforeTheMildestRowAddsAMildestRowWithABoundBetweenTheDeadZoneAndTheOldFirstBound() {
        val inserted = six.insertGradeBefore(0)
        assertEquals(listOf("", "6", "5", "4", "3", "2", "1"), inserted.rows.map { it.label })
        assertEquals(listOf("15", "20", "33", "55", "90", "140", ""), inserted.rows.map { it.bound })   // 15 = (10 + 20) / 2
        assertNull(inserted.validate().boundErrors[0])
        // The new 10..15 gap is 5 wide, too narrow for hysteresis 4 (twice it must stay below the smallest gap).
        val named = inserted.withLabel(0, "7").validate()
        assertEquals(FieldMessage.HysteresisTooLarge(5, 2), named.hysteresisError)
        assertTrue(inserted.withLabel(0, "7").copy(hysteresis = "2").validate().isValid)
    }

    @Test
    fun insertGradeBeforeAnyOtherRowPutsTheNewRowRightAboveIt() {
        assertEquals(six.insertGradeAfter(1), six.insertGradeBefore(2))
        val aboveSharpest = six.insertGradeBefore(5)
        assertEquals(listOf("6", "5", "4", "3", "2", "", "1"), aboveSharpest.rows.map { it.label })
        assertEquals(listOf("20", "33", "55", "90", "140", "210", ""), aboveSharpest.rows.map { it.bound })
    }

    @Test
    fun insertGradeBeforeLeavesTheBoundEmptyWhenThereIsNoRoomAboveTheDeadZone() {
        val tight = draftOf("10", listOf("A", "B", "C"), listOf("11", "50"), "4")
        assertEquals("", tight.insertGradeBefore(0).rows[0].bound)
    }

    @Test
    fun insertGradeBeforeIgnoresABadIndexAndStopsAtTwelveGrades() {
        assertEquals(six, six.insertGradeBefore(-1))
        assertEquals(six, six.insertGradeBefore(6))
        val twelve = GradeScaleDraft(
            deadZone = "20",
            rows = (0 until 12).map { row("G$it", if (it < 11) (30 + 10 * it).toString() else "") },
            hysteresis = "4",
        )
        assertEquals(twelve, twelve.insertGradeBefore(0))
    }

    @Test
    fun previewSegmentsListEachGradeFromTheDeadZoneUpAndEndTheSharpestAtOnePointFiveTimesItsStart() {
        assertEquals(
            listOf(
                PreviewSegment("6", 10, 20),
                PreviewSegment("5", 20, 33),
                PreviewSegment("4", 33, 55),
                PreviewSegment("3", 55, 90),
                PreviewSegment("2", 90, 140),
                PreviewSegment("1", 140, 210),
            ),
            six.previewSegments(),
        )
    }

    @Test
    fun previewSegmentsNameAnUnlabelledGradeByItsPositionAndNeedAtLeastOneDegreeForTheSharpest() {
        assertEquals("1", six.withLabel(0, " ").previewSegments()!!.first().label)
        val tiny = draftOf("0", listOf("A", "B"), listOf("1"), "0")
        assertEquals(listOf(PreviewSegment("A", 0, 1), PreviewSegment("B", 1, 2)), tiny.previewSegments())
    }

    @Test
    fun previewSegmentsFollowEveryEditOfALabelOrAnAngle() {
        assertEquals("X", six.withLabel(0, "X").previewSegments()!![0].label)
        assertEquals("3", six.withLabel(2, "").previewSegments()!![2].label)   // an empty label shows the position
        val moved = six.withBound(0, "25").previewSegments()!!
        assertEquals(PreviewSegment("6", 10, 25), moved[0])
        assertEquals(PreviewSegment("5", 25, 33), moved[1])
        assertEquals(12, six.withDeadZone("12").previewSegments()!![0].fromDeg)
        assertEquals(PreviewSegment("1", 150, 225), six.withBound(4, "150").previewSegments()!!.last())
    }

    @Test
    fun previewSegmentsAreNullUnlessTheAnglesAreWholeNumbersThatStrictlyIncrease() {
        assertNull(six.withBound(1, "").previewSegments())
        assertNull(six.withBound(1, "2x").previewSegments())
        assertNull(six.withBound(1, "20").previewSegments())      // not above the previous bound
        assertNull(six.withDeadZone("20").previewSegments())      // not below the first bound
        assertNull(six.withDeadZone("").previewSegments())
        assertNotNull(six.withHysteresis("").previewSegments())   // hysteresis does not matter for drawing
    }

    @Test
    fun deleteGradeRemovesARowAndStopsAtTwoGrades() {
        val fewer = six.deleteGrade(2)
        assertEquals(listOf("6", "5", "3", "2", "1"), fewer.rows.map { it.label })
        assertEquals(listOf("20", "33", "90", "140", ""), fewer.rows.map { it.bound })
        assertEquals(six, six.deleteGrade(99))   // no such row

        val two = GradeScaleDraft("10", listOf(row("OK", "50"), row("SLOW", "")), "4")
        assertTrue(two.validate().isValid)
        assertFalse(two.canDelete)
        assertEquals(two, two.deleteGrade(0))
        assertTrue(six.canDelete)
    }

    @Test
    fun deletingTheSharpestRowClearsTheNewLastBound() {
        val fewer = six.deleteGrade(5)
        assertEquals(5, fewer.rows.size)
        assertEquals("2", fewer.rows.last().label)
        assertEquals("", fewer.rows.last().bound)   // was "140"
        assertTrue(fewer.validate().isValid)
    }

    @Test
    fun thePickerShowsAPresetNameOnlyWhileTheFormMatchesItExactly() {
        for (preset in GradeScalePreset.entries) {
            assertEquals(preset, GradeScaleDraft.from(preset).selectedPreset(), preset.title)
        }
        assertNull(six.withLabel(0, "X").selectedPreset())                 // edited: Custom
        assertEquals(GradeScalePreset.ONE_TO_SIX, six.withLabel(0, "X").withLabel(0, "6").selectedPreset())   // edited back
        assertNull(six.withDeadZone("").selectedPreset())                  // invalid: Custom
        assertNull(six.withHysteresis("3").selectedPreset())               // another hysteresis: Custom
        assertNull(six.addGrade().selectedPreset())                        // another size: Custom
        assertEquals(GradeScalePreset.ONE_TO_SIX, six.withLabel(0, "  6 ").selectedPreset())   // trimmed first
    }

    private val three = listOf("A", "B", "C")

    @Test
    fun angleOfSevenTwentyIsAccepted() {
        val v = draftOf("10", three, listOf("100", "720"), "4").validate()
        assertTrue(v.boundErrors.all { it == null })
        assertNull(v.deadZoneError)
        assertNull(v.hysteresisError)
        assertTrue(v.isValid)
        assertNull(draftOf("720", listOf("A", "B"), listOf("721"), "4").validate().deadZoneError)
    }

    @Test
    fun angleOfSevenTwentyOneIsRejected() {
        val bound = draftOf("10", three, listOf("100", "721"), "4").validate()
        assertEquals(FieldMessage.AtMostAngle(720), bound.boundErrors[1])
        assertNull(bound.boundErrors[0])
        assertFalse(bound.isValid)

        val deadZone = six.withDeadZone("721").validate()
        assertEquals(FieldMessage.AtMostAngle(720), deadZone.deadZoneError)
        assertFalse(deadZone.isValid)
    }

    @Test
    fun hugeNumbersAreRejectedWithoutOverflow() {
        for (huge in listOf("99999", "99999999999")) {
            val bound = six.withBound(2, huge).validate()
            assertEquals(FieldMessage.AtMostAngle(720), bound.boundErrors[2], huge)
            val deadZone = six.withDeadZone(huge).validate()
            assertEquals(FieldMessage.AtMostAngle(720), deadZone.deadZoneError, huge)
        }
    }

    @Test
    fun hysteresisKeepsItsFourDigitRule() {
        assertEquals(FieldMessage.AtMostDigits(4), six.withHysteresis("10000").validate().hysteresisError)
        // 721 is not an angle-rule problem; it only fails the existing "below nothing" rule.
        assertEquals(FieldMessage.HysteresisBelowNothing(10), six.withHysteresis("721").validate().hysteresisError)
    }

    @Test
    fun suggestedBoundIsCappedAtSevenTwenty() {
        val draft = draftOf("10", three, listOf("300", "600"), "4")
        assertEquals("720", draft.addGrade().rows[2].bound)   // 1.5 times 600 would be 900
        assertEquals("720", draft.insertGradeAfter(1).rows[2].bound)
    }

    @Test
    fun savedScaleAboveSevenTwentyStillPreviews() {
        val saved = gradeConfigFromWholeDegrees(10, listOf(100, 800), 4, three)!!
        val draft = GradeScaleDraft.from(saved)
        assertEquals(FieldMessage.AtMostAngle(720), draft.validate().boundErrors[1])
        assertNotNull(draft.previewSegments())
    }

    @Test
    fun theDraftVerdictAlwaysMatchesGradeConfig() {
        val labelSets = listOf(
            listOf("a", "b"),
            listOf("a", "B"),
            listOf("a", "a"),
            listOf("", "b"),
            listOf("abcde", "b"),
            listOf(" a ", "b c"),
            listOf("6", "5", "4"),
            listOf("6", "5", "4", "3", "2", "1"),
            listOf("x", "X", "4", "3", "2", "1"),
        )
        val boundSets = listOf(
            listOf(40),
            listOf(10),
            listOf(30, 60),
            listOf(30, 30),
            listOf(20, 33, 55, 90, 140),
            listOf(20, 33, 55, 90, 90),
            listOf(60, 70, 80, 90, 100),
            listOf(720),
            listOf(100, 720),
        )
        val deadZones = listOf(0, 5, 10, 50, 720)
        val hysteresisValues = listOf(0, 1, 4, 5, 10, 20)
        var valid = 0
        var invalid = 0
        for (labels in labelSets) for (bounds in boundSets) {
            if (bounds.size != labels.size - 1) continue
            for (dz in deadZones) for (h in hysteresisValues) {
                val draft = draftOf(dz.toString(), labels, bounds.map { it.toString() }, h.toString())
                val expected = gradeConfigFromWholeDegrees(dz, bounds, h, labels.map { it.trim() })
                val actual = draft.validate()
                val where = "dead zone $dz, labels $labels, bounds $bounds, hysteresis $h"
                assertEquals(expected != null, actual.isValid, where)
                assertEquals(expected, actual.config, where)
                if (expected != null) valid++ else invalid++
            }
        }
        assertTrue(valid > 10 && invalid > 10, "the grid should cover both outcomes (valid=$valid, invalid=$invalid)")
    }
}
