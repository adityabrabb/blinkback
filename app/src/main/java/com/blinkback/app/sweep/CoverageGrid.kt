// =======================================================================
// CoverageGrid.kt
// A coarse map of the directions the camera has passed over from one
// viewpoint: columns around the turn, rows from floor to ceiling. The
// columns answer "did the slow circle go all the way round", and only
// count near-level directions; the full grid is kept for the live
// coverage map.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.sweep.SweepConstants.AZIMUTH_BINS
import com.blinkback.app.sweep.SweepConstants.FULL_TURN_DEG
import com.blinkback.app.sweep.SweepConstants.PITCH_BINS
import com.blinkback.app.sweep.SweepConstants.PITCH_MAX_DEG
import com.blinkback.app.sweep.SweepConstants.PITCH_MIN_DEG
import com.blinkback.app.sweep.SweepConstants.TURN_PITCH_LIMIT_DEG
import kotlin.math.abs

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
   // Side effect: marks the cell the direction falls in, and its turn
   // column when the camera is near level. Returns true when the cell
   // was new. Invalid samples mark nothing.
   // --------------------------------------------------------------------
   fun mark(sample: OrientationSample): Boolean {
      if (!sample.isValid()) return false
      val col = column(sample.azimuthDeg)
      val row = row(sample.pitchDeg)
      if (countsForTurn(sample.pitchDeg)) markColumn(col)
      val index = row * columns + col
      if (cells[index]) return false
      cells[index] = true
      cellCount++
      return true
   }

   // --------------------------------------------------------------------
   // Whether a pitch can count towards the turn. Near straight up or
   // down the azimuth is atan2 of two tiny numbers, so hand tremor
   // swings it through every column; and a circle aimed at the floor
   // or ceiling never faces the walls where a lens would be.
   // --------------------------------------------------------------------
   private fun countsForTurn(pitchDeg: Float): Boolean =
      abs(pitchDeg) <= TURN_PITCH_LIMIT_DEG

   // --------------------------------------------------------------------
   // Side effect: records a turn column the first time it is passed.
   // --------------------------------------------------------------------
   private fun markColumn(col: Int) {
      if (columnHit[col]) return
      columnHit[col] = true
      columnCount++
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
