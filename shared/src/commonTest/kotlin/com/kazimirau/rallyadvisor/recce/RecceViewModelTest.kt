@file:OptIn(ExperimentalCoroutinesApi::class)

package com.kazimirau.rallyadvisor.recce

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecceViewModelTest {
    private fun TestScope.newVm(
        source: OrientationSource,
        storage: FakeZeroStorage = FakeZeroStorage(),
        configStorage: FakeGradeConfigStorage = FakeGradeConfigStorage(LegacyConfig),
        libraryStorage: FakeScaleLibraryStorage = FakeScaleLibraryStorage(),
        migratedScaleName: String = "Custom",
        settingsStorage: FakeRecceSettingsStorage = FakeRecceSettingsStorage(),
    ) = RecceViewModel(
        source,
        ZeroReference(storage),
        configStorage,
        libraryStorage,
        migratedScaleName,
        settingsStorage,
        Clock { testScheduler.currentTime },
    )

    /** Edges 15, 30, 40, 50, 70, 100 with hysteresis 4: a 60 degree wheel is grade 3 (the defaults say grade 5). */
    private val relaxed = gradeConfigFromWholeDegrees(15, listOf(30, 40, 50, 70, 100), 4)!!

    /** Emits each sample, then lets 20 ms of virtual time pass (matches a 50 Hz Drive). */
    private suspend fun TestScope.feed(source: FakeOrientationSource, samples: List<OrientationSample>) {
        for (s in samples) {
            source.flow.emit(s)
            advanceTimeBy(20)
            runCurrent()
        }
    }

    @Test
    fun unavailableSourceGivesUnavailableStatusAndNeutralGrades() = runTest {
        val vm = newVm(FakeOrientationSource(isAvailable = false))
        backgroundScope.launch { vm.run() }
        runCurrent()
        assertEquals(SensorStatus.Unavailable, vm.state.value.status)
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
    }

    @Test
    fun firstSampleMakesTheStateLiveWithTheRightGrade() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        assertEquals(SensorStatus.Stale, vm.state.value.status)   // waiting for data

        feed(source, listOf(Drive(angleDeg = 60f).first()))

        val s = vm.state.value
        assertEquals(SensorStatus.Live, s.status)
        assertEquals(60f, s.angleDeg, 0.05f)
        assertEquals(legacyGrade(5), s.liveGrade)
        assertEquals(legacyGrade(5), s.peakGrade)
        assertFalse(s.isCalibrated)
    }

    @Test
    fun staleAfterAGapThenLiveAgain() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive(angleDeg = 60f)
        feed(source, listOf(d.first()))
        assertEquals(SensorStatus.Live, vm.state.value.status)

        advanceTimeBy(600)
        runCurrent()
        assertEquals(SensorStatus.Stale, vm.state.value.status)
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)   // held peak is cleared

        feed(source, d.hold(0.02f))
        assertEquals(SensorStatus.Live, vm.state.value.status)
        assertEquals(legacyGrade(5), vm.state.value.liveGrade)
    }

    @Test
    fun setStraightRebasesTheAngleAndSavesTheOffset() = runTest {
        val source = FakeOrientationSource()
        val storage = FakeZeroStorage()
        val vm = newVm(source, storage)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive(angleDeg = 60f)
        feed(source, listOf(d.first()))
        feed(source, d.hold(0.2f))

        vm.setStraight()

        assertEquals(0f, vm.state.value.angleDeg)
        assertTrue(vm.state.value.isCalibrated)
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(60f, storage.value!!, 0.1f)

        feed(source, d.hold(0.1f))
        assertEquals(0f, vm.state.value.angleDeg, 0.1f)
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
    }

    @Test
    fun setStraightBeforeTheFirstSampleIsIgnored() = runTest {
        val storage = FakeZeroStorage()
        val vm = newVm(FakeOrientationSource(), storage)
        backgroundScope.launch { vm.run() }
        runCurrent()

        vm.setStraight()

        assertFalse(vm.state.value.isCalibrated)
        assertNull(storage.value)
    }

    @Test
    fun peakIsHeldThroughTheReturnToStraightThenCleared() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.rotateTo(100f, 1f))
        assertEquals(legacyGrade(4), vm.state.value.liveGrade)

        feed(source, d.rotateTo(0f, 1f))
        feed(source, d.hold(0.5f))
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(legacyGrade(4), vm.state.value.peakGrade)

        feed(source, d.hold(0.7f))
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)
    }

    @Test
    fun settingsStartFromTheStorage() = runTest {
        val stored = RecceSettings(showPeak = false, peakDelayMs = 2500)
        val vm = newVm(FakeOrientationSource(), settingsStorage = FakeRecceSettingsStorage(stored))
        assertEquals(stored, vm.settings.value)
    }

    @Test
    fun updateSettingsPersistsAndPublishes() = runTest {
        val settingsStorage = FakeRecceSettingsStorage()
        val vm = newVm(FakeOrientationSource(), settingsStorage = settingsStorage)
        val s = RecceSettings(volumeKeysSetStraight = false, showAngle = false, peakDelayMs = 1500)

        vm.updateSettings(s)

        assertEquals(s, settingsStorage.value)
        assertEquals(1, settingsStorage.saveCount)
        assertEquals(s, vm.settings.value)
    }

    @Test
    fun defaultDelayBehavesLikeBefore() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        assertEquals(1000, vm.settings.value.peakDelayMs)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.rotateTo(100f, 1f))
        feed(source, d.rotateTo(0f, 1f))
        feed(source, d.hold(0.5f))
        assertEquals(legacyGrade(4), vm.state.value.peakGrade)
        feed(source, d.hold(0.7f))
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)
    }

    @Test
    fun longerDelayKeepsThePeakLonger() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source, settingsStorage = FakeRecceSettingsStorage(RecceSettings(peakDelayMs = 3000)))
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.rotateTo(100f, 1f))
        feed(source, d.rotateTo(0f, 1f))
        feed(source, d.hold(2f))
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(legacyGrade(4), vm.state.value.peakGrade)

        feed(source, d.hold(1.2f))
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)
    }

    @Test
    fun shortDelayClearsThePeakQuickly() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source, settingsStorage = FakeRecceSettingsStorage(RecceSettings(peakDelayMs = 100)))
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.rotateTo(100f, 1f))
        feed(source, d.rotateTo(0f, 1f))
        feed(source, d.hold(0.3f))
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)
    }

    @Test
    fun changingTheDelayClearsTheHeldPeakAndKeepsTheRest() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.rotateTo(100f, 1f))
        feed(source, d.rotateTo(0f, 1f))
        feed(source, d.hold(0.3f))
        assertEquals(legacyGrade(4), vm.state.value.peakGrade)
        val configBefore = vm.config.value
        val before = vm.state.value

        vm.updateSettings(vm.settings.value.copy(peakDelayMs = 2000))

        assertEquals(Grade.Neutral, vm.state.value.peakGrade)
        assertEquals(configBefore, vm.config.value)
        assertEquals(before.zeroOffsetDeg, vm.state.value.zeroOffsetDeg)
        assertEquals(before.angleDeg, vm.state.value.angleDeg)
        assertEquals(before.liveGrade, vm.state.value.liveGrade)
        assertEquals(before.status, vm.state.value.status)
        assertEquals(2000, vm.settings.value.peakDelayMs)
    }

    @Test
    fun applyConfigKeepsANonDefaultDelay() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source, settingsStorage = FakeRecceSettingsStorage(RecceSettings(peakDelayMs = 3000)))
        backgroundScope.launch { vm.run() }
        runCurrent()
        vm.applyConfig(relaxed)
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.rotateTo(100f, 1f))
        feed(source, d.rotateTo(0f, 1f))
        feed(source, d.hold(2f))
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertNotEquals(Grade.Neutral, vm.state.value.peakGrade)

        feed(source, d.hold(1.2f))
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)
    }

    @Test
    fun changedDelayAppliesAfterUpdateSettings() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        vm.updateSettings(vm.settings.value.copy(peakDelayMs = 3000))
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.rotateTo(100f, 1f))
        feed(source, d.rotateTo(0f, 1f))
        feed(source, d.hold(2f))
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(legacyGrade(4), vm.state.value.peakGrade)

        feed(source, d.hold(1.2f))
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)
    }

    @Test
    fun changingASwitchDoesNotClearTheHeldPeak() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.rotateTo(100f, 1f))
        feed(source, d.rotateTo(0f, 1f))
        feed(source, d.hold(0.3f))
        assertEquals(legacyGrade(4), vm.state.value.peakGrade)

        vm.updateSettings(vm.settings.value.copy(showAngle = false))

        assertEquals(legacyGrade(4), vm.state.value.peakGrade)
        assertFalse(vm.settings.value.showAngle)
    }

    @Test
    fun restartingRunResetsTheEstimatorButKeepsTheSavedZero() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        val first = backgroundScope.launch { vm.run() }
        runCurrent()
        feed(source, listOf(Drive(angleDeg = 60f).first()))
        vm.setStraight()
        first.cancel()
        runCurrent()

        backgroundScope.launch { vm.run() }
        runCurrent()
        assertTrue(vm.state.value.isCalibrated)
        assertEquals(SensorStatus.Stale, vm.state.value.status)

        // A fresh estimator initialises from gravity: wrap(90 - savedZero 60) = 30.
        feed(source, listOf(Drive(angleDeg = 90f).first()))
        assertEquals(SensorStatus.Live, vm.state.value.status)
        assertEquals(30f, vm.state.value.angleDeg, 0.1f)
    }

    @Test
    fun reportsTheSampleRate() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val d = Drive()
        feed(source, listOf(d.first()))
        feed(source, d.hold(1.2f))
        assertTrue(vm.state.value.sampleRateHz in 45..55, "rate was ${vm.state.value.sampleRateHz}")
    }

    @Test
    fun configStartsAsTheDefaultsWhenNothingIsStored() = runTest {
        val vm = newVm(FakeOrientationSource(), configStorage = FakeGradeConfigStorage(null))
        assertEquals(GradeConfig(), vm.config.value)
        assertEquals(GradeScalePreset.ONE_TO_SIX.config(), vm.config.value)
    }

    @Test
    fun configStartsFromTheStoredConfig() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source, configStorage = FakeGradeConfigStorage(relaxed))
        assertEquals(relaxed, vm.config.value)

        backgroundScope.launch { vm.run() }
        runCurrent()
        feed(source, listOf(Drive(angleDeg = 60f).first()))
        assertEquals(legacyGrade(3), vm.state.value.liveGrade)
    }

    @Test
    fun applyConfigChangesTheGradeOfTheNextSampleAndClearsTheGrades() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val drive = Drive(angleDeg = 60f)
        feed(source, listOf(drive.first()))
        assertEquals(legacyGrade(5), vm.state.value.liveGrade)
        assertEquals(legacyGrade(5), vm.state.value.peakGrade)
        val angleBefore = vm.state.value.angleDeg

        vm.applyConfig(relaxed)

        assertEquals(relaxed, vm.config.value)
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)
        assertEquals(angleBefore, vm.state.value.angleDeg)   // the estimator is untouched
        assertEquals(SensorStatus.Live, vm.state.value.status)

        feed(source, drive.hold(0.02f))
        assertEquals(legacyGrade(3), vm.state.value.liveGrade)
        assertEquals(legacyGrade(3), vm.state.value.peakGrade)
        assertEquals(60f, vm.state.value.angleDeg, 0.1f)
    }

    @Test
    fun applyConfigPersistsTheConfig() = runTest {
        val configStorage = FakeGradeConfigStorage()
        val vm = newVm(FakeOrientationSource(), configStorage = configStorage)

        vm.applyConfig(relaxed)

        assertEquals(relaxed, configStorage.value)
        assertEquals(1, configStorage.saveCount)
    }

    @Test
    fun applyConfigWithAnUnavailableSensorIsSafe() = runTest {
        val configStorage = FakeGradeConfigStorage()
        val vm = newVm(FakeOrientationSource(isAvailable = false), configStorage = configStorage)
        backgroundScope.launch { vm.run() }
        runCurrent()

        vm.applyConfig(relaxed)

        assertEquals(relaxed, vm.config.value)
        assertEquals(relaxed, configStorage.value)
        assertEquals(SensorStatus.Unavailable, vm.state.value.status)
    }

    @Test
    fun theAppliedConfigSurvivesARestartOfRun() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        val first = backgroundScope.launch { vm.run() }
        runCurrent()
        vm.applyConfig(relaxed)
        first.cancel()
        runCurrent()

        backgroundScope.launch { vm.run() }
        runCurrent()
        assertEquals(relaxed, vm.config.value)
        feed(source, listOf(Drive(angleDeg = 60f).first()))
        assertEquals(legacyGrade(3), vm.state.value.liveGrade)
    }

    @Test
    fun theStaleTimeoutComesFromTheCurrentConfig() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        feed(source, listOf(Drive(angleDeg = 60f).first()))
        vm.applyConfig(LegacyConfig.copy(staleAfterMs = 2000L))

        advanceTimeBy(600)   // the default timeout of 500 ms would already have fired
        runCurrent()
        assertEquals(SensorStatus.Live, vm.state.value.status)

        advanceTimeBy(1500)
        runCurrent()
        assertEquals(SensorStatus.Stale, vm.state.value.status)
    }

    @Test
    fun applyConfigDropsTheOldPeakWhenTheNewGradeIsMilder() = runTest {
        val milder = gradeConfigFromWholeDegrees(15, listOf(70, 100, 150, 240, 360), 4)!!   // 60 degrees is grade 6
        val source = FakeOrientationSource()
        val vm = newVm(source)
        backgroundScope.launch { vm.run() }
        runCurrent()
        val drive = Drive(angleDeg = 60f)
        feed(source, listOf(drive.first()))
        assertEquals(legacyGrade(5), vm.state.value.liveGrade)
        assertEquals(legacyGrade(5), vm.state.value.peakGrade)

        vm.applyConfig(milder)

        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)

        feed(source, drive.hold(0.02f))
        assertEquals(legacyGrade(6), vm.state.value.liveGrade)
        assertEquals(legacyGrade(6), vm.state.value.peakGrade)   // the old Turn(5) peak must not come back
    }

    @Test
    fun applyingAnotherScaleShowsItsLabelsAndClearsTheOldPeak() = runTest {
        val source = FakeOrientationSource()
        val vm = newVm(source)   // the 0.1.0 numbers: 60 degrees is the second grade of six, labelled "5"
        backgroundScope.launch { vm.run() }
        runCurrent()
        val drive = Drive(angleDeg = 60f)
        feed(source, listOf(drive.first()))
        assertEquals(legacyGrade(5), vm.state.value.liveGrade)

        vm.applyConfig(GradeScalePreset.SIX_TO_ONE.config())
        assertEquals(Grade.Neutral, vm.state.value.liveGrade)
        assertEquals(Grade.Neutral, vm.state.value.peakGrade)

        feed(source, drive.hold(0.02f))
        // 6 to 1: edges 10 20 33 55 90 140, hysteresis 4: 60 >= 55 + 4, so the fourth grade, labelled "4".
        assertEquals(Grade.Level(3, 6, "4"), vm.state.value.liveGrade)
        assertEquals(Grade.Level(3, 6, "4"), vm.state.value.peakGrade)
        assertEquals(60f, vm.state.value.angleDeg, 0.1f)

        vm.applyConfig(GradeScalePreset.ONE_TO_NINE.config())
        feed(source, drive.hold(0.02f))
        val live = vm.state.value.liveGrade
        // 1 to 9: edges 10 16 22 30 41 55 75 103 140, hysteresis 2: 60 >= 55 + 2 but < 75 + 2, so index 5 of 9.
        assertTrue(live is Grade.Level && live.count == 9 && live.index == 5, "was $live")
    }

    @Test
    fun libraryStartsAsFourPresetsPlusCustomWhenNothingStored() = runTest {
        val vm = newVm(FakeOrientationSource())
        assertEquals(5, vm.library.value.items.size)
        assertEquals("Custom", vm.library.value.items.last().name)
    }

    @Test
    fun libraryStartsAsFourPresetsWhenAppliedConfigIsAPreset() = runTest {
        val vm = newVm(
            FakeOrientationSource(),
            configStorage = FakeGradeConfigStorage(GradeScalePreset.ONE_TO_SIX.config()),
        )
        assertEquals(4, vm.library.value.items.size)
    }

    @Test
    fun storedLibraryWins() = runTest {
        val stored = ScaleLibrary.seeded().delete(0).delete(0)
        assertEquals(2, stored.items.size)
        val vm = newVm(FakeOrientationSource(), libraryStorage = FakeScaleLibraryStorage(stored))
        assertEquals(stored, vm.library.value)
    }

    @Test
    fun updateLibraryPersistsAndPublishesAndKeepsTheAppliedConfig() = runTest {
        val libraryStorage = FakeScaleLibraryStorage()
        val vm = newVm(FakeOrientationSource(), libraryStorage = libraryStorage)
        val configBefore = vm.config.value
        val updated = vm.library.value.delete(0)

        vm.updateLibrary(updated)

        assertEquals(updated, vm.library.value)
        assertEquals(vm.library.value, libraryStorage.value)
        assertEquals(configBefore, vm.config.value)
    }
}
