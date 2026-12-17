// =======================================================================
// CoverageGridTest.kt
// Binning of camera directions: edges of the circle and of the pitch
// range, new versus repeated cells, invalid samples, and steep aim
// that fills the map but not the turn.
// =======================================================================
package com.blinkback.app.sweep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverageGridTest {

   // --------------------------------------------------------------------
   // A sample at a direction; time does not matter to the grid.
   // --------------------------------------------------------------------
   private fun at(az: Float, pitch: Float) = OrientationSample(0L, az, pitch)

   // --------------------------------------------------------------------
   // Azimuth columns wrap; pitch rows clamp at straight up and down.
   // --------------------------------------------------------------------
   @Test
   fun binEdges() {
      val g = CoverageGrid()
      assertEquals(0, g.column(0f))
      assertEquals(23, g.column(359.99f))
      assertEquals(0, g.column(360f))
      assertEquals(23, g.column(-15f))
      assertEquals(0, g.row(-90f))
      assertEquals(4, g.row(0f))
      assertEquals(7, g.row(90f))
      assertEquals(7, g.row(200f))
   }

   // --------------------------------------------------------------------
   // A repeated cell is not new and does not grow coverage.
   // --------------------------------------------------------------------
   @Test
   fun markCountsOnce() {
      val g = CoverageGrid()
      assertTrue(g.mark(at(10f, 0f)))
      assertFalse(g.mark(at(12f, 2f)))
      assertEquals(1f / 24, g.turnCoverage(), 1e-6f)
      assertEquals(1f / (24 * 8), g.cellCoverage(), 1e-6f)
      assertTrue(g.isMarked(0, 4))
   }

   // --------------------------------------------------------------------
   // A full level circle covers every column but only one row.
   // --------------------------------------------------------------------
   @Test
   fun fullCircle() {
      val g = CoverageGrid()
      for (deg in 0 until 360 step 5) g.mark(at(deg.toFloat(), 0f))
      assertEquals(1f, g.turnCoverage(), 0f)
      assertEquals(1f / 8, g.cellCoverage(), 1e-6f)
   }

   // --------------------------------------------------------------------
   // A circle aimed at the floor or ceiling marks map cells but no turn
   // columns; the pitch limit itself still counts.
   // --------------------------------------------------------------------
   @Test
   fun steepAimDoesNotCountForTurn() {
      val g = CoverageGrid()
      for (deg in 0 until 360 step 5) g.mark(at(deg.toFloat(), -85f))
      for (deg in 0 until 360 step 5) g.mark(at(deg.toFloat(), 80f))
      assertEquals(0f, g.turnCoverage(), 0f)
      assertEquals(2f / 8, g.cellCoverage(), 1e-6f)
      g.mark(at(0f, SweepConstants.TURN_PITCH_LIMIT_DEG))
      g.mark(at(20f, -SweepConstants.TURN_PITCH_LIMIT_DEG))
      assertEquals(2f / 24, g.turnCoverage(), 1e-6f)
   }

   // --------------------------------------------------------------------
   // Invalid samples and out-of-grid queries are safe no-ops.
   // --------------------------------------------------------------------
   @Test
   fun invalidAndOutOfRange() {
      val g = CoverageGrid()
      assertFalse(g.mark(at(Float.NaN, 0f)))
      assertFalse(g.mark(at(0f, Float.POSITIVE_INFINITY)))
      assertEquals(0f, g.turnCoverage(), 0f)
      assertFalse(g.isMarked(-1, 0))
      assertFalse(g.isMarked(0, 8))
   }

   // --------------------------------------------------------------------
   // Clear forgets everything; tiny grids are raised to one cell.
   // --------------------------------------------------------------------
   @Test
   fun clearAndTinyGrid() {
      val g = CoverageGrid()
      g.mark(at(0f, 0f))
      g.clear()
      assertEquals(0f, g.cellCoverage(), 0f)
      assertFalse(g.isMarked(0, 4))
      val tiny = CoverageGrid(azimuthBins = 0, pitchBins = -3)
      assertTrue(tiny.mark(at(123f, 45f)))
      assertEquals(1f, tiny.cellCoverage(), 0f)
   }
}
// ===== end CoverageGridTest =====
