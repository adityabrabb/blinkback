// =======================================================================
// GlintLocator.kt
// Pinpoints a glint near an expected spot: the centre of the pixels at
// (or close to) the brightest level in a small square. A saturated
// glint is a flat-topped blob, so its centre is better than the first
// brightest pixel found.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
// Where a glint was found and how bright its peak was.
// -----------------------------------------------------------------------
data class GlintSpot(val x: Float, val y: Float, val peak: Int)

// -----------------------------------------------------------------------
// Local peak finder. Pure.
// -----------------------------------------------------------------------
object GlintLocator {
   // --------------------------------------------------------------------
   // Searches the square of half-size `radius` around (cx, cy), clipped
   // to the frame. Returns null when the square is empty or its peak is
   // below minLevel (no glint there).
   // --------------------------------------------------------------------
   fun locate(
      frame: LumaFrame,
      cx: Int,
      cy: Int,
      radius: Int,
      minLevel: Int,
   ): GlintSpot? {
      val x0 = (cx - radius).coerceAtLeast(0)
      val x1 = (cx + radius).coerceAtMost(frame.width - 1)
      val y0 = (cy - radius).coerceAtLeast(0)
      val y1 = (cy + radius).coerceAtMost(frame.height - 1)
      if (x0 > x1 || y0 > y1) return null
      var peak = -1
      for (y in y0..y1) for (x in x0..x1) peak = maxOf(peak, frame.at(x, y))
      if (peak < minLevel) return null
      val floor = peak - VisionConstants.STEP_PEAK_TOLERANCE
      var sx = 0.0
      var sy = 0.0
      var n = 0
      for (y in y0..y1) for (x in x0..x1) {
         if (frame.at(x, y) < floor) continue
         sx += x
         sy += y
         n++
      }
      return GlintSpot((sx / n).toFloat(), (sy / n).toFloat(), peak)
   }
}
// ===== end GlintLocator =====
