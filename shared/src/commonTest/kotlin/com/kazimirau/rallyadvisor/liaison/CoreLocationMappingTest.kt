package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoreLocationMappingTest {
    private fun fix(
        ageMs: Long = 0,
        now: Long = 10_000,
        accuracy: Double = 5.0,
        speed: Double = 10.0,
    ) = gpsFixFromCoreLocation(ageMs, now, 52.5, 13.4, accuracy, speed)

    @Test
    fun fix_time_is_now_minus_age() = assertEquals(8_500L, fix(ageMs = 1_500).timeMs)

    @Test
    fun a_negative_age_counts_as_zero() = assertEquals(10_000L, fix(ageMs = -200).timeMs)

    @Test
    fun an_invalid_accuracy_becomes_max() {
        assertEquals(Float.MAX_VALUE, fix(accuracy = -1.0).accuracyM)
        assertEquals(5f, fix(accuracy = 5.0).accuracyM)
    }

    @Test
    fun an_invalid_speed_becomes_null_and_zero_stays_zero() {
        assertNull(fix(speed = -1.0).speedMps)
        assertEquals(0f, fix(speed = 0.0).speedMps)
        assertEquals(12.5f, fix(speed = 12.5).speedMps)
    }

    @Test
    fun coordinates_are_kept() {
        val f = fix()
        assertEquals(52.5, f.latitude)
        assertEquals(13.4, f.longitude)
    }

    private fun action(status: LocationAuthorization, auto: Boolean, stopped: Boolean = false): GpsStartAction {
        val f = status.facts()
        return gpsStartAction(auto, stopped, f.hasPermission, f.asked, f.permanentlyDenied)
    }

    @Test
    fun not_determined_asks_for_an_auto_and_a_user_start() {
        assertEquals(GpsStartAction.Ask, action(LocationAuthorization.NotDetermined, auto = true))
        assertEquals(GpsStartAction.Ask, action(LocationAuthorization.NotDetermined, auto = false))
    }

    @Test
    fun when_in_use_and_always_start() {
        for (s in listOf(LocationAuthorization.WhenInUse, LocationAuthorization.Always)) {
            assertEquals(GpsStartAction.Start, action(s, auto = true))
            assertEquals(GpsStartAction.Start, action(s, auto = false))
        }
    }

    @Test
    fun denied_and_restricted_wait_when_auto_and_open_settings_for_the_user() {
        for (s in listOf(LocationAuthorization.Denied, LocationAuthorization.Restricted)) {
            assertEquals(GpsStartAction.Wait, action(s, auto = true))
            assertEquals(GpsStartAction.OpenSettings, action(s, auto = false))
        }
    }

    @Test
    fun a_user_stop_wins_over_an_auto_start() {
        assertEquals(GpsStartAction.Wait, action(LocationAuthorization.WhenInUse, auto = true, stopped = true))
    }

    private fun plan(
        servicesOn: Boolean,
        status: LocationAuthorization,
        auto: Boolean,
        stopped: Boolean = false,
    ) = iosGpsPlan(servicesOn, status, auto, stopped)

    @Test
    fun services_off_reports_location_off_whatever_the_status_says() {
        // iOS reports "denied" when Location Services is off for the whole phone: not a refusal by the user.
        for (s in LocationAuthorization.entries) {
            assertEquals(IosGpsPlan.LocationOff, plan(servicesOn = false, status = s, auto = true), "auto $s")
            assertEquals(IosGpsPlan.LocationOff, plan(servicesOn = false, status = s, auto = false), "user $s")
        }
    }

    @Test
    fun a_user_stop_still_waits_when_services_are_off() {
        assertEquals(IosGpsPlan.Wait, plan(servicesOn = false, status = LocationAuthorization.Denied, auto = true, stopped = true))
    }

    @Test
    fun services_on_follows_the_start_decision() {
        assertEquals(IosGpsPlan.Start, plan(true, LocationAuthorization.WhenInUse, auto = true))
        assertEquals(IosGpsPlan.Ask, plan(true, LocationAuthorization.NotDetermined, auto = false))
        assertEquals(IosGpsPlan.Wait, plan(true, LocationAuthorization.Denied, auto = true))
        assertEquals(IosGpsPlan.OpenSettings, plan(true, LocationAuthorization.Denied, auto = false))
        assertEquals(IosGpsPlan.Wait, plan(true, LocationAuthorization.WhenInUse, auto = true, stopped = true))
    }
}
