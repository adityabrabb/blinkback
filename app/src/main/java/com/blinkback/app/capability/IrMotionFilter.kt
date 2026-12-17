// =======================================================================
// IrMotionFilter.kt
// Tells a remote LED's flicker from hand shake. When a phone and a
// remote are held together, a steady lamp or window edge slides
// between cells and its cells flicker too. Two cues separate them: a
// sliding small light makes one cell brighten as its neighbour
// darkens (an LED flash or its bloom brightens neighbours together),
// and a sliding long edge lights a line of cells wider than any LED.
// Pure logic over cell peaks, no Android types.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants as K
import kotlin.math.sqrt

object IrMotionFilter {

   // --------------------------------------------------------------------
   // A copy of swings with every cell that moved set to 0. A cell moved
   // when a neighbour that also swung changed against it.
   // --------------------------------------------------------------------
   fun dropMoving(
      grids: List<IntArray>,
      shape: SpotGridShape,
      swings: IntArray,
   ): IntArray =
      IntArray(swings.size) { cell ->
         val s = swings[cell]
         if (s > 0 && movedAgainstNeighbour(grids, shape, cell)) 0 else s
      }

   // --------------------------------------------------------------------
   // True when the cells still flickering form one small cluster, as a
   // remote LED (with bloom) does. False when none are left.
   // --------------------------------------------------------------------
   fun isOneSpot(swings: IntArray, shape: SpotGridShape): Boolean {
      val cells = swings.indices.filter { swings[it] > 0 }
      if (cells.isEmpty() || shape.cols <= 0) return false
      val cols = cells.map { it % shape.cols }
      val rows = cells.map { it / shape.cols }
      val span = K.IR_MAX_SPOT_SPAN_CELLS
      return cols.max() - cols.min() < span && rows.max() - rows.min() < span
   }

   // --------------------------------------------------------------------
   // Pearson correlation of two cells' peaks over the run, -1..1. Zero
   // when either cell never changed, since then there is no trend.
   // --------------------------------------------------------------------
   fun correlation(grids: List<IntArray>, a: Int, b: Int): Float {
      val n = grids.size
      if (n == 0) return 0f
      val meanA = grids.sumOf { it[a].toDouble() } / n
      val meanB = grids.sumOf { it[b].toDouble() } / n
      var cov = 0.0
      var varA = 0.0
      var varB = 0.0
      for (g in grids) {
         val da = g[a] - meanA
         val db = g[b] - meanB
         cov += da * db
         varA += da * da
         varB += db * db
      }
      if (varA == 0.0 || varB == 0.0) return 0f
      return (cov / sqrt(varA * varB)).toFloat()
   }

   // --------------------------------------------------------------------
   // True when any in-frame neighbour swung at least IR_MIN_DELTA and
   // its peaks ran strongly opposite to this cell's.
   // --------------------------------------------------------------------
   private fun movedAgainstNeighbour(
      grids: List<IntArray>,
      shape: SpotGridShape,
      cell: Int,
   ): Boolean =
      neighbours(shape, cell).any { n ->
         val swing = IrSpotGrid.high(grids, n) - IrSpotGrid.low(grids, n)
         swing >= K.IR_MIN_DELTA &&
            correlation(grids, cell, n) < K.IR_MOTION_CORR
      }

   // --------------------------------------------------------------------
   // The cells around a cell that lie inside the grid.
   // --------------------------------------------------------------------
   private fun neighbours(shape: SpotGridShape, cell: Int): List<Int> {
      val col = cell % shape.cols
      val row = cell / shape.cols
      val out = mutableListOf<Int>()
      for (dy in -K.IR_NEIGHBOUR_REACH..K.IR_NEIGHBOUR_REACH) {
         for (dx in -K.IR_NEIGHBOUR_REACH..K.IR_NEIGHBOUR_REACH) {
            val c = col + dx
            val r = row + dy
            val inside = c in 0 until shape.cols && r in 0 until shape.rows
            if ((dx != 0 || dy != 0) && inside) out += r * shape.cols + c
         }
      }
      return out
   }
}
// ===== end IrMotionFilter =====
