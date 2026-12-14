package com.kazimirau.rallyadvisor.liaison

import com.kazimirau.rallyadvisor.recce.FakeClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GpsFeedTest {
    private val storage = FakeLiaisonStorage()
    private val model = LiaisonModel(storage, FakeWallClock(now = 1_000_000L), FakeClock())
    private val feed = GpsFeed(model)

    private fun distanceMm() = model.state.value.odometer1.mm

    private fun drive(from: Int, to: Int) {
        for (i in from..to) feed.offer(testFix(i))
    }

    @Test
    fun offers_before_start_are_ignored() {
        drive(0, 5)
        assertEquals(0L, distanceMm())
    }

    @Test
    fun start_sets_permission_tracking_and_location_state() {
        feed.start(locationEnabled = false)
        val s = model.state.value
        assertTrue(s.permission)
        assertTrue(s.tracking)
        assertFalse(s.locationOn)
        assertTrue(feed.receiving)
    }

    @Test
    fun offers_while_receiving_move_the_odometer() {
        feed.start(locationEnabled = true)
        drive(0, 5)
        assertTrue(distanceMm() > 0)
    }

    @Test
    fun offers_after_stop_are_ignored() {
        feed.start(locationEnabled = true)
        drive(0, 5)
        val before = distanceMm()
        feed.stop()
        drive(6, 10)
        assertEquals(before, distanceMm())
    }

    @Test
    fun stop_flushes_and_reports_not_tracking() {
        feed.start(locationEnabled = true)
        drive(0, 5)
        feed.stop()
        assertFalse(model.state.value.tracking)
        assertFalse(feed.receiving)
        assertEquals(distanceMm(), storage.snapshot?.odometer1Mm)
    }

    @Test
    fun location_state_changes_follow_only_while_receiving() {
        feed.setLocationEnabled(false)
        assertTrue(model.state.value.locationOn)
        feed.start(locationEnabled = true)
        feed.setLocationEnabled(false)
        assertFalse(model.state.value.locationOn)
        feed.stop()
        feed.setLocationEnabled(true)
        assertFalse(model.state.value.locationOn)
    }
}
