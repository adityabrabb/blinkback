// =======================================================================
// ExposurePlannerTest.kt
// Manual versus auto exposure plans, clamping to sensor ranges, the
// focus choice (including uncalibrated lenses) and the AE fps range.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
      calibrated: Boolean = true,
      fpsRanges: List<IntRange> = emptyList(),
   ) = CameraInfo(
      id = "0", facing = Facing.BACK, hasFlash = true,
      hardwareLevel = HardwareLevel.FULL, manualSensor = manual,
      exposureRangeNs = exposure, isoRange = iso,
      minFocusDiopters = minFocus, hasAutoFocus = af,
      aeCompensationRange = -12..12, aeCompensationStepEv = 1f / 6f,
      yuvSizes = emptyList(), focusCalibrated = calibrated,
      aeFpsRanges = fpsRanges,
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
   // No MANUAL_SENSOR: auto exposure biased -2 EV, AF lock.
   // --------------------------------------------------------------------
   @Test
   fun noManualSensorFallsBackToAuto() {
      val s = ExposurePlanner.plan(cam(manual = false))
      assertFalse(s.manual)
      assertEquals(-12, s.aeCompensationSteps)   // -2 EV at 1/6 EV steps
      assertEquals(FocusMode.CONTINUOUS_THEN_LOCK, s.focusMode)
   }

   // --------------------------------------------------------------------
   // An uncalibrated lens cannot hold 1 m: autofocus instead, or
   // nothing when it has no autofocus either.
   // --------------------------------------------------------------------
   @Test
   fun uncalibratedLensAvoidsFixedDistance() {
      val af = cam(calibrated = false)
      val mode = ExposurePlanner.focusMode(af)
      assertEquals(FocusMode.CONTINUOUS_THEN_LOCK, mode)
      assertEquals(0f, ExposurePlanner.plan(af).focusDiopters, 0f)
      val noAf = cam(calibrated = false, af = false)
      assertEquals(FocusMode.FIXED_LENS, ExposurePlanner.focusMode(noAf))
   }

   // --------------------------------------------------------------------
   // Fps range: exact target first, then the fastest fixed range not
   // above it, then the highest floor (ties: lowest ceiling).
   // --------------------------------------------------------------------
   @Test
   fun aeFpsRangePrefersFixedTarget() {
      val pick = ExposurePlanner::aeFpsRange
      assertEquals(30..30, pick(listOf(7..30, 30..30, 15..30), 30))
      assertEquals(24..24, pick(listOf(7..30, 15..15, 24..24, 60..60), 30))
      assertEquals(15..30, pick(listOf(7..30, 15..60, 15..30), 30))
      assertEquals(60..60, pick(listOf(60..60, 7..30), 30))
   }

   // --------------------------------------------------------------------
   // No usable range leaves the camera default; the plan carries it.
   // --------------------------------------------------------------------
   @Test
   fun aeFpsRangeEdgeCases() {
      assertNull(ExposurePlanner.aeFpsRange(emptyList()))
      assertNull(ExposurePlanner.aeFpsRange(listOf(IntRange.EMPTY, 0..0)))
      val s = ExposurePlanner.plan(cam(fpsRanges = listOf(15..30, 30..30)))
      assertEquals(30..30, s.aeFpsRange)
      assertNull(ExposurePlanner.plan(cam()).aeFpsRange)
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
