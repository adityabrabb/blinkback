// =======================================================================
// LocalPeak.kt
// Decides whether a bright spot is a glint: a small point standing
// clearly above its own close surround. Comparing with the whole
// object instead would let a plain white button or screw head on a
// dark panel pass as a glint, and a glare that vanished would then
// read as pinned.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// The close surround of a glint: pixels at distance inner..outer.
// -----------------------------------------------------------------------
data class Surround(val inner: Float, val outer: Float) {
   companion object {
      // -----------------------------------------------------------------
      // Starts clear of the glint (a multiple of its radius) and ends
      // where the object ring begins, keeping a minimum width.
      // -----------------------------------------------------------------
      fun forGlint(glintRadius: Float, ringInner: Float): Surround {
         val r = if (glintRadius.isFinite()) glintRadius else 0f
         val inner = maxOf(
            VisionConstants.STEP_PEAK_ANNULUS_MIN_PX,
            r * VisionConstants.STEP_PEAK_ANNULUS_SCALE,
         )
         val ring = if (ringInner.isFinite()) ringInner else 0f
         val outer = maxOf(
            ring,
            inner + VisionConstants.STEP_PEAK_ANNULUS_MIN_WIDTH_PX,
         )
         return Surround(inner, outer)
      }
   }
}

// -----------------------------------------------------------------------
// Glint search and local-peak test. Pure.
// -----------------------------------------------------------------------
object LocalPeak {
   // --------------------------------------------------------------------
   // The brightest spot within searchPx of (x, y), if it is a glint by
   // standsOut; else null.
   // --------------------------------------------------------------------
   fun find(
      frame: LumaFrame,
      x: Float,
      y: Float,
      searchPx: Int,
      surround: Surround,
   ): GlintSpot? {
      if (!x.isFinite() || !y.isFinite()) return null
      val spot = GlintLocator.locate(
         frame, x.roundToInt(), y.roundToInt(), searchPx, 0,
      ) ?: return null
      return if (standsOut(frame, spot, surround)) spot else null
   }

   // --------------------------------------------------------------------
   // The peak beats the mean of its surround by STEP_GLINT_MIN_CONTRAST
   // and the pixels that bright inside the surround cover no more than
   // POINT_MAX_AREA. A surround mostly out of frame cannot be judged.
   // --------------------------------------------------------------------
   fun standsOut(
      frame: LumaFrame,
      spot: GlintSpot,
      surround: Surround,
   ): Boolean {
      val cx = spot.x.roundToInt()
      val cy = spot.y.roundToInt()
      val background = surroundMean(frame, cx, cy, surround) ?: return false
      val level = background + VisionConstants.STEP_GLINT_MIN_CONTRAST
      if (spot.peak < level) return false
      val area = brightArea(frame, cx, cy, surround.inner, level)
      return area <= VisionConstants.POINT_MAX_AREA
   }

   // --------------------------------------------------------------------
   // Mean of the in-frame surround pixels, or null when fewer than
   // STEP_PEAK_MIN_SURROUND_PIXELS are in frame.
   // --------------------------------------------------------------------
   private fun surroundMean(
      frame: LumaFrame,
      cx: Int,
      cy: Int,
      surround: Surround,
   ): Int? {
      val reach = surround.outer.toInt()
      val lo = surround.inner * surround.inner
      val hi = surround.outer * surround.outer
      var sum = 0L
      var n = 0
      for (oy in -reach..reach) for (ox in -reach..reach) {
         val d2 = (ox * ox + oy * oy).toFloat()
         val x = cx + ox
         val y = cy + oy
         if (d2 < lo || d2 > hi || !frame.contains(x, y)) continue
         sum += frame.at(x, y)
         n++
      }
      if (n < VisionConstants.STEP_PEAK_MIN_SURROUND_PIXELS) return null
      return (sum / n).toInt()
   }

   // --------------------------------------------------------------------
   // In-frame pixels closer than `radius` to (cx, cy) at or above level.
   // --------------------------------------------------------------------
   private fun brightArea(
      frame: LumaFrame,
      cx: Int,
      cy: Int,
      radius: Float,
      level: Int,
   ): Int {
      val reach = radius.toInt()
      val r2 = radius * radius
      var count = 0
      for (oy in -reach..reach) for (ox in -reach..reach) {
         if ((ox * ox + oy * oy).toFloat() >= r2) continue
         val x = cx + ox
         val y = cy + oy
         if (frame.contains(x, y) && frame.at(x, y) >= level) count++
      }
      return count
   }
}
// ===== end LocalPeak =====
