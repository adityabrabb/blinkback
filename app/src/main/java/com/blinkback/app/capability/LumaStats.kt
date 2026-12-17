// =======================================================================
// LumaStats.kt
// Whole-frame brightness numbers the first-run checks need: the mean
// brightness of a frame and the frame rate of a run of frames.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.camera.CameraConstants
import com.blinkback.app.core.LumaFrame
import kotlin.math.roundToInt

object LumaStats {

   // --------------------------------------------------------------------
   // Mean brightness 0..255 of a frame. Reads every MEAN_SAMPLE_STEP-th
   // pixel so it is cheap enough for the camera thread; the torch and
   // room light change the whole frame, so sampling loses nothing.
   // --------------------------------------------------------------------
   fun mean(frame: LumaFrame): Float {
      val px = frame.pixels
      val step = CapabilityConstants.MEAN_SAMPLE_STEP
      var sum = 0L
      var count = 0
      var i = 0
      while (i < px.size) {
         sum += px[i].toInt() and CapabilityConstants.LUMA_MAX
         count++
         i += step
      }
      return if (count == 0) 0f else sum.toFloat() / count
   }

   // --------------------------------------------------------------------
   // Frames per second from capture timestamps, using the median gap so
   // one dropped frame does not skew it. Null when fewer than two
   // increasing timestamps exist.
   // --------------------------------------------------------------------
   fun fps(timestampsNs: List<Long>): Int? {
      val gaps = timestampsNs.zipWithNext { a, b -> b - a }
         .filter { it > 0 }
         .sorted()
      if (gaps.isEmpty()) return null
      val median = gaps[gaps.size / CapabilityConstants.HALF]
      val rate = (CameraConstants.NS_PER_SECOND / median).roundToInt()
      return rate.takeIf { it > 0 }
   }
}
// ===== end LumaStats =====
