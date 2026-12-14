package com.kazimirau.rallyadvisor.liaison

import com.kazimirau.rallyadvisor.recce.FakeClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LiaisonModelTest {
    private val storage = FakeLiaisonStorage()
    private val wall = FakeWallClock(now = time(14, 32, 8))
    private val mono = FakeClock()

    private fun model(snapshot: LiaisonSnapshot? = null): LiaisonModel {
        storage.snapshot = snapshot
        return LiaisonModel(storage, wall, mono)
    }

    private fun LiaisonModel.drive(steps: Int, from: Int = 0) {
        for (i in from..from + steps) onFix(testFix(i))
    }

    @Test
    fun startsFromTheSavedValues() {
        val m = model(LiaisonSnapshot(12_345 * 10_000L, 500 * 10_000L, time(15, 0, 0)))
        assertEquals(12_345, m.state.value.odometer1.hundredths)
        assertEquals(500, m.state.value.odometer2.hundredths)
        assertEquals(time(15, 0, 0), m.state.value.arrivalMillis)
    }

    @Test
    fun savedValuesOutOfRangeStartFromZero() {
        val m = model(LiaisonSnapshot(-5L, Odometer.WRAP_MM + 1, null))
        assertEquals(Odometer(), m.state.value.odometer1)
        assertEquals(Odometer(), m.state.value.odometer2)
    }

    @Test
    fun fixesAdvanceBothOdometersEqually() {
        val m = model()
        m.drive(steps = 10)   // 10 steps of about 11.12 m
        assertEquals(11, m.state.value.odometer1.hundredths)
        assertEquals(m.state.value.odometer1, m.state.value.odometer2)
    }

    @Test
    fun tapResetsOdometerOneOnly() {
        val m = model(LiaisonSnapshot(500 * 10_000L, 700 * 10_000L, null))
        m.tapReset()
        assertEquals(0, m.state.value.odometer1.hundredths)
        assertEquals(700, m.state.value.odometer2.hundredths)
        assertEquals(0L, storage.snapshot!!.odometer1Mm)
    }

    @Test
    fun aTapWhileAnEditorIsOpenDoesNothing() {
        val m = model(LiaisonSnapshot(500 * 10_000L, 0L, null))
        m.openOdometerEditor(EditorTarget.Odometer1)
        m.tapReset()
        assertEquals(500, m.state.value.odometer1.hundredths)
    }

    @Test
    fun applyReplacesTheValueAndCountingContinuesFromIt() {
        val m = model(LiaisonSnapshot(12_345 * 10_000L, 999 * 10_000L, null))
        m.openOdometerEditor(EditorTarget.Odometer1)
        m.editorUp(0)   // 123.45 -> 223.45
        m.applyEditor()
        assertNull(m.state.value.editor)
        assertEquals(22_345, m.state.value.odometer1.hundredths)
        assertEquals(999, m.state.value.odometer2.hundredths)
        m.drive(steps = 10)
        assertEquals(22_345 + 11, m.state.value.odometer1.hundredths)
    }

    @Test
    fun resetInAnOdometerEditorZeroesItAtOnceClosesTheEditorAndSaves() {
        val m = model(LiaisonSnapshot(12_345 * 10_000L, 777 * 10_000L, null))
        m.openOdometerEditor(EditorTarget.Odometer1)
        m.editorUp(4)   // an unapplied change is discarded by the reset
        m.editorReset()
        assertNull(m.state.value.editor)
        assertEquals(0, m.state.value.odometer1.hundredths)
        assertEquals(777, m.state.value.odometer2.hundredths)
        assertEquals(0L, storage.snapshot!!.odometer1Mm)
        assertEquals(777 * 10_000L, storage.snapshot!!.odometer2Mm)
    }

    @Test
    fun resetInTheSecondOdometerEditorLeavesTheFirstAlone() {
        val m = model(LiaisonSnapshot(12_345 * 10_000L, 777 * 10_000L, null))
        m.openOdometerEditor(EditorTarget.Odometer2)
        m.editorReset()
        assertNull(m.state.value.editor)
        assertEquals(12_345, m.state.value.odometer1.hundredths)
        assertEquals(0, m.state.value.odometer2.hundredths)
        assertEquals(12_345 * 10_000L, storage.snapshot!!.odometer1Mm)
        assertEquals(0L, storage.snapshot!!.odometer2Mm)
    }

    @Test
    fun closingTheEditorDiscardsTheChanges() {
        val m = model(LiaisonSnapshot(12_345 * 10_000L, 0L, null))
        m.openOdometerEditor(EditorTarget.Odometer1)
        m.editorUp(4)
        m.closeEditor()
        assertNull(m.state.value.editor)
        assertEquals(12_345, m.state.value.odometer1.hundredths)
    }

    @Test
    fun onlyOneEditorIsOpenAtATime() {
        val m = model()
        m.openOdometerEditor(EditorTarget.Odometer1)
        m.openOdometerEditor(EditorTarget.Odometer2)
        assertEquals(EditorTarget.Odometer2, m.state.value.editor!!.target)
    }

    @Test
    fun theArrivalEditorStartsFromTheCurrentTimeWithSecondsAtZero() {
        val m = model()
        m.openArrivalEditor()
        assertEquals(listOf(1, 4, 3, 2, 0, 0), m.state.value.editor!!.editor.digits)
    }

    @Test
    fun applyingAnArrivalLaterTodayKeepsTheDay() {
        val m = model()
        m.openArrivalEditor()
        m.editorUp(1)   // 14:32:00 -> 15:32:00
        m.applyEditor()
        assertEquals(time(15, 32, 0), m.state.value.arrivalMillis)
        assertEquals(3592L, ArrivalTime.remainingSeconds(m.state.value.arrivalMillis!!, wall.now))
        assertEquals(time(15, 32, 0), storage.snapshot!!.arrivalMillis)
    }

    @Test
    fun applyingAnEarlierTimeMeansTomorrow() {
        val m = model()
        m.openArrivalEditor()
        m.editorDown(1)   // 14:32:00 -> 13:32:00, already past
        m.applyEditor()
        assertEquals(82_792L, ArrivalTime.remainingSeconds(m.state.value.arrivalMillis!!, wall.now))   // 13:32:00 tomorrow - 14:32:08
    }

    @Test
    fun resetInTheArrivalEditorClearsTheArrivalAndClosesTheEditor() {
        val m = model(LiaisonSnapshot(0L, 0L, time(15, 0, 0)))
        m.openArrivalEditor()
        assertEquals(listOf(1, 5, 0, 0, 0, 0), m.state.value.editor!!.editor.digits)
        m.editorReset()
        assertNull(m.state.value.arrivalMillis)
        assertNull(m.state.value.editor)
        assertNull(storage.snapshot!!.arrivalMillis)
    }

    @Test
    fun savesAtMostEveryFiveSecondsWhileMoving() {
        val m = model()
        for (i in 0..4) m.onFix(testFix(i))   // fix times 0 s .. 4 s
        assertEquals(0, storage.saves)
        m.onFix(testFix(5))
        assertEquals(1, storage.saves)
        m.onFix(testFix(6))
        assertEquals(1, storage.saves)
        m.flush()
        assertEquals(2, storage.saves)
    }

    @Test
    fun stationaryFixesSaveThePendingDistanceOnceFiveSecondsOfFixTimeHavePassed() {
        val m = model()
        for (i in 0..5) m.onFix(testFix(i))   // moving; the save at 5 s is the first
        assertEquals(1, storage.saves)
        m.onFix(testFix(6))   // 1 s after the save, still moving: pending distance
        val stopped = testFix(6)
        for (t in 7..9) m.onFix(stopped.copy(timeMs = t * 1000L))   // car stopped: adds 0 mm, 4 s after the save
        assertEquals(1, storage.saves)
        m.onFix(stopped.copy(timeMs = 10_000L))   // 5 s after the last save
        assertEquals(2, storage.saves)
        assertEquals(m.state.value.odometer1.mm, storage.snapshot!!.odometer1Mm)
        for (t in 11..30) m.onFix(stopped.copy(timeMs = t * 1000L))   // nothing pending any more
        assertEquals(2, storage.saves)
    }

    @Test
    fun theSaveThrottleFollowsFixTimeNotTheInjectedClock() {
        val m = model()   // mono stays at 0 the whole time
        for (i in 0..4) m.onFix(testFix(i))
        assertEquals(0, storage.saves)
        m.onFix(testFix(5))
        assertEquals(1, storage.saves)
        assertEquals(0L, mono.now)
    }

    @Test
    fun nothingIsSavedWhenNothingWasCounted() {
        val m = model()
        val still = testFix(0)
        for (t in 0..20) m.onFix(still.copy(timeMs = t * 1000L))
        assertEquals(0, storage.saves)
    }

    @Test
    fun theFirstFixAfterTrackingRestartsAddsNothing() {
        val m = model()
        m.setTracking(true)
        m.drive(steps = 3)
        val before = m.state.value.odometer1
        m.setTracking(false)
        m.setTracking(true)
        m.onFix(testFix(4))   // next to fix 3, but the reference was forgotten, so no step is counted
        assertEquals(before, m.state.value.odometer1)
    }

    @Test
    fun aFixAfterALongGapAddsNothing() {
        val m = model()
        m.onFix(testFix(0))
        m.onFix(testFix(30, lat = 0.003, timeMs = 30_000))
        assertEquals(0, m.state.value.odometer1.hundredths)
    }

    @Test
    fun stopByUserIsRememberedUntilCleared() {
        val m = model()
        m.setTracking(true)
        m.stopByUser()
        assertTrue(m.state.value.stoppedByUser)
        assertEquals(false, m.state.value.tracking)
        m.clearUserStop()
        assertEquals(false, m.state.value.stoppedByUser)
    }

    @Test
    fun aSnapshotMarkedStoppedLoadsAsStopped() {
        val m = model(LiaisonSnapshot(0L, 0L, null, stoppedByUser = true))
        assertTrue(m.state.value.stoppedByUser)
    }

    @Test
    fun stopByUserAndClearUserStopArePersisted() {
        val m = model(LiaisonSnapshot(10_000L, 20_000L, null))
        m.stopByUser()
        assertTrue(storage.snapshot!!.stoppedByUser)
        assertEquals(10_000L, storage.snapshot!!.odometer1Mm)
        m.clearUserStop()
        assertEquals(false, storage.snapshot!!.stoppedByUser)
    }

    @Test
    fun clearUserStopWhenNotSetDoesNotSave() {
        val m = model()
        m.clearUserStop()
        assertEquals(0, storage.saves)
    }

    @Test
    fun everySaveWritesTheCurrentStoppedFlag() {
        val m = model(LiaisonSnapshot(0L, 0L, null, stoppedByUser = true))
        m.tapReset()
        assertTrue(storage.snapshot!!.stoppedByUser)
    }

    @Test
    fun theGpsIndicatorUsesTheTwentyFiveMetreLimit() {
        val m = model()
        m.setPermission(true)
        m.setTracking(true)
        mono.now = 1_000
        m.onFix(testFix(0, accuracy = 25f))
        assertEquals(GpsStatus.Good, gpsStatus(m.state.value, 1_500))
        mono.now = 2_000
        m.onFix(testFix(1, accuracy = 26f))
        assertEquals(GpsStatus.Searching, gpsStatus(m.state.value, 2_000))
    }

    @Test
    fun gpsStatusIsLocationOffWhileTrackingWithLocationSwitchedOff() {
        val m = model()
        m.setPermission(true)
        m.setLocationEnabled(false)
        assertEquals(GpsStatus.Off, gpsStatus(m.state.value, 0))   // not tracking: Off wins
        m.setTracking(true)
        assertEquals(GpsStatus.LocationOff, gpsStatus(m.state.value, 0))
        m.setLocationEnabled(true)
        assertEquals(GpsStatus.Searching, gpsStatus(m.state.value, 0))
        m.setPermission(false)
        m.setLocationEnabled(false)
        assertEquals(GpsStatus.NoPermission, gpsStatus(m.state.value, 0))   // no permission wins
    }

    @Test
    fun gpsStatusFollowsPermissionTrackingAndFixAge() {
        val m = model()
        assertEquals(GpsStatus.NoPermission, gpsStatus(m.state.value, 0))
        m.setPermission(true)
        assertEquals(GpsStatus.Off, gpsStatus(m.state.value, 0))
        m.setTracking(true)
        assertEquals(GpsStatus.Searching, gpsStatus(m.state.value, 0))
        mono.now = 1_000
        m.onFix(testFix(0))
        assertEquals(GpsStatus.Good, gpsStatus(m.state.value, 3_000))
        assertEquals(GpsStatus.Searching, gpsStatus(m.state.value, 7_000))   // older than 5 s
        mono.now = 8_000
        m.onFix(testFix(1, accuracy = 40f))
        assertEquals(GpsStatus.Searching, gpsStatus(m.state.value, 8_000))   // too inaccurate
        assertNotNull(m.state.value.lastFixReceivedMs)
    }

    // --- speed ---

    @Test
    fun aFixWithASpeedSampleStoresItWithTheMonotonicReceiveTime() {
        val m = model()
        m.setTracking(true)
        mono.now = 100
        m.onFix(testFix(0))                      // first fix without a reported speed: no sample
        assertNull(m.state.value.speedMps)
        assertNull(m.state.value.speedReceivedMs)
        mono.now = 1_100
        m.onFix(testFix(1, speed = 22.1f))
        assertEquals(22.1f.toDouble(), m.state.value.speedMps)
        assertEquals(1_100L, m.state.value.speedReceivedMs)
    }

    @Test
    fun aFixWithoutASampleLeavesTheStoredSpeedAlone() {
        val m = model()
        m.setTracking(true)
        mono.now = 100
        m.onFix(testFix(5, speed = 10f))
        mono.now = 2_000
        m.onFix(testFix(6, accuracy = 40f, speed = 30f))   // dropped for accuracy
        m.onFix(testFix(4, speed = 30f))                   // out of order
        assertEquals(10.0, m.state.value.speedMps)
        assertEquals(100L, m.state.value.speedReceivedMs)
    }

    @Test
    fun theSpeedIsForgottenWhenTrackingIsSwitchedOnOrOff() {
        val m = model()
        m.setTracking(true)
        m.onFix(testFix(0, speed = 10f))
        assertEquals(10.0, m.state.value.speedMps)
        m.setTracking(false)
        assertNull(m.state.value.speedMps)
        assertNull(m.state.value.speedReceivedMs)
        m.setTracking(true)
        m.onFix(testFix(1, speed = 12f))
        assertEquals(12.0, m.state.value.speedMps)
        m.setTracking(false)
        m.setTracking(true)
        assertNull(m.state.value.speedMps)
        // the tracker was reset too: its old sample must not come back with the next fix
        m.onFix(testFix(2))
        assertNull(m.state.value.speedMps)
    }

    @Test
    fun aDuplicateTimestampFixDoesNotRefreshTheSpeedFreshness() {
        val m = model()
        m.setTracking(true)
        mono.now = 100
        m.onFix(testFix(5, speed = 10f))
        mono.now = 2_000
        m.onFix(testFix(5, speed = 10f))   // same timestamp: rejected by the tracker
        assertEquals(10.0, m.state.value.speedMps)
        assertEquals(100L, m.state.value.speedReceivedMs)
    }

    @Test
    fun anOutOfOrderFixDoesNotRefreshTheSpeedFreshness() {
        val m = model()
        m.setTracking(true)
        mono.now = 100
        m.onFix(testFix(5, speed = 10f))
        mono.now = 2_000
        m.onFix(testFix(4, speed = 30f))
        assertEquals(10.0, m.state.value.speedMps)
        assertEquals(100L, m.state.value.speedReceivedMs)
    }

    @Test
    fun anImplausibleReportedSpeedIsNotStored() {
        val m = model()
        m.setTracking(true)
        mono.now = 100
        m.onFix(testFix(0, speed = 10f))
        mono.now = 2_000
        m.onFix(testFix(1, speed = 200f))   // 720 km/h: no sample, the old one stays and goes stale
        assertEquals(10.0, m.state.value.speedMps)
        assertEquals(100L, m.state.value.speedReceivedMs)
    }

    @Test
    fun theModelExposesTheMinimumSpeedOfItsFilter() {
        assertEquals(0.5f, model().minSpeedMps)
        val custom = LiaisonModel(storage, wall, mono, DistanceTracker(GpsFilterConfig(minSpeedMps = 2f)), GpsFilterConfig(minSpeedMps = 2f))
        assertEquals(2f, custom.minSpeedMps)
    }

    @Test
    fun speedTextUsesTheGivenMinimumSpeed() {
        assertEquals("4", speedText(speedState(mps = 1.0), 1_000))                         // above the default 0.5 m/s
        assertEquals("0", speedText(speedState(mps = 1.0), 1_000, minSpeedMps = 2f))       // below 2 m/s
        assertEquals("7", speedText(speedState(mps = 2.0), 1_000, minSpeedMps = 2f))       // exactly the minimum shows
    }

    private fun speedState(mps: Double? = 22.1, receivedMs: Long? = 1_000, tracking: Boolean = true) =
        LiaisonUiState(tracking = tracking, speedMps = mps, speedReceivedMs = receivedMs)

    @Test
    fun speedTextIsDashesWhenNotTrackingOrWithoutASample() {
        assertEquals("--", speedText(speedState(tracking = false), 1_000))
        assertEquals("--", speedText(speedState(mps = null, receivedMs = null), 1_000))
        assertEquals("--", speedText(speedState(mps = null), 1_000))
        assertEquals("--", speedText(speedState(receivedMs = null), 1_000))
    }

    @Test
    fun speedTextIsWholeKilometresPerHourRounded() {
        assertEquals("80", speedText(speedState(mps = 22.1), 1_000))    // 79.56
        assertEquals("81", speedText(speedState(mps = 22.5), 1_000))    // 81.0
        assertEquals("100", speedText(speedState(mps = 27.7), 1_000))   // 99.72
        assertEquals("2", speedText(speedState(mps = 0.5), 1_000))      // exactly the minimum: 1.8 km/h
    }

    @Test
    fun speedTextIsZeroBelowTheMinimumSpeed() {
        assertEquals("0", speedText(speedState(mps = 0.49), 1_000))
        assertEquals("0", speedText(speedState(mps = 0.0), 1_000))
    }

    @Test
    fun aSpeedIsShownUpToThreeSecondsOldAndThenDashes() {
        assertEquals("80", speedText(speedState(receivedMs = 1_000), 4_000))   // exactly 3 000 ms
        assertEquals("--", speedText(speedState(receivedMs = 1_000), 4_001))
        assertEquals("80", speedText(speedState(receivedMs = 1_000), 1_000))
    }

    @Test
    fun speedTextInMiles() {
        assertEquals("50", speedText(speedState(mps = 22.5), 1_000, unit = DistanceUnit.Mi))   // 50.33 mph
        assertEquals("81", speedText(speedState(mps = 22.5), 1_000))                            // km/h unchanged
    }

    @Test
    fun speedTextInMilesKeepsTheZeroAndDashRules() {
        assertEquals("0", speedText(speedState(mps = 0.49), 1_000, unit = DistanceUnit.Mi))
        assertEquals("--", speedText(speedState(tracking = false), 1_000, unit = DistanceUnit.Mi))
        assertEquals("1", speedText(speedState(mps = 0.5), 1_000, unit = DistanceUnit.Mi))     // 1.12 mph
    }

    @Test
    fun editorOpensInMilesAndAppliesInMiles() {
        val m = model(LiaisonSnapshot(1_609_344, 0, null))
        m.openOdometerEditor(EditorTarget.Odometer1, DistanceUnit.Mi)
        assertEquals(100, m.state.value.editor!!.editor.asNumber)
        m.editorUp(4)
        m.applyEditor()
        assertEquals(1_625_438, m.state.value.odometer1.mm)   // 101 x 16 093.44 mm, rounded up
        assertEquals("1.01", m.state.value.odometer1.display(DistanceUnit.Mi))
    }

    @Test
    fun theEditorKeepsItsUnitUntilApply() {
        val m = model(LiaisonSnapshot(0, 0, null))
        m.openOdometerEditor(EditorTarget.Odometer2, DistanceUnit.Mi)
        assertEquals(DistanceUnit.Mi, m.state.value.editor!!.unit)
        m.editorUp(2)   // the digit for one mile
        m.applyEditor()
        assertEquals(1_609_344, m.state.value.odometer2.mm)
    }

    @Test
    fun editorInMilesAtTheMaximumDoesNotCrash() {
        val m = model(LiaisonSnapshot(0, 0, null))
        m.openOdometerEditor(EditorTarget.Odometer2, DistanceUnit.Mi)
        for (i in 0..4) m.editorDown(i)   // 0 down wraps to 9 in every cell: 999.99
        m.applyEditor()
        assertEquals(999_999_999, m.state.value.odometer2.mm)
    }
}
