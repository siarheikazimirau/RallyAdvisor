package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GpsPermissionTest {
    @Test
    fun aPlainDenialOnTheFirstAskIsNotPermanent() {
        assertFalse(isPermanentlyDenied(rationaleBefore = false, rationaleAfter = true, askedBefore = false))
    }

    @Test
    fun dontAskAgainOnASecondAskIsPermanent() {
        assertTrue(isPermanentlyDenied(rationaleBefore = true, rationaleAfter = false, askedBefore = true))
    }

    @Test
    fun aDismissedDialogOnTheFirstAskIsNotPermanent() {
        assertFalse(isPermanentlyDenied(rationaleBefore = false, rationaleAfter = false, askedBefore = false))
    }

    @Test
    fun theSystemRejectingAtOnceInALaterProcessIsPermanent() {
        assertTrue(isPermanentlyDenied(rationaleBefore = false, rationaleAfter = false, askedBefore = true))
    }

    @Test
    fun aSecondAskDismissedWhileTheRationaleIsStillShownIsNotPermanent() {
        assertFalse(isPermanentlyDenied(rationaleBefore = true, rationaleAfter = true, askedBefore = true))
    }

    private fun action(
        auto: Boolean = true,
        stopped: Boolean = false,
        permission: Boolean = false,
        asked: Boolean = false,
        permanent: Boolean = false,
    ) = gpsStartAction(auto, stopped, permission, asked, permanent)

    @Test
    fun anAutomaticStartRespectsTheUsersStop() {
        assertEquals(GpsStartAction.Wait, action(stopped = true, permission = true))
    }

    @Test
    fun anAutomaticStartDoesNotAskAgainAfterARefusal() {
        assertEquals(GpsStartAction.Wait, action(permission = false, asked = true))
    }

    @Test
    fun anAutomaticStartAsksTheFirstTime() {
        assertEquals(GpsStartAction.Ask, action(permission = false, asked = false))
    }

    @Test
    fun withThePermissionTheServiceStarts() {
        assertEquals(GpsStartAction.Start, action(permission = true, asked = true))
        assertEquals(GpsStartAction.Start, action(auto = false, permission = true))
    }

    @Test
    fun theUsersStartAsksAgainUnlessTheDenialIsPermanent() {
        assertEquals(GpsStartAction.Ask, action(auto = false, permission = false, asked = true))
        assertEquals(GpsStartAction.OpenSettings, action(auto = false, permission = false, asked = true, permanent = true))
    }

    @Test
    fun thePermissionWinsOverAStalePermanentFlag() {
        assertEquals(GpsStartAction.Start, action(auto = false, permission = true, permanent = true))
    }
}
