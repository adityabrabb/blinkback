// =======================================================================
// IrCheckTest.kt
// The remote test on one camera: a flickering spot is seen, even with
// bloom across cells; a steady light, nothing, a dim flicker, a one-way
// change, a whole-frame flicker and hand shake are not; short or
// mixed-size runs are handled.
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
   // A steady bright 3x3 light sliding between two neighbouring cells
   // with hand shake: one cell darkens as the other brightens.
   // --------------------------------------------------------------------
   @Test
   fun slidingLightIsMoving() {
      val run = List(frames) { i ->
         frame(lit, spotX = if (i % 2 == 0) 100 else 116)
      }
      assertEquals(IrOutcome.MOVING, IrCheck.analyze(run).outcome)
   }

   // --------------------------------------------------------------------
   // A remote LED straddling two cells flashes both together: seen.
   // --------------------------------------------------------------------
   @Test
   fun ledAcrossTwoCellsIsSeen() {
      val run = List(frames) { i ->
         frame(if (i % 3 == 0) lit else null, spotX = 110)
      }
      assertTrue(IrCheck.analyze(run).seen)
   }

   // --------------------------------------------------------------------
   // A long lamp or window edge sliding lights a line of cells, too
   // tall for an LED: hand shake, not infrared.
   // --------------------------------------------------------------------
   @Test
   fun slidingEdgeLineIsMoving() {
      val shape = SpotGridShape(cols = 40, rows = 30, cellPx = 16)
      val line = (5 until 15).map { row -> row * shape.cols + 7 }
      val grids = List(frames) { i ->
         IntArray(shape.cells) { c -> if (c in line && i % 2 == 0) lit else 0 }
      }
      val s = IrCheck.analyzeGrids(grids, shape)
      assertEquals(IrOutcome.MOVING, s.outcome)
      assertFalse(s.seen)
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
