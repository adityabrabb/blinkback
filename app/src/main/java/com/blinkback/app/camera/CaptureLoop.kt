// =======================================================================
// CaptureLoop.kt
// Decides what the camera repeats: torch off while auto controls
// settle, then a lock (with a one-shot focus trigger when autofocus is
// used), then either the steady idle request or a strobe burst.
// Pure logic: the session is reached through CaptureTarget.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
//   target     the capture session
//   initial    exposure plan to start with
//   onLocked   called once when the controls lock; the flag says
//              whether it was by timeout
// -----------------------------------------------------------------------
class CaptureLoop(
   private val target: CaptureTarget,
   initial: ExposureSettings,
   private val onLocked: (timedOut: Boolean) -> Unit,
) : StrobeTarget, AutoStateListener {
   private val tracker = SettleTracker()

   @Volatile
   private var locked = false

   // Exposure plan in use; change with apply().
   @Volatile
   var settings: ExposureSettings = initial
      private set

   // --------------------------------------------------------------------
   // Side effect: starts the torch-off settling request. False if the
   // session refused it.
   // --------------------------------------------------------------------
   fun startSettling(): Boolean {
      locked = false
      tracker.reset()
      return target.repeat(
         RequestSpec(settings, locked = false, torch = false),
      )
   }

   // --------------------------------------------------------------------
   // Side effect: switches to new settings. When idle and locked the new
   // request starts at once; during a burst it applies from the next
   // one; while settling, from the lock.
   // --------------------------------------------------------------------
   fun apply(newSettings: ExposureSettings, strobing: Boolean): Boolean {
      settings = newSettings
      return strobing || !locked || repeatIdle()
   }

   // --------------------------------------------------------------------
   // Side effect: repeats one request per pattern entry (torch on or off)
   // with the locked controls. Refused before the lock.
   // --------------------------------------------------------------------
   override fun repeatPattern(pattern: List<Boolean>): Boolean {
      if (!locked || pattern.isEmpty()) return false
      val current = settings
      return target.repeatBurst(
         pattern.map { RequestSpec(current, locked = true, torch = it) },
      )
   }

   // --------------------------------------------------------------------
   // Side effect: repeats the steady torch-off request.
   // --------------------------------------------------------------------
   override fun repeatIdle(): Boolean =
      target.repeat(RequestSpec(settings, locked, torch = false))

   // --------------------------------------------------------------------
   // Side effect: stops repeating; used before closing.
   // --------------------------------------------------------------------
   fun stop() {
      target.stopRepeating()
   }

   // --------------------------------------------------------------------
   // Side effect: feeds one result to the settle tracker and locks when
   // it says so. Manual exposure ignores the AE state. Ignored once
   // locked, so onLocked runs only once.
   // --------------------------------------------------------------------
   override fun onAutoState(aeSettled: Boolean, awbSettled: Boolean) {
      if (locked) return
      val settled = (settings.manual || aeSettled) && awbSettled
      if (tracker.onResult(settled) == SettleStep.LOCK_NOW) lock()
   }

   // --------------------------------------------------------------------
   // Side effect: locks focus with a one-shot trigger (if autofocus),
   // then repeats the locked idle request and reports.
   // --------------------------------------------------------------------
   private fun lock() {
      locked = true
      if (settings.focusMode == FocusMode.CONTINUOUS_THEN_LOCK) {
         target.captureOnce(
            RequestSpec(
               settings, locked = true, torch = false, triggerFocus = true,
            ),
         )
      }
      repeatIdle()
      onLocked(tracker.timedOut)
   }
}
// ===== end CaptureLoop =====
