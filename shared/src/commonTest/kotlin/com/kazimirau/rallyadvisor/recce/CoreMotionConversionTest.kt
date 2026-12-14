package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals

class CoreMotionConversionTest {
    private val g = 9.80665f
    private val tol = 0.001f

    private fun sample(gx: Double, gy: Double, gz: Double, rotZ: Double = 0.0, seconds: Double = 0.0) =
        orientationSampleFromCoreMotion(seconds, gx, gy, gz, rotZ)

    @Test
    fun upright_phone_at_rest_reads_positive_y() {
        val s = sample(0.0, -1.0, 0.0)
        assertEquals(0f, s.gx, tol)
        assertEquals(g, s.gy, tol)
        assertEquals(0f, s.gz, tol)
    }

    @Test
    fun flat_face_up_reads_positive_z() {
        assertEquals(g, sample(0.0, 0.0, -1.0).gz, tol)
    }

    @Test
    fun every_axis_is_negated_and_scaled() {
        val s = sample(0.1, -0.9, -0.4)
        assertEquals(-0.980665f, s.gx, tol)
        assertEquals(8.825985f, s.gy, tol)
        assertEquals(3.92266f, s.gz, tol)
        assertEquals(0.980665f, sample(-0.1, -0.9, -0.4).gx, tol)
    }

    @Test
    fun rotation_about_z_keeps_its_sign() {
        assertEquals(2f, sample(0.0, -1.0, 0.0, rotZ = 2.0).gyroZRadPerSec, tol)
        assertEquals(-2f, sample(0.0, -1.0, 0.0, rotZ = -2.0).gyroZRadPerSec, tol)
    }

    @Test
    fun seconds_become_nanoseconds() {
        assertEquals(1_500_000_000L, sample(0.0, -1.0, 0.0, seconds = 1.5).timestampNanos)
    }
}
