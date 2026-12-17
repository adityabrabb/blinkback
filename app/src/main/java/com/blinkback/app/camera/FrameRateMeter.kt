// =======================================================================
// FrameRateMeter.kt
// Measures the frame rate the camera really delivers, from sensor
// timestamps. Phones often fall short of 30 fps in dim light, and the
// slow strobe pattern and the sweep report both need the true rate.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// Rolling fps over the last window timestamps. Thread-safe.
// -----------------------------------------------------------------------
class FrameRateMeter(window: Int = CameraConstants.FPS_WINDOW) {
   private val times = LongArray(window.coerceAtLeast(2))
   private var count = 0
   private var next = 0

   // --------------------------------------------------------------------
   // Side effect: records one frame's timestamp. Timestamps that do not
   // move forward (repeats, clock resets) restart the window.
   // --------------------------------------------------------------------
   @Synchronized
   fun record(timestampNs: Long) {
      if (count > 0 && timestampNs <= latest()) reset()
      times[next] = timestampNs
      next = (next + 1) % times.size
      if (count < times.size) count++
   }

   // --------------------------------------------------------------------
   // Frames per second over the window; 0 until two frames are in.
   // --------------------------------------------------------------------
   @Synchronized
   fun fps(): Double {
      if (count < 2) return 0.0
      val oldest = times[(next - count + times.size) % times.size]
      val span = latest() - oldest
      if (span <= 0L) return 0.0
      return (count - 1) * CameraConstants.NS_PER_SECOND / span
   }

   // --------------------------------------------------------------------
   // Side effect: forgets all timestamps.
   // --------------------------------------------------------------------
   @Synchronized
   fun reset() {
      count = 0
      next = 0
   }

   // --------------------------------------------------------------------
   // The newest timestamp; only valid when count > 0.
   // --------------------------------------------------------------------
   private fun latest(): Long = times[(next - 1 + times.size) % times.size]
}
// ===== end FrameRateMeter =====
