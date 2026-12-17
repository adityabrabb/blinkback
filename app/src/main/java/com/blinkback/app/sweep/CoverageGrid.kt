// =======================================================================
// CoverageGrid.kt
// A coarse map of the directions the camera has passed over from one
// viewpoint: columns around the turn, rows from floor to ceiling. The
// columns answer "did the slow circle go all the way round"; the full
// grid is kept for the live coverage map.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.sweep.SweepConstants.AZIMUTH_BINS
import com.blinkback.app.sweep.SweepConstants.FULL_TURN_DEG
import com.blinkback.app.sweep.SweepConstants.PITCH_BINS
import com.blinkback.app.sweep.SweepConstants.PITCH_MAX_DEG
import com.blinkback.app.sweep.SweepConstants.PITCH_MIN_DEG

// -----------------------------------------------------------------------
// Binned coverage. Not thread-safe on its own; CoverageTracker guards it.
// -----------------------------------------------------------------------
class CoverageGrid(
   azimuthBins: Int = AZIMUTH_BINS,
   pitchBins: Int = PITCH_BINS,
) {
   val columns = azimuthBins.coerceAtLeast(1)
   val rows = pitchBins.coerceAtLeast(1)
   private val cells = BooleanArray(columns * rows)
   private val columnHit = BooleanArray(columns)
   private var cellCount = 0
   private var columnCount = 0

   // --------------------------------------------------------------------
   // Side effect: marks the cell the direction falls in. Returns true
   // when the cell was new. Invalid samples mark nothing.
   // --------------------------------------------------------------------
   fun mark(sample: OrientationSample): Boolean {
      if (!sample.isValid()) return false
      val col = column(sample.azimuthDeg)
      val row = row(sample.pitchDeg)
      if (!columnHit[col]) {
         columnHit[col] = true
         columnCount++
      }
      val index = row * columns + col
      if (cells[index]) return false
      cells[index] = true
      cellCount++
      return true
   }

   // --------------------------------------------------------------------
   // Share of columns passed: how much of the circle the turn covered.
   // --------------------------------------------------------------------
   fun turnCoverage(): Float = columnCount.toFloat() / columns

   // --------------------------------------------------------------------
   // Share of all cells passed, for the coverage map.
   // --------------------------------------------------------------------
   fun cellCoverage(): Float = cellCount.toFloat() / cells.size

   // --------------------------------------------------------------------
   // Whether a cell was passed; false outside the grid.
   // --------------------------------------------------------------------
   fun isMarked(col: Int, row: Int): Boolean =
      col in 0 until columns && row in 0 until rows &&
         cells[row * columns + col]

   // --------------------------------------------------------------------
   // Side effect: forgets everything, for the next viewpoint.
   // --------------------------------------------------------------------
   fun clear() {
      cells.fill(false)
      columnHit.fill(false)
      cellCount = 0
      columnCount = 0
   }

   // --------------------------------------------------------------------
   // Column of an azimuth; any angle is wrapped first.
   // --------------------------------------------------------------------
   fun column(azimuthDeg: Float): Int {
      val wrapped = CameraHeading.normalise(azimuthDeg)
      val col = (wrapped / FULL_TURN_DEG * columns).toInt()
      return col.coerceIn(0, columns - 1)
   }

   // --------------------------------------------------------------------
   // Row of a pitch; straight up falls in the top row, not past it.
   // --------------------------------------------------------------------
   fun row(pitchDeg: Float): Int {
      val span = PITCH_MAX_DEG - PITCH_MIN_DEG
      val share = (pitchDeg.coerceIn(PITCH_MIN_DEG, PITCH_MAX_DEG) -
         PITCH_MIN_DEG) / span
      return (share * rows).toInt().coerceIn(0, rows - 1)
   }
}
// ===== end CoverageGrid =====
