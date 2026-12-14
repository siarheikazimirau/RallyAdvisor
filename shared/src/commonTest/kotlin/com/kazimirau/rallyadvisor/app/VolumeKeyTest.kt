package com.kazimirau.rallyadvisor.app

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VolumeKeyTest {
    @Test
    fun theVolumeKeysSetStraightOnTheRecceScreen() {
        assertTrue(AppScreen.Running(AppMode.Recce).volumeKeysSetStraight(settingsOpen = false))
    }

    @Test
    fun theyDoNothingSpecialInRecceSettings() {
        assertFalse(AppScreen.Running(AppMode.Recce).volumeKeysSetStraight(settingsOpen = true))
    }

    @Test
    fun theyKeepChangingTheVolumeEverywhereElse() {
        assertFalse(AppScreen.Running(AppMode.Liaison).volumeKeysSetStraight(settingsOpen = false))
        assertFalse(AppScreen.Selecting(cameFrom = null).volumeKeysSetStraight(settingsOpen = false))
        assertFalse(AppScreen.Selecting(cameFrom = AppMode.Recce).volumeKeysSetStraight(settingsOpen = false))
    }

    @Test
    fun theVolumeKeysResetOdometerOneOnTheLiaisonScreen() {
        assertTrue(AppScreen.Running(AppMode.Liaison).volumeKeyResetsOdometer(settingsOpen = false))
    }

    @Test
    fun theyDoNotResetInLiaisonSettings() {
        assertFalse(AppScreen.Running(AppMode.Liaison).volumeKeyResetsOdometer(settingsOpen = true))
    }

    @Test
    fun theyDoNotResetInRecceOrTheSelection() {
        assertFalse(AppScreen.Running(AppMode.Recce).volumeKeyResetsOdometer(settingsOpen = false))
        assertFalse(AppScreen.Selecting(cameFrom = null).volumeKeyResetsOdometer(settingsOpen = false))
        assertFalse(AppScreen.Selecting(cameFrom = AppMode.Liaison).volumeKeyResetsOdometer(settingsOpen = false))
    }
}
