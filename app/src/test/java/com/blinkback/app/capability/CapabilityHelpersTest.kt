// =======================================================================
// CapabilityHelpersTest.kt
// The small helpers: frame mean and frame rate, torch runs and levels,
// spot grid shape, and which cameras the remote test tries.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.camera.CameraInfo
import com.blinkback.app.camera.Facing
import com.blinkback.app.camera.HardwareLevel
import com.blinkback.app.capability.SyntheticFrames.frame
import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityHelpersTest {

   // --------------------------------------------------------------------
   // A camera description with only the fields the IR choice reads.
   // --------------------------------------------------------------------
   private fun cam(id: String, facing: Facing, flash: Boolean = false) =
      CameraInfo(
         id = id, facing = facing, hasFlash = flash,
         hardwareLevel = HardwareLevel.LIMITED, manualSensor = false,
         exposureRangeNs = null, isoRange = null, minFocusDiopters = 0f,
         hasAutoFocus = false, aeCompensationRange = 0..0,
         aeCompensationStepEv = 0f, yuvSizes = emptyList(),
      )

   // --------------------------------------------------------------------
   // A flat frame averages to its own brightness.
   // --------------------------------------------------------------------
   @Test
   fun meanOfUniformFrame() {
      assertEquals(20f, LumaStats.mean(frame(null)), 0f)
      assertEquals(200f, LumaStats.mean(frame(null, background = 200)), 0f)
   }

   // --------------------------------------------------------------------
   // One dropped frame does not skew the rate; too few or
   // non-increasing timestamps give null.
   // --------------------------------------------------------------------
   @Test
   fun fpsUsesMedianGap() {
      val ns = SyntheticFrames.FRAME_NS
      val stamps = listOf(0L, ns, 2 * ns, 4 * ns, 5 * ns, 6 * ns)
      assertEquals(30, LumaStats.fps(stamps))
      assertNull(LumaStats.fps(listOf(5L)))
      assertNull(LumaStats.fps(listOf(9L, 9L, 3L)))
   }

   // --------------------------------------------------------------------
   // Requests split into runs; the possibly cut-off last run goes.
   // --------------------------------------------------------------------
   @Test
   fun runsDropUnfinishedLastRun() {
      val runs = TorchLag.runs(listOf(true, true, false, true))
      assertEquals(
         listOf(TorchRun(1, 2, true), TorchRun(2, 1, false)),
         runs,
      )
      assertTrue(TorchLag.runs(emptyList()).isEmpty())
   }

   // --------------------------------------------------------------------
   // Mid-swing brightness is half-lit; no valid means, no levels.
   // --------------------------------------------------------------------
   @Test
   fun levelsClassifyHalfLit() {
      val levels = TorchLevels.of(List(10) { 40f } + List(10) { 180f })!!
      assertEquals(LightState.OFF, levels.stateOf(45f))
      assertEquals(LightState.ON, levels.stateOf(175f))
      assertEquals(LightState.HALF, levels.stateOf(110f))
      assertNull(TorchLevels.of(listOf(Float.NaN)))
   }

   // --------------------------------------------------------------------
   // A partial edge cell still counts, so its pixels are read.
   // --------------------------------------------------------------------
   @Test
   fun gridRoundsPartialCellsUp() {
      val shape = IrSpotGrid.shape(330, 240)
      assertEquals(21, shape.cols)
      assertEquals(15, shape.rows)
      val px = ByteArray(330 * 240)
      px[329] = 250.toByte()   // last pixel of the top row
      val peaks = IrSpotGrid.peaks(LumaFrame(330, 240, px, 0L, false), shape)
      assertEquals(250, peaks[20])
   }

   // --------------------------------------------------------------------
   // Back camera with a torch first, then the front camera.
   // --------------------------------------------------------------------
   @Test
   fun remoteTestTriesBackThenFront() {
      val cams = listOf(
         cam("2", Facing.BACK),
         cam("1", Facing.FRONT),
         cam("0", Facing.BACK, flash = true),
      )
      assertEquals(listOf("0", "1"), IrCameraIds.candidates(cams))
      assertEquals(
         listOf("1"),
         IrCameraIds.candidates(listOf(cam("1", Facing.FRONT))),
      )
      assertTrue(IrCameraIds.candidates(emptyList()).isEmpty())
   }
}
// ===== end CapabilityHelpersTest =====
