// =======================================================================
// TorchSample.kt
// One frame of the torch self-test, reduced to the three numbers the
// analysis needs, so a 3-second test holds no pixel buffers.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
//   timestampNs      sensor capture time, for the frame rate
//   torchRequested   whether the capture request asked for the torch
//   meanLuma         measured mean brightness 0..255 of the frame
// -----------------------------------------------------------------------
data class TorchSample(
   val timestampNs: Long,
   val torchRequested: Boolean,
   val meanLuma: Float,
) {
   companion object {

      // -----------------------------------------------------------------
      // Reduces a camera frame to its sample, measuring its brightness.
      // -----------------------------------------------------------------
      fun of(frame: LumaFrame): TorchSample =
         TorchSample(
            frame.timestampNs,
            frame.torchRequested,
            LumaStats.mean(frame),
         )
   }
}
// ===== end TorchSample =====
