// =======================================================================
// ExposurePlannerTest.kt
// Manual versus auto exposure plans, clamping to sensor ranges, and the
// focus choice.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExposurePlannerTest {

   // --------------------------------------------------------------------
   // A camera like the A23 back camera with manual control.
   // --------------------------------------------------------------------
   private fun cam(
      manual: Boolean = true,
      exposure: LongRange? = 100_000L..400_000_000L,
      iso: IntRange? = 100..3200,
      minFocus: Float = 10f,
      af: Boolean = true,
   ) = CameraInfo(
      id = "0", facing = Facing.BACK, hasFlash = true,
      hardwareLevel = HardwareLevel.FULL, manualSensor = manual,
      exposureRangeNs = exposure, isoRange = iso,
      minFocusDiopters = minFocus, hasAutoFocus = af,
      aeCompensationRange = -12..12, aeCompensationStepEv = 1f / 6f,
      yuvSizes = emptyList(),
   )

   // --------------------------------------------------------------------
   // Manual camera: default exposure, ISO, frame time, focus.
   // --------------------------------------------------------------------
   @Test
   fun manualUsesDefaults() {
      val s = ExposurePlanner.plan(cam())
      assertTrue(s.manual)
      assertEquals(CameraConstants.MANUAL_EXPOSURE_NS, s.exposureNs)
      assertEquals(CameraConstants.MANUAL_ISO, s.iso)
      assertEquals(CameraConstants.FRAME_DURATION_NS, s.frameDurationNs)
      assertEquals(FocusMode.FIXED_DISTANCE, s.focusMode)
      assertEquals(1f, s.focusDiopters, 1e-6f)
   }

   // --------------------------------------------------------------------
   // User adjustments are clamped to the sensor ranges.
   // --------------------------------------------------------------------
   @Test
   fun adjustmentsAreClamped() {
      val s = ExposurePlanner.plan(cam(), exposureNs = 1L, iso = 99_999)
      assertEquals(100_000L, s.exposureNs)
      assertEquals(3200, s.iso)
   }

   // --------------------------------------------------------------------
   // Frame time grows to fit an exposure longer than 1/30 s.
   // --------------------------------------------------------------------
   @Test
   fun longExposureStretchesFrame() {
      val s = ExposurePlanner.plan(cam(), exposureNs = 50_000_000L)
      assertEquals(50_000_000L, s.frameDurationNs)
   }

   // --------------------------------------------------------------------
   // No MANUAL_SENSOR: auto exposure biased -1 EV, AF lock.
   // --------------------------------------------------------------------
   @Test
   fun noManualSensorFallsBackToAuto() {
      val s = ExposurePlanner.plan(cam(manual = false))
      assertFalse(s.manual)
      assertEquals(-6, s.aeCompensationSteps)    // -1 EV at 1/6 EV steps
      assertEquals(FocusMode.CONTINUOUS_THEN_LOCK, s.focusMode)
   }

   // --------------------------------------------------------------------
   // MANUAL_SENSOR without known ranges is treated as auto.
   // --------------------------------------------------------------------
   @Test
   fun manualWithoutRangesIsAuto() {
      assertFalse(ExposurePlanner.plan(cam(iso = null)).manual)
      assertFalse(ExposurePlanner.plan(cam(exposure = null)).manual)
   }

   // --------------------------------------------------------------------
   // Fixed-focus lenses and lenses without AF get FIXED_LENS.
   // --------------------------------------------------------------------
   @Test
   fun focusModes() {
      val fixed = cam(minFocus = 0f)
      assertEquals(FocusMode.FIXED_LENS, ExposurePlanner.focusMode(fixed))
      val noAf = cam(manual = false, af = false)
      assertEquals(FocusMode.FIXED_LENS, ExposurePlanner.focusMode(noAf))
   }

   // --------------------------------------------------------------------
   // Focus distance stays inside what the lens can reach.
   // --------------------------------------------------------------------
   @Test
   fun focusDioptersStayReachable() {
      val nearOnly = cam(minFocus = 0.5f)      // cannot focus closer than 2 m
      assertEquals(0.5f, ExposurePlanner.focusDiopters(1f, nearOnly), 1e-6f)
      assertEquals(0f, ExposurePlanner.focusDiopters(0f, cam()), 0f)
      assertEquals(0f, ExposurePlanner.focusDiopters(Float.NaN, cam()), 0f)
   }

   // --------------------------------------------------------------------
   // Compensation with no step, clamped, or an empty range.
   // --------------------------------------------------------------------
   @Test
   fun compensationEdgeCases() {
      assertEquals(0, ExposurePlanner.compensationSteps(-1f, 0f, -3..3))
      assertEquals(-3, ExposurePlanner.compensationSteps(-1f, 0.1f, -3..3))
      val none = IntRange.EMPTY
      assertEquals(0, ExposurePlanner.compensationSteps(-1f, 0.5f, none))
   }

   // --------------------------------------------------------------------
   // Unknown ranges leave the value unchanged.
   // --------------------------------------------------------------------
   @Test
   fun clampWithUnknownRangeKeepsValue() {
      assertEquals(7L, ExposurePlanner.clampLong(7L, null))
      assertEquals(7, ExposurePlanner.clampInt(7, IntRange.EMPTY))
   }
}
// ===== end ExposurePlannerTest =====
