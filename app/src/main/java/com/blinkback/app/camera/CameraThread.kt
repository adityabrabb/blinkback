// =======================================================================
// CameraThread.kt
// The background thread every Camera2 callback runs on, so camera work
// never blocks the UI. Also offers it as an Executor (for
// SessionConfiguration) and as a Delayer (for the strobe stop timer).
// =======================================================================
package com.blinkback.app.camera

import android.os.Handler
import android.os.HandlerThread
import java.util.concurrent.Executor

// -----------------------------------------------------------------------
// Side effect on construction: starts a thread named name.
// -----------------------------------------------------------------------
class CameraThread(name: String = CameraConstants.CAMERA_THREAD_NAME) {
   private val thread = HandlerThread(name).apply { start() }

   // Posts work to the camera thread.
   val handler = Handler(thread.looper)

   // Runs work on the camera thread; dropped silently after quit().
   val executor = Executor { task -> handler.post(task) }

   // Strobe stop timer on the camera thread.
   val delayer = Delayer { delayMs, task ->
      val runnable = Runnable { task() }
      handler.postDelayed(runnable, delayMs)
      return@Delayer { handler.removeCallbacks(runnable) }
   }

   // --------------------------------------------------------------------
   // Side effect: lets queued work finish, then ends the thread.
   // --------------------------------------------------------------------
   fun quit() {
      thread.quitSafely()
   }
}
// ===== end CameraThread =====
