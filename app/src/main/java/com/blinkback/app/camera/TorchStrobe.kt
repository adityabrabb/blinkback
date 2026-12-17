// =======================================================================
// TorchStrobe.kt
// Runs the torch strobe in short bursts. The torch is switched inside
// the capture requests (FLASH_MODE_TORCH vs OFF) because Camera2 will
// not let setTorchMode touch a torch whose camera is open. A burst
// stops by itself after BURST_MS and a rest of COOLDOWN_MS must pass
// before the next one, so the torch never flashes for long.
// No Android types: the camera side is reached through StrobeTarget.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// The capture session as the strobe sees it. Both calls change what the
// camera repeats and return false if the camera refused.
//   repeatPattern   repeat one capture request per pattern entry
//   repeatIdle      go back to the steady torch-off request
// -----------------------------------------------------------------------
interface StrobeTarget {
   fun repeatPattern(pattern: List<Boolean>): Boolean
   fun repeatIdle(): Boolean
}

// -----------------------------------------------------------------------
// Runs task once after delayMs on the camera thread. Returns a function
// that cancels it if it has not run yet.
// -----------------------------------------------------------------------
fun interface Delayer {
   fun runAfter(delayMs: Long, task: () -> Unit): () -> Unit
}

// -----------------------------------------------------------------------
// Result of asking for a burst.
// -----------------------------------------------------------------------
enum class StrobeStart {
   STARTED, ALREADY_RUNNING, COOLING_DOWN, BAD_PATTERN, CAMERA_REFUSED,
}

// -----------------------------------------------------------------------
// Burst controller. Methods are synchronized because the controller
// calls in from the UI thread and the stop timer fires on the camera
// thread. onDone always runs after the lock is let go, so a callback
// that takes the caller's own lock cannot deadlock against start().
//   nowMs   clock in milliseconds (injected so tests control time)
// -----------------------------------------------------------------------
class TorchStrobe(
   private val target: StrobeTarget,
   private val delayer: Delayer,
   private val nowMs: () -> Long,
   private val burstMs: Long = CameraConstants.BURST_MS,
   private val cooldownMs: Long = CameraConstants.COOLDOWN_MS,
) {
   private var cancelTimer: (() -> Unit)? = null
   private var onDone: () -> Unit = {}
   private var lastStopMs: Long? = null

   // True while a burst is playing.
   val isRunning: Boolean
      @Synchronized get() = cancelTimer != null

   // --------------------------------------------------------------------
   // Side effect: starts a burst of mode at fps on the camera and arms
   // the stop timer. onDone runs once when the burst ends, whether by
   // timer or stop(), on the thread that ended it, outside the lock.
   // --------------------------------------------------------------------
   @Synchronized
   fun start(
      mode: StrobeMode,
      fps: Int,
      onDone: () -> Unit = {},
   ): StrobeStart {
      if (cancelTimer != null) return StrobeStart.ALREADY_RUNNING
      if (isCooling()) return StrobeStart.COOLING_DOWN
      val pattern = StrobePattern.forMode(mode, fps)
      if (pattern.isEmpty()) return StrobeStart.BAD_PATTERN
      if (!target.repeatPattern(pattern)) {
         target.repeatIdle()
         return StrobeStart.CAMERA_REFUSED
      }
      this.onDone = onDone
      cancelTimer = delayer.runAfter(burstMs) { end(fromTimer = true) }
      return StrobeStart.STARTED
   }

   // --------------------------------------------------------------------
   // Side effect: ends the burst early and turns the torch off. Returns
   // false when no burst was running.
   // --------------------------------------------------------------------
   fun stop(): Boolean = end(fromTimer = false)

   // --------------------------------------------------------------------
   // Milliseconds until a new burst may start; 0 when it may start now.
   // --------------------------------------------------------------------
   @Synchronized
   fun cooldownLeftMs(): Long {
      val stopped = lastStopMs ?: return 0L
      return (cooldownMs - (nowMs() - stopped)).coerceAtLeast(0L)
   }

   // --------------------------------------------------------------------
   // Side effect: finishes the burst under the lock, then calls its
   // onDone with the lock let go. False when no burst was running.
   // --------------------------------------------------------------------
   private fun end(fromTimer: Boolean): Boolean {
      val done = finish(fromTimer) ?: return false
      done()
      return true
   }

   // --------------------------------------------------------------------
   // Side effect: returns the camera to idle and records the stop time.
   // The timer is only cancelled when stop() ended early. Returns the
   // burst's onDone for the caller to run, or null if none was running.
   // --------------------------------------------------------------------
   @Synchronized
   private fun finish(fromTimer: Boolean): (() -> Unit)? {
      val cancel = cancelTimer ?: return null
      if (!fromTimer) cancel()
      cancelTimer = null
      lastStopMs = nowMs()
      target.repeatIdle()
      val done = onDone
      onDone = {}
      return done
   }

   // --------------------------------------------------------------------
   // True while the rest after the last burst has not yet passed.
   // --------------------------------------------------------------------
   private fun isCooling(): Boolean = cooldownLeftMs() > 0L
}
// ===== end TorchStrobe =====
