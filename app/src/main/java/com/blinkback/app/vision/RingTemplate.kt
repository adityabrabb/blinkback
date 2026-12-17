// =======================================================================
// RingTemplate.kt
// The ring of pixels around a glint, centre left out. The ring shows
// the object the glint sits on (socket face, charger body); leaving the
// glint out means the match follows the object, not the glint, so the
// glint's own position can then be checked against it.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
// Sample positions relative to the ring centre, with their values.
//   dx, dy, values   same length; one entry per sampled pixel
// -----------------------------------------------------------------------
class RingTemplate(
   val dx: IntArray,
   val dy: IntArray,
   val values: IntArray,
) {
   val size: Int get() = values.size

   // --------------------------------------------------------------------
   // Variance of the sampled values; near zero means a blank surface
   // that cannot be re-found.
   // --------------------------------------------------------------------
   fun variance(): Double {
      if (size == 0) return 0.0
      val mean = values.average()
      return values.sumOf { (it - mean) * (it - mean) } / size
   }

   // --------------------------------------------------------------------
   // Mean of the sampled values.
   // --------------------------------------------------------------------
   fun mean(): Double = if (size == 0) 0.0 else values.average()

   companion object {
      // -----------------------------------------------------------------
      // Samples every `stride`-th pixel whose distance from (cx, cy) is
      // in [inner, outer] and that lies inside the frame. Pure.
      // -----------------------------------------------------------------
      fun build(
         frame: LumaFrame,
         cx: Int,
         cy: Int,
         inner: Float,
         outer: Float,
         stride: Int,
      ): RingTemplate {
         val step = stride.coerceAtLeast(1)
         val reach = outer.toInt()
         val xs = ArrayList<Int>()
         val ys = ArrayList<Int>()
         val vs = ArrayList<Int>()
         for (oy in -reach..reach step step) {
            for (ox in -reach..reach step step) {
               val d2 = (ox * ox + oy * oy).toFloat()
               if (d2 < inner * inner || d2 > outer * outer) continue
               if (!frame.contains(cx + ox, cy + oy)) continue
               xs.add(ox)
               ys.add(oy)
               vs.add(frame.at(cx + ox, cy + oy))
            }
         }
         return RingTemplate(xs.toIntArray(), ys.toIntArray(), vs.toIntArray())
      }
   }
}
// ===== end RingTemplate =====
