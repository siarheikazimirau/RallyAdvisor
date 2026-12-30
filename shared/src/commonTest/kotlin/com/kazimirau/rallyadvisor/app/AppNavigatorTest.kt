package com.kazimirau.rallyadvisor.app

import com.kazimirau.rallyadvisor.liaison.SlotBackground
import com.kazimirau.rallyadvisor.liaison.SlotColors
import com.kazimirau.rallyadvisor.liaison.SlotDigits
import com.kazimirau.rallyadvisor.liaison.SlotLayout
import com.kazimirau.rallyadvisor.liaison.SlotStyles
import com.kazimirau.rallyadvisor.liaison.SlotType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppNavigatorTest {
    private val storage = FakeAppSettingsStorage()
    private fun navigator() = AppNavigator(storage)

    @Test
    fun aFirstLaunchShowsTheSelectionWithNothingHighlighted() {
        assertEquals(AppScreen.Selecting(cameFrom = null), navigator().screen.value)
    }

    @Test
    fun withTheSwitchOnTheLastModeOpensDirectly() {
        storage.lastMode = AppMode.Liaison
        assertEquals(AppScreen.Running(AppMode.Liaison), navigator().screen.value)
    }

    @Test
    fun withTheSwitchOffTheSelectionShowsEvenWithALastMode() {
        storage.lastMode = AppMode.Liaison
        storage.launchInLastMode = false
        assertEquals(AppScreen.Selecting(cameFrom = null), navigator().screen.value)
    }

    @Test
    fun tappingACardRunsTheModeAtOnceAndSavesIt() {
        val n = navigator()
        n.selectMode(AppMode.Liaison)
        assertEquals(AppScreen.Running(AppMode.Liaison), n.screen.value)
        assertEquals(AppMode.Liaison, storage.lastMode)
    }

    @Test
    fun switchModeOpensTheSelectionOnTheCurrentModeAndBackReturns() {
        storage.lastMode = AppMode.Liaison
        val n = navigator()
        n.openSelection()
        assertEquals(AppScreen.Selecting(cameFrom = AppMode.Liaison), n.screen.value)
        assertTrue(n.back())
        assertEquals(AppScreen.Running(AppMode.Liaison), n.screen.value)
    }

    @Test
    fun switchingToTheOtherModeSavesIt() {
        storage.lastMode = AppMode.Liaison
        val n = navigator()
        n.openSelection()
        n.selectMode(AppMode.Recce)
        assertEquals(AppScreen.Running(AppMode.Recce), n.screen.value)
        assertEquals(AppMode.Recce, storage.lastMode)
    }

    @Test
    fun tappingTheModeThatIsAlreadyRunningReturnsToIt() {
        storage.lastMode = AppMode.Liaison
        val n = navigator()
        n.openSelection()
        n.selectMode(AppMode.Liaison)
        assertEquals(AppScreen.Running(AppMode.Liaison), n.screen.value)
        assertEquals(AppMode.Liaison, storage.lastMode)
    }

    @Test
    fun backOnTheLaunchSelectionIsNotConsumed() {
        val n = navigator()
        assertFalse(n.back())
        assertEquals(AppScreen.Selecting(cameFrom = null), n.screen.value)
    }

    @Test
    fun selectModeDoesNothingWhileRunning() {
        storage.lastMode = AppMode.Recce
        val n = navigator()
        n.selectMode(AppMode.Liaison)
        assertEquals(AppScreen.Running(AppMode.Recce), n.screen.value)
        assertEquals(AppMode.Recce, storage.lastMode)
    }

    @Test
    fun theActiveModeIsTheRunningModeOrTheOneTheSelectionCameFrom() {
        assertEquals(AppMode.Recce, AppScreen.Running(AppMode.Recce).activeMode)
        assertEquals(AppMode.Liaison, AppScreen.Selecting(cameFrom = AppMode.Liaison).activeMode)
        assertNull(AppScreen.Selecting(cameFrom = null).activeMode)
    }

    @Test
    fun theTwoSettingsAreRememberedAndDefaultToOn() {
        val n = navigator()
        assertTrue(n.launchInLastMode.value)
        assertTrue(n.keepScreenOn.value)
        n.setLaunchInLastMode(false)
        n.setKeepScreenOn(false)
        assertFalse(n.launchInLastMode.value)
        assertFalse(storage.launchInLastMode)
        assertFalse(storage.keepScreenOn)
    }

    @Test
    fun volumeKeyResetsDefaultsOnAndMilesOff() {
        val n = navigator()
        assertTrue(n.volumeKeyResets.value)
        assertFalse(n.useMiles.value)
    }

    @Test
    fun setVolumeKeyResetsSavesAndPublishes() {
        val n = navigator()
        n.setVolumeKeyResets(false)
        assertFalse(n.volumeKeyResets.value)
        assertFalse(storage.volumeKeyResets)
    }

    @Test
    fun previousTrackResetsDefaultsOff() {
        assertFalse(navigator().previousTrackResets.value)
    }

    @Test
    fun setPreviousTrackResetsSavesAndPublishes() {
        val n = navigator()
        n.setPreviousTrackResets(true)
        assertTrue(n.previousTrackResets.value)
        assertTrue(storage.previousTrackResets)
    }

    @Test
    fun onLaunchRereadsPreviousTrackResets() {
        val n = navigator()
        storage.previousTrackResets = true
        n.onLaunch()
        assertTrue(n.previousTrackResets.value)
    }

    @Test
    fun setUseMilesSavesAndPublishes() {
        val n = navigator()
        n.setUseMiles(true)
        assertTrue(n.useMiles.value)
        assertTrue(storage.useMiles)
    }

    @Test
    fun osmandWidgetsDefaultOff() {
        assertFalse(navigator().osmandWidgets.value)
    }

    @Test
    fun setOsmandWidgetsSavesAndPublishes() {
        val n = navigator()
        n.setOsmandWidgets(true)
        assertTrue(n.osmandWidgets.value)
        assertTrue(storage.osmandWidgets)
        n.setOsmandWidgets(false)
        assertFalse(n.osmandWidgets.value)
        assertFalse(storage.osmandWidgets)
    }

    @Test
    fun onLaunchRereadsOsmandWidgets() {
        val n = navigator()
        storage.osmandWidgets = true
        n.onLaunch()
        assertTrue(n.osmandWidgets.value)
    }

    @Test
    fun onLaunchRereadsBothSettings() {
        val n = navigator()
        storage.volumeKeyResets = false
        storage.useMiles = true
        n.onLaunch()
        assertFalse(n.volumeKeyResets.value)
        assertTrue(n.useMiles.value)
    }

    @Test
    fun slotLayoutDefaultsToTheDefaultOrder() {
        assertEquals(SlotLayout(), navigator().slotLayout.value)
    }

    @Test
    fun chooseSlotSwapsSavesAndPublishes() {
        val n = navigator()
        n.chooseSlot(0, SlotType.Speed)
        val expected = listOf(SlotType.Speed, SlotType.Odometer2, SlotType.Odometer1)
        assertEquals(expected, n.slotLayout.value.slots)
        assertEquals(expected, storage.slotLayout.slots)
    }

    @Test
    fun onLaunchRereadsTheSlotLayout() {
        val n = navigator()
        storage.slotLayout = SlotLayout(listOf(SlotType.Odometer2, SlotType.Speed, SlotType.Odometer1))
        n.onLaunch()
        assertEquals(storage.slotLayout, n.slotLayout.value)
    }

    @Test
    fun slotStylesDefaultToTodaysColors() {
        assertEquals(SlotStyles(), navigator().slotStyles.value)
    }

    @Test
    fun setSlotColorsSavesAndPublishes() {
        val n = navigator()
        val amber = SlotColors(SlotBackground.Black, SlotDigits.Amber)
        n.setSlotColors(SlotType.Speed, amber)
        assertEquals(amber, n.slotStyles.value.colorsOf(SlotType.Speed))
        assertEquals(amber, storage.slotStyles.colorsOf(SlotType.Speed))
        assertEquals(SlotColors(), n.slotStyles.value.colorsOf(SlotType.Odometer1))
    }

    @Test
    fun aSwapOfSlotsChangesNoColor() {
        val n = navigator()
        n.setSlotColors(SlotType.Speed, SlotColors(SlotBackground.Navy, SlotDigits.Teal))
        val before = n.slotStyles.value
        n.chooseSlot(0, SlotType.Speed)
        assertEquals(before, n.slotStyles.value)
    }

    @Test
    fun onLaunchRereadsTheSlotStyles() {
        val n = navigator()
        storage.slotStyles = SlotStyles().with(SlotType.Odometer2, SlotColors(SlotBackground.DarkRed, SlotDigits.Cyan))
        n.onLaunch()
        assertEquals(storage.slotStyles, n.slotStyles.value)
    }

    // --- onLaunch(): the process (and so the navigator) outlives the activity ---

    @Test
    fun onLaunchWithTheSwitchOffShowsTheSelectionAndKeepsTheRunningModeAsCameFrom() {
        storage.lastMode = AppMode.Liaison
        storage.launchInLastMode = false
        val n = navigator()
        n.selectMode(AppMode.Liaison)
        assertEquals(AppScreen.Running(AppMode.Liaison), n.screen.value)
        n.onLaunch()
        assertEquals(AppScreen.Selecting(cameFrom = AppMode.Liaison), n.screen.value)
        assertEquals(AppMode.Liaison, n.screen.value.activeMode)
        assertTrue(n.back())
        assertEquals(AppScreen.Running(AppMode.Liaison), n.screen.value)
    }

    @Test
    fun onLaunchWithTheSwitchOffAndNoActiveModeIsTheColdStartSelection() {
        storage.lastMode = AppMode.Liaison
        storage.launchInLastMode = false
        val n = navigator()
        n.onLaunch()
        assertEquals(AppScreen.Selecting(cameFrom = null), n.screen.value)
        val fresh = AppNavigator(FakeAppSettingsStorage().also { it.launchInLastMode = false })
        fresh.onLaunch()
        assertEquals(AppScreen.Selecting(cameFrom = null), fresh.screen.value)
    }

    @Test
    fun onLaunchWithTheSwitchOnOpensTheLastModeEvenMidSwitch() {
        storage.lastMode = AppMode.Recce
        val n = navigator()
        n.openSelection()
        n.onLaunch()
        assertEquals(AppScreen.Running(AppMode.Recce), n.screen.value)
    }

    @Test
    fun onLaunchWithTheSwitchOnAndNoLastModeShowsTheSelection() {
        val n = navigator()
        n.onLaunch()
        assertEquals(AppScreen.Selecting(cameFrom = null), n.screen.value)
    }

    @Test
    fun onLaunchRereadsTheSettingsFromStorage() {
        val n = navigator()
        assertTrue(n.launchInLastMode.value)
        assertTrue(n.keepScreenOn.value)
        storage.launchInLastMode = false
        storage.keepScreenOn = false
        n.onLaunch()
        assertFalse(n.launchInLastMode.value)
        assertFalse(n.keepScreenOn.value)
    }

    // --- exitRequested(): Close app, the process stays alive, the next launch is a cold one ---

    @Test
    fun afterExitRequestedOnLaunchWithTheSwitchOffShowsTheSelectionWithNoModeRunning() {
        storage.lastMode = AppMode.Liaison
        storage.launchInLastMode = false
        val n = navigator()
        n.selectMode(AppMode.Liaison)
        n.exitRequested()
        n.onLaunch()
        assertEquals(AppScreen.Selecting(cameFrom = null), n.screen.value)
        assertNull(n.screen.value.activeMode)
    }

    @Test
    fun afterExitRequestedOnLaunchWithTheSwitchOnOpensTheLastMode() {
        storage.lastMode = AppMode.Liaison
        val n = navigator()
        n.exitRequested()
        n.onLaunch()
        assertEquals(AppScreen.Running(AppMode.Liaison), n.screen.value)
    }

    @Test
    fun aPlainOnLaunchStillKeepsTheRunningModeAsCameFrom() {
        storage.lastMode = AppMode.Liaison
        storage.launchInLastMode = false
        val n = navigator()
        n.selectMode(AppMode.Liaison)
        n.onLaunch()
        assertEquals(AppScreen.Selecting(cameFrom = AppMode.Liaison), n.screen.value)
    }

    @Test
    fun exitRequestedIsConsumedByTheNextOnLaunchOnly() {
        storage.lastMode = AppMode.Liaison
        storage.launchInLastMode = false
        val n = navigator()
        n.selectMode(AppMode.Liaison)
        n.exitRequested()
        n.onLaunch()
        n.selectMode(AppMode.Liaison)
        n.onLaunch()
        assertEquals(AppScreen.Selecting(cameFrom = AppMode.Liaison), n.screen.value)
    }

    @Test
    fun exitRequestedAloneDoesNotChangeTheScreen() {
        storage.lastMode = AppMode.Liaison
        val n = navigator()
        n.exitRequested()
        assertEquals(AppScreen.Running(AppMode.Liaison), n.screen.value)
        n.openSelection()
        n.exitRequested()
        assertEquals(AppScreen.Selecting(cameFrom = AppMode.Liaison), n.screen.value)
    }

    @Test
    fun recceRunningRequiresPortrait() {
        assertTrue(AppScreen.Running(AppMode.Recce).requiresPortrait())
    }

    @Test
    fun liaisonRunningDoesNotRequirePortrait() {
        assertFalse(AppScreen.Running(AppMode.Liaison).requiresPortrait())
    }

    @Test
    fun selectionDoesNotRequirePortrait() {
        assertFalse(AppScreen.Selecting(cameFrom = null).requiresPortrait())
        assertFalse(AppScreen.Selecting(cameFrom = AppMode.Recce).requiresPortrait())
    }

    @Test
    fun navigatorBackToRecceRequiresPortraitAgain() {
        val n = navigator()
        n.selectMode(AppMode.Recce)
        n.openSelection()
        assertFalse(n.screen.value.requiresPortrait())
        assertTrue(n.back())
        assertTrue(n.screen.value.requiresPortrait())
    }
}
