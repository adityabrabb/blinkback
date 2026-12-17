// =======================================================================
// IrSpotGrid.kt
// Shrinks a frame to a coarse grid of cell peaks: each cell keeps its
// brightest pixel. A TV remote LED is a few pixels wide, so its flash
// survives in the peak while the cell count stays small enough to
// keep every frame of a 3-second test in memory.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants.CELL_MIDDLE
import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
// Grid shape for a frame size.
//   cols, rows   cells across and down; edge cells may be partial
//   cellPx       cell side in pixels
// -----------------------------------------------------------------------
data class SpotGridShape(val cols: Int, val rows: Int, val cellPx: Int) {
   val cells: Int get() = cols * rows

   // --------------------------------------------------------------------
   // Centre of a cell in frame pixels, for reporting where the LED is.
   // --------------------------------------------------------------------
   fun centreX(cell: Int): Float = ((cell % cols) + CELL_MIDDLE) * cellPx

   // --------------------------------------------------------------------
   // See centreX; the row half.
   // --------------------------------------------------------------------
   fun centreY(cell: Int): Float = ((cell / cols) + CELL_MIDDLE) * cellPx
}

object IrSpotGrid {

   // --------------------------------------------------------------------
   // The grid shape for a frame of this size, rounding partial edge
   // cells up so no pixel is left out.
   // --------------------------------------------------------------------
   fun shape(width: Int, height: Int): SpotGridShape {
      val cell = CapabilityConstants.IR_CELL_PX
      return SpotGridShape(
         cols = (width + cell - 1) / cell,
         rows = (height + cell - 1) / cell,
         cellPx = cell,
      )
   }

   // --------------------------------------------------------------------
   // Brightest pixel of each cell, row-major, one entry per cell.
   // --------------------------------------------------------------------
   fun peaks(frame: LumaFrame, shape: SpotGridShape): IntArray {
      val out = IntArray(shape.cells)
      val px = frame.pixels
      for (y in 0 until frame.height) {
         val rowBase = (y / shape.cellPx) * shape.cols
         val pxBase = y * frame.width
         for (x in 0 until frame.width) {
            val v = px[pxBase + x].toInt() and CapabilityConstants.LUMA_MAX
            val cell = rowBase + x / shape.cellPx
            if (v > out[cell]) out[cell] = v
         }
      }
      return out
   }

   // --------------------------------------------------------------------
   // Dimmest peak one cell reached over the run, for its swing.
   // --------------------------------------------------------------------
   fun low(grids: List<IntArray>, cell: Int): Int =
      grids.minOfOrNull { it[cell] } ?: 0

   // --------------------------------------------------------------------
   // Brightest peak one cell reached over the run, for its swing.
   // --------------------------------------------------------------------
   fun high(grids: List<IntArray>, cell: Int): Int =
      grids.maxOfOrNull { it[cell] } ?: 0
}
// ===== end IrSpotGrid =====
