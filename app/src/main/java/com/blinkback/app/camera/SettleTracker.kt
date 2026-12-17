// =======================================================================
// SettleTracker.kt
// The converge-then-lock decision. Auto exposure, white balance and
// focus are allowed to settle on the room with the torch off; once they
// report settled for a few frames in a row (or a timeout passes) they
// are locked for the whole strobe.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// What the capture loop should do after a result.
//   WAITING    keep the auto controls running
//   LOCK_NOW   lock them now (returned exactly once)
//   LOCKED     already locked; nothing to do
// -----------------------------------------------------------------------
enum class SettleStep { WAITING, LOCK_NOW, LOCKED }

// -----------------------------------------------------------------------
// Counts settled frames. Not thread-safe: feed it from the one camera
// callback thread.
//   neededInRow   settled results in a row before locking
//   timeout       most results to wait before locking anyway, so a
//                 camera that never reports "converged" still works
// -----------------------------------------------------------------------
class SettleTracker(
   neededInRow: Int = CameraConstants.SETTLE_FRAMES,
   timeout: Int = CameraConstants.SETTLE_TIMEOUT_FRAMES,
) {
   private val needed = neededInRow.coerceAtLeast(1)
   private val limit = timeout.coerceAtLeast(needed)
   private var inRow = 0
   private var seen = 0
   private var done = false

   // True when the lock came from the timeout instead of settling.
   var timedOut = false
      private set

   // --------------------------------------------------------------------
   // Records one capture result and says whether to lock now.
   // --------------------------------------------------------------------
   fun onResult(settled: Boolean): SettleStep {
      if (done) return SettleStep.LOCKED
      seen++
      inRow = if (settled) inRow + 1 else 0
      if (inRow >= needed || seen >= limit) {
         timedOut = inRow < needed
         done = true
         return SettleStep.LOCK_NOW
      }
      return SettleStep.WAITING
   }

   // --------------------------------------------------------------------
   // Starts over, for a new session or after settings change.
   // --------------------------------------------------------------------
   fun reset() {
      inRow = 0
      seen = 0
      done = false
      timedOut = false
   }
}
// ===== end SettleTracker =====
