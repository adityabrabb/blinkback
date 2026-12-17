// =======================================================================
// IrCheck.kt
// The TV-remote infrared test for one camera. The user presses a
// remote button at the lens. Remotes send IR in short bursts, so a
// camera that lets infrared through shows a small point that flickers
// from frame to frame; a camera with an IR-cut filter shows nothing.
// Pure logic over grey frames, no Android types.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants as K
import com.blinkback.app.core.LumaFrame

object IrCheck {

   // --------------------------------------------------------------------
   // Judges a run of frames from one camera. Frames whose size differs
   // from the first are skipped instead of failing the whole test.
   // --------------------------------------------------------------------
   fun analyze(frames: List<LumaFrame>): IrSighting {
      val first = frames.firstOrNull()
         ?: return IrSighting.none(IrOutcome.TOO_FEW_FRAMES, 0)
      val shape = IrSpotGrid.shape(first.width, first.height)
      val grids = frames
         .filter { it.width == first.width && it.height == first.height }
         .map { IrSpotGrid.peaks(it, shape) }
      return analyzeGrids(grids, shape)
   }

   // --------------------------------------------------------------------
   // Judges per-frame cell peaks. A spot counts only when few cells
   // flicker; many flickering cells mean the whole scene changed, and
   // flicker that moved like a sliding edge means hand shake.
   // --------------------------------------------------------------------
   fun analyzeGrids(grids: List<IntArray>, shape: SpotGridShape): IrSighting {
      val used = grids.size
      if (used < K.IR_MIN_FRAMES || grids.any { it.size != shape.cells }) {
         return IrSighting.none(IrOutcome.TOO_FEW_FRAMES, used)
      }
      val raw = IntArray(shape.cells) { cellSwing(grids, it) }
      val flickering = raw.count { it > 0 }
      if (flickering == 0) return IrSighting.none(IrOutcome.NO_FLICKER, used)
      if (flickering > maxSpotCells(shape)) {
         return IrSighting.none(IrOutcome.TOO_BROAD, used)
      }
      val swings = IrMotionFilter.dropMoving(grids, shape, raw)
      if (!IrMotionFilter.isOneSpot(swings, shape)) {
         return IrSighting.none(IrOutcome.MOVING, used)
      }
      return seen(swings, shape, used)
   }

   // --------------------------------------------------------------------
   // The SEEN sighting at the cell that swung hardest.
   // --------------------------------------------------------------------
   private fun seen(
      swings: IntArray,
      shape: SpotGridShape,
      used: Int,
   ): IrSighting {
      val best = swings.indices.maxBy { swings[it] }
      return IrSighting(
         outcome = IrOutcome.SEEN,
         strength = (swings[best] / K.IR_FULL_STRENGTH_DELTA).coerceAtMost(1f),
         x = shape.centreX(best),
         y = shape.centreY(best),
         framesUsed = used,
      )
   }

   // --------------------------------------------------------------------
   // How far one cell's peak swung, or 0 when it did not flicker like a
   // remote LED: too small a swing, never bright, or no off-on-off flash.
   // --------------------------------------------------------------------
   private fun cellSwing(grids: List<IntArray>, cell: Int): Int {
      val low = IrSpotGrid.low(grids, cell)
      val high = IrSpotGrid.high(grids, cell)
      val swing = high - low
      if (swing < K.IR_MIN_DELTA || high < K.IR_MIN_PEAK) return 0
      val toggles = toggleCount(grids, cell, low + swing / K.HALF)
      return if (toggles >= K.IR_MIN_TOGGLES) swing else 0
   }

   // --------------------------------------------------------------------
   // Times the cell crossed the midpoint between consecutive frames.
   // --------------------------------------------------------------------
   private fun toggleCount(grids: List<IntArray>, cell: Int, mid: Int): Int {
      var toggles = 0
      for (i in 1 until grids.size) {
         if ((grids[i][cell] > mid) != (grids[i - 1][cell] > mid)) toggles++
      }
      return toggles
   }

   // --------------------------------------------------------------------
   // Most flickering cells a remote LED can plausibly cover, including
   // bloom when the remote is held close.
   // --------------------------------------------------------------------
   private fun maxSpotCells(shape: SpotGridShape): Int =
      (shape.cells * K.IR_MAX_SPOT_FRACTION).toInt()
         .coerceAtLeast(K.IR_MIN_SPOT_CELLS)
}
// ===== end IrCheck =====
