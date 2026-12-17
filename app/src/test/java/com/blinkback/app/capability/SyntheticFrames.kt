// =======================================================================
// SyntheticFrames.kt
// Made-up frames and torch samples for the capability tests: a dark
// background with an optional small bright spot, and torch self-test
// recordings with a chosen lag.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.core.LumaFrame

object SyntheticFrames {
   const val W = 320
   const val H = 240
   const val DARK = 20
   const val SPOT_X = 100
   const val SPOT_Y = 100
   const val SPOT_SIZE = 3
   const val FRAME_NS = 33_333_333L
   const val TORCH_ON = 180f
   const val TORCH_OFF = 40f

   // --------------------------------------------------------------------
   // A dark frame; when spot is non-null a size-wide square at
   // (spotX, SPOT_Y) has that brightness. Parts outside the frame are
   // left out.
   // --------------------------------------------------------------------
   fun frame(
      spot: Int?,
      background: Int = DARK,
      width: Int = W,
      height: Int = H,
      spotX: Int = SPOT_X,
      size: Int = SPOT_SIZE,
   ): LumaFrame {
      val px = ByteArray(width * height) { background.toByte() }
      if (spot != null) {
         for (y in SPOT_Y until minOf(SPOT_Y + size, height)) {
            for (x in spotX until minOf(spotX + size, width)) {
               px[y * width + x] = spot.toByte()
            }
         }
      }
      return LumaFrame(width, height, px, 0L, false)
   }

   // --------------------------------------------------------------------
   // Torch self-test samples for a torch that trails requests by lag
   // frames. A ramping torch needs two frames to change, so a frame
   // after a single-frame change is half-lit.
   // --------------------------------------------------------------------
   fun torch(
      requested: List<Boolean>,
      lag: Int,
      ramp: Boolean = false,
      frameNs: Long = FRAME_NS,
   ): List<TorchSample> =
      requested.indices.map { i ->
         val now = asked(requested, i - lag)
         val before = asked(requested, i - lag - 1)
         val mean = when {
            !ramp || now == before -> if (now) TORCH_ON else TORCH_OFF
            else -> (TORCH_ON + TORCH_OFF) / 2
         }
         TorchSample(i * frameNs, requested[i], mean)
      }

   // --------------------------------------------------------------------
   // The request at index i, off before the test started.
   // --------------------------------------------------------------------
   private fun asked(requested: List<Boolean>, i: Int): Boolean =
      i >= 0 && requested[i]
}
// ===== end SyntheticFrames =====
