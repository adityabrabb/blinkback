// =======================================================================
// TwoClusterSplit.kt
// Splits a handful of frame brightness values into a dim (torch-off)
// group and a bright (torch-on) group, robustly.
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// The two brightness levels found: medians of each group, so a few
// half-lit frames inside a group barely move its level.
// -----------------------------------------------------------------------
data class LevelSplit(val offLevel: Float, val onLevel: Float) {
   val gap: Float get() = onLevel - offLevel

   // --------------------------------------------------------------------
   // Places a mean on the off..on scale (0..1) and keeps only values
   // near one end; the middle band is a half-lit frame. A split with no
   // gap cannot place anything: AMBIGUOUS.
   // --------------------------------------------------------------------
   fun label(mean: Float): FrameLabel {
      if (!(gap > 0f)) return FrameLabel.AMBIGUOUS
      val position = (mean - offLevel) / gap
      val band = VisionConstants.SORT_EDGE_BAND
      return when {
         position >= 1f - band -> FrameLabel.ON
         position <= band -> FrameLabel.OFF
         else -> FrameLabel.AMBIGUOUS
      }
   }
}

// -----------------------------------------------------------------------
// Otsu-style split of 1-D values: the cut that maximises the variance
// between the two groups. Pure function.
// -----------------------------------------------------------------------
object TwoClusterSplit {
   // --------------------------------------------------------------------
   // Returns the split, or null when there are too few values or either
   // group would be smaller than minCluster.
   // --------------------------------------------------------------------
   fun split(values: FloatArray, minCluster: Int): LevelSplit? {
      val safeMin = minCluster.coerceAtLeast(1)
      if (values.size < 2 * safeMin) return null
      val sorted = values.sortedArray()
      val cut = bestCut(sorted, safeMin)
      val off = median(sorted, 0, cut)
      val on = median(sorted, cut, sorted.size)
      return LevelSplit(off, on)
   }

   // --------------------------------------------------------------------
   // Index of the first bright value for the cut with the largest
   // between-group variance; both groups keep at least minCluster values.
   // --------------------------------------------------------------------
   private fun bestCut(sorted: FloatArray, minCluster: Int): Int {
      val n = sorted.size
      val total = sorted.sumOf { it.toDouble() }
      var lowSum = 0.0
      var bestScore = -1.0
      var bestCut = minCluster
      for (cut in 1 until n) {
         lowSum += sorted[cut - 1]
         if (cut < minCluster || n - cut < minCluster) continue
         val lowMean = lowSum / cut
         val highMean = (total - lowSum) / (n - cut)
         val diff = highMean - lowMean
         val score = cut.toDouble() * (n - cut) * diff * diff
         if (score > bestScore) {
            bestScore = score
            bestCut = cut
         }
      }
      return bestCut
   }

   // --------------------------------------------------------------------
   // Median of sorted[from until to]; the range is never empty here.
   // --------------------------------------------------------------------
   private fun median(sorted: FloatArray, from: Int, to: Int): Float {
      val count = to - from
      val mid = from + count / 2
      return if (count % 2 == 1) sorted[mid]
      else (sorted[mid - 1] + sorted[mid]) / 2f
   }
}
// ===== end TwoClusterSplit =====
