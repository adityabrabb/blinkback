// =======================================================================
// RigLifecycle.kt
// Decides when a camera rig may close its device and end its camera
// thread. Camera2 reports onOpened and onClosed on that thread, so the
// thread must outlive the device: quitting it early drops those
// callbacks and leaves the device open (privacy dot on, the next open
// fails with CAMERA_IN_USE). A release that arrives while the device
// is still opening therefore waits for it, closes it, and only quits
// after onClosed. Pure logic, no Android types.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// What the release step must do now.
//   CLOSE_DEVICE   close the open device; quit when it reports closed
//   WAIT           nothing to do now: an open is in flight (closed when
//                  it lands), or the thread already quit
//   QUIT_THREAD    no device and none coming; quit the thread now
// -----------------------------------------------------------------------
enum class CloseStep { CLOSE_DEVICE, WAIT, QUIT_THREAD }

// -----------------------------------------------------------------------
// Thread-safe: release comes from the caller's thread, device events
// from the camera thread.
// -----------------------------------------------------------------------
class RigLifecycle {
   private var opening = false
   private var deviceOpen = false
   private var released = false
   private var quit = false

   // True once release() was asked for.
   val isReleased: Boolean
      @Synchronized get() = released

   // --------------------------------------------------------------------
   // Side effect: an open request was handed to the camera service.
   // --------------------------------------------------------------------
   @Synchronized
   fun onOpenStarted() {
      opening = true
   }

   // --------------------------------------------------------------------
   // Side effect: the open request was refused at once; nothing will
   // be reported for it.
   // --------------------------------------------------------------------
   @Synchronized
   fun onOpenRefused() {
      opening = false
   }

   // --------------------------------------------------------------------
   // Side effect: the device opened. False when the rig was released
   // meanwhile: the caller must close the device straight away.
   // --------------------------------------------------------------------
   @Synchronized
   fun onDeviceOpened(): Boolean {
      opening = false
      if (released) return false
      deviceOpen = true
      return true
   }

   // --------------------------------------------------------------------
   // Side effect: the device reported closed (by us or after an error).
   // True when the thread should quit now: the rig was released and
   // nothing else is pending.
   // --------------------------------------------------------------------
   @Synchronized
   fun onDeviceClosed(): Boolean {
      opening = false
      deviceOpen = false
      return markQuitIfReleased()
   }

   // --------------------------------------------------------------------
   // Side effect: marks the rig released. False when it already was, so
   // the release work runs only once.
   // --------------------------------------------------------------------
   @Synchronized
   fun release(): Boolean {
      if (released) return false
      released = true
      return true
   }

   // --------------------------------------------------------------------
   // Side effect: the step the release work must take now (see
   // CloseStep). QUIT_THREAD is given at most once.
   // --------------------------------------------------------------------
   @Synchronized
   fun closeStep(): CloseStep = when {
      deviceOpen -> CloseStep.CLOSE_DEVICE
      opening -> CloseStep.WAIT
      markQuitIfReleased() -> CloseStep.QUIT_THREAD
      else -> CloseStep.WAIT
   }

   // --------------------------------------------------------------------
   // Side effect: records the quit. True only the first time, and only
   // once released with no device open or opening.
   // --------------------------------------------------------------------
   private fun markQuitIfReleased(): Boolean {
      if (!released || quit || opening || deviceOpen) return false
      quit = true
      return true
   }
}
// ===== end RigLifecycle =====
