// =======================================================================
// PatchMatcher.kt
// Finds where a ring template moved to in another frame by normalised
// cross-correlation (NCC). NCC ignores overall brightness and contrast
// changes, which a step aside under a torch always causes.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import kotlin.math.sqrt

// -----------------------------------------------------------------------
// Best placement of the template.
//   dx, dy     shift of the ring centre from before to after
//   score      NCC at that shift, clamped to 0..1
//   ringMean   mean of the matched ring pixels in the after frame
// -----------------------------------------------------------------------
data class PatchMatch(
   val dx: Int,
   val dy: Int,
   val score: Float,
   val ringMean: Float,
)

// -----------------------------------------------------------------------
// Exhaustive search over a square window of shifts. Pure.
// -----------------------------------------------------------------------
object PatchMatcher {
   // --------------------------------------------------------------------
   // Tries every shift within +-searchPx of (cx, cy) in `after` and
   // returns the best one. Shifts that leave fewer than minPixels of the
   // ring inside the frame are skipped; none usable gives score 0.
   // --------------------------------------------------------------------
   fun search(
      template: RingTemplate,
      after: LumaFrame,
      cx: Int,
      cy: Int,
      searchPx: Int,
      minPixels: Int,
   ): PatchMatch {
      var best = PatchMatch(0, 0, 0f, 0f)
      for (sy in -searchPx..searchPx) {
         for (sx in -searchPx..searchPx) {
            val m = scoreAt(template, after, cx, cy, sx, sy, minPixels)
               ?: continue
            if (m.score > best.score) best = m
         }
      }
      return best
   }

   // --------------------------------------------------------------------
   // NCC of the template centred at (cx + sx, cy + sy) in `after`, over
   // the ring pixels that land inside the frame. Null when too few land
   // inside; score 0 when either side is flat.
   // --------------------------------------------------------------------
   fun scoreAt(
      template: RingTemplate,
      after: LumaFrame,
      cx: Int,
      cy: Int,
      sx: Int,
      sy: Int,
      minPixels: Int,
   ): PatchMatch? {
      val sums = NccSums()
      for (i in 0 until template.size) {
         val x = cx + sx + template.dx[i]
         val y = cy + sy + template.dy[i]
         if (!after.contains(x, y)) continue
         sums.add(template.values[i].toDouble(), after.at(x, y).toDouble())
      }
      if (sums.n < minPixels.coerceAtLeast(1)) return null
      return PatchMatch(sx, sy, sums.ncc(), (sums.sb / sums.n).toFloat())
   }
}

// -----------------------------------------------------------------------
// Running sums for one NCC evaluation (a = template, b = after frame).
// -----------------------------------------------------------------------
private class NccSums {
   var n = 0
   private var sa = 0.0
   var sb = 0.0
   private var saa = 0.0
   private var sbb = 0.0
   private var sab = 0.0

   // --------------------------------------------------------------------
   // Side effect: adds one pixel pair.
   // --------------------------------------------------------------------
   fun add(a: Double, b: Double) {
      n++
      sa += a
      sb += b
      saa += a * a
      sbb += b * b
      sab += a * b
   }

   // --------------------------------------------------------------------
   // Zero-mean normalised correlation, clamped to 0..1; 0 when either
   // side has no variation (nothing to correlate).
   // --------------------------------------------------------------------
   fun ncc(): Float {
      val varA = n * saa - sa * sa
      val varB = n * sbb - sb * sb
      if (varA <= 0.0 || varB <= 0.0) return 0f
      val r = (n * sab - sa * sb) / sqrt(varA * varB)
      return r.toFloat().coerceIn(0f, 1f)
   }
}
// ===== end PatchMatcher =====
