// =======================================================================
// FrameMean.kt
// Measures how much light a frame caught: the number the on/off sorter
// uses instead of trusting which torch state was requested.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
// Mean brightness of a frame from a strided sample. The torch lifts the
// whole lit scene, so a sparse sample is as good as every pixel.
// -----------------------------------------------------------------------
object FrameMean {
   // --------------------------------------------------------------------
   // Mean of every MEAN_SAMPLE_STRIDE-th pixel, 0..255.
   // --------------------------------------------------------------------
   fun of(frame: LumaFrame): Float {
      val stride = VisionConstants.MEAN_SAMPLE_STRIDE
      var sum = 0L
      var count = 0
      var i = 0
      while (i < frame.pixels.size) {
         sum += frame.pixels[i].toInt() and VisionConstants.MAX_LUMA
         count++
         i += stride
      }
      return if (count == 0) 0f else sum.toFloat() / count
   }
}
// ===== end FrameMean =====
