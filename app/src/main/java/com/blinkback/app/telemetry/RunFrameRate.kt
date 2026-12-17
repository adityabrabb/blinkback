// =======================================================================
// RunFrameRate.kt
// The mean camera frame rate over a whole test run, for the public test
// table. The rolling fps window only shows the last second or so, which
// would hide a dim-light or thermal drop earlier in the run. Camera
// restarts and pauses between spots are left out, not averaged in as
// one very slow frame. Pure Kotlin.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.telemetry.TelemetryConstants.MAX_FRAME_GAP_NS
import com.blinkback.app.telemetry.TelemetryConstants.NS_PER_SECOND

// -----------------------------------------------------------------------
// Run-long frame interval accumulator. Thread-safe: frames arrive on the
// camera thread, the mean is read on another.
// -----------------------------------------------------------------------
class RunFrameRate {
   private var lastNs = 0L
   private var hasLast = false
   private var intervals = 0L
   private var spanNs = 0L

   // --------------------------------------------------------------------
   // Side effect: adds the interval since the previous frame. A repeat,
   // a backwards jump (camera restart) or a gap longer than
   // MAX_FRAME_GAP_NS (camera paused) starts a new stretch instead.
   // --------------------------------------------------------------------
   @Synchronized
   fun record(timestampNs: Long) {
      val dt = timestampNs - lastNs
      if (hasLast && dt > 0L && dt <= MAX_FRAME_GAP_NS) {
         intervals++
         spanNs += dt
      }
      lastNs = timestampNs
      hasLast = true
   }

   // --------------------------------------------------------------------
   // Mean frames per second over every counted interval; null before
   // the first interval, so an unmeasured run is never stored as 0 fps.
   // --------------------------------------------------------------------
   @Synchronized
   fun mean(): Double? =
      if (intervals == 0L || spanNs <= 0L) null
      else intervals * NS_PER_SECOND / spanNs

   // --------------------------------------------------------------------
   // Side effect: forgets everything, for the next run.
   // --------------------------------------------------------------------
   @Synchronized
   fun reset() {
      hasLast = false
      lastNs = 0L
      intervals = 0L
      spanNs = 0L
   }
}
// ===== end RunFrameRate =====
