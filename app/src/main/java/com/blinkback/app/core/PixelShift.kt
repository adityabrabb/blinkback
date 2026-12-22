// =======================================================================
// PixelShift.kt
// A move across the picture, in frame pixels.
// =======================================================================
package com.blinkback.app.core

import kotlin.math.abs
import kotlin.math.hypot

// -----------------------------------------------------------------------
//   dx, dy   how far a point moved right and down in the frame
// -----------------------------------------------------------------------
data class PixelShift(val dx: Float, val dy: Float) {
   val length: Float get() = hypot(dx, dy)

   operator fun minus(o: PixelShift) = PixelShift(dx - o.dx, dy - o.dy)

   // --------------------------------------------------------------------
   // 0 when both moves lie on one line, 1 when they are at right angles.
   // Zero-length moves have no direction and give 0.
   // --------------------------------------------------------------------
   fun crossing(o: PixelShift): Float {
      val size = length * o.length
      return if (size > 0f) abs(dx * o.dy - dy * o.dx) / size else 0f
   }

   companion object {
      val NONE = PixelShift(0f, 0f)
   }
}
// ===== end PixelShift =====
