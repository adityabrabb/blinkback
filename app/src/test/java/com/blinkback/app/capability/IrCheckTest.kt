// =======================================================================
// IrCheckTest.kt
// The remote test on one camera: a flickering spot is seen; a steady
// light, nothing, a dim flicker, a one-way change and a whole-frame
// flicker are not; short or mixed-size runs are handled.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.SyntheticFrames.frame
import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IrCheckTest {
   private val frames = 30
   private val lit = 230

   // --------------------------------------------------------------------
   // Spot lit on every third frame, like held-button remote bursts.
   // --------------------------------------------------------------------
   private fun remote(level: Int = lit): List<LumaFrame> =
      List(frames) { i -> frame(if (i % 3 == 0) level else null) }

   // --------------------------------------------------------------------
   // A flickering small spot is seen, at the spot's cell.
   // --------------------------------------------------------------------
   @Test
   fun flickeringSpotIsSeen() {
      val s = IrCheck.analyze(remote())
      assertEquals(IrOutcome.SEEN, s.outcome)
      assertTrue(s.seen)
      assertEquals(104f, s.x, 0.01f)   // cell 6 centre: 6.5 * 16
      assertEquals(104f, s.y, 0.01f)
      assertEquals(frames, s.framesUsed)
      assertTrue(s.strength > 0.5f)
   }

   // --------------------------------------------------------------------
   // One short press (two lit frames) is enough.
   // --------------------------------------------------------------------
   @Test
   fun singlePressIsSeen() {
      val run = List(frames) { i ->
         frame(if (i == 5 || i == 6) lit else null)
      }
      assertTrue(IrCheck.analyze(run).seen)
   }

   // --------------------------------------------------------------------
   // A steady bright lamp never flickers, so it is not infrared.
   // --------------------------------------------------------------------
   @Test
   fun steadyLightIsNotSeen() {
      val s = IrCheck.analyze(List(frames) { frame(lit) })
      assertEquals(IrOutcome.NO_FLICKER, s.outcome)
      assertEquals(0f, s.strength, 0f)
      assertEquals(-1f, s.x, 0f)
   }

   // --------------------------------------------------------------------
   // An IR-cut filter shows nothing at all.
   // --------------------------------------------------------------------
   @Test
   fun nothingIsNotSeen() {
      val s = IrCheck.analyze(List(frames) { frame(null) })
      assertEquals(IrOutcome.NO_FLICKER, s.outcome)
   }

   // --------------------------------------------------------------------
   // A flicker too faint to stand out of sensor noise is ignored.
   // --------------------------------------------------------------------
   @Test
   fun dimFlickerIsNotSeen() {
      assertFalse(IrCheck.analyze(remote(level = 60)).seen)
   }

   // --------------------------------------------------------------------
   // A light that turns on and stays on is one change, not a flicker.
   // --------------------------------------------------------------------
   @Test
   fun oneWayChangeIsNotSeen() {
      val run = List(frames) { i -> frame(if (i >= 10) lit else null) }
      assertEquals(IrOutcome.NO_FLICKER, IrCheck.analyze(run).outcome)
   }

   // --------------------------------------------------------------------
   // The whole frame flickering is room light or exposure, not a remote.
   // --------------------------------------------------------------------
   @Test
   fun wholeFrameFlickerIsTooBroad() {
      val run = List(frames) { i ->
         frame(null, background = if (i % 2 == 0) 200 else 20)
      }
      assertEquals(IrOutcome.TOO_BROAD, IrCheck.analyze(run).outcome)
   }

   // --------------------------------------------------------------------
   // Too few frames, or none, cannot be judged.
   // --------------------------------------------------------------------
   @Test
   fun shortRunsAreTooFew() {
      val short = remote().take(5)
      assertEquals(IrOutcome.TOO_FEW_FRAMES, IrCheck.analyze(short).outcome)
      val empty = IrCheck.analyze(emptyList())
      assertEquals(IrOutcome.TOO_FEW_FRAMES, empty.outcome)
      assertEquals(0, empty.framesUsed)
   }

   // --------------------------------------------------------------------
   // Frames of another size are skipped, not a crash.
   // --------------------------------------------------------------------
   @Test
   fun mixedSizeFramesAreSkipped() {
      val odd = frame(lit, width = 160, height = 120)
      val s = IrCheck.analyze(remote() + odd)
      assertTrue(s.seen)
      assertEquals(frames, s.framesUsed)
   }

   // --------------------------------------------------------------------
   // A brighter flash is stronger, capped at 1.
   // --------------------------------------------------------------------
   @Test
   fun strengthGrowsWithBrightnessAndCaps() {
      val dim = IrCheck.analyze(remote(level = 130)).strength
      val bright = IrCheck.analyze(remote(level = 255)).strength
      assertTrue(dim > 0f)
      assertTrue(bright > dim)
      assertEquals(1f, bright, 0f)
   }

   // --------------------------------------------------------------------
   // Grids of the wrong size are rejected instead of indexing past them.
   // --------------------------------------------------------------------
   @Test
   fun wrongGridSizeIsRejected() {
      val shape = IrSpotGrid.shape(SyntheticFrames.W, SyntheticFrames.H)
      val grids = List(frames) { IntArray(3) }
      val s = IrCheck.analyzeGrids(grids, shape)
      assertEquals(IrOutcome.TOO_FEW_FRAMES, s.outcome)
   }
}
// ===== end IrCheckTest =====
