// =======================================================================
// CaptureLoop.kt
// Runs the repeating capture on an open session: torch off while auto
// controls settle, then a lock, then either the steady idle request or
// a strobe burst. Every capture result's timestamp and torch flag is
// passed to the FrameGrabber so frames can be tagged.
// =======================================================================
package com.blinkback.app.camera

import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.os.Handler

// -----------------------------------------------------------------------
//   onLocked   called once on the camera thread when the controls lock;
//              the flag says whether it was by timeout
// -----------------------------------------------------------------------
class CaptureLoop(
   private val session: CameraCaptureSession,
   private val factory: CaptureRequestFactory,
   private val grabber: FrameGrabber,
   private val handler: Handler,
   initial: ExposureSettings,
   private val onLocked: (timedOut: Boolean) -> Unit,
) : StrobeTarget {
   private val tracker = SettleTracker()

   @Volatile
   private var locked = false

   // Exposure plan in use; change with apply().
   @Volatile
   var settings: ExposureSettings = initial
      private set

   private val callback = object : CameraCaptureSession.CaptureCallback() {
      override fun onCaptureCompleted(
         s: CameraCaptureSession,
         request: CaptureRequest,
         result: TotalCaptureResult,
      ) = onResult(request, result)
   }

   // --------------------------------------------------------------------
   // Side effect: starts the torch-off settling request. False if the
   // session refused it.
   // --------------------------------------------------------------------
   fun startSettling(): Boolean {
      locked = false
      tracker.reset()
      val request = factory.build(settings, locked = false, torch = false)
      if (request == null) return false
      return safely {
         session.setRepeatingRequest(request, callback, handler)
      }
   }

   // --------------------------------------------------------------------
   // Side effect: switches to new settings. When idle the new request
   // starts at once; during a burst it applies from the next one.
   // --------------------------------------------------------------------
   fun apply(newSettings: ExposureSettings, strobing: Boolean): Boolean {
      settings = newSettings
      return strobing || !locked || repeatIdle()
   }

   // --------------------------------------------------------------------
   // Side effect: repeats one request per pattern entry (torch on or off)
   // with the locked controls.
   // --------------------------------------------------------------------
   override fun repeatPattern(pattern: List<Boolean>): Boolean {
      if (!locked || pattern.isEmpty()) return false
      val burst = pattern.map {
         factory.build(settings, locked = true, torch = it) ?: return false
      }
      return safely { session.setRepeatingBurst(burst, callback, handler) }
   }

   // --------------------------------------------------------------------
   // Side effect: repeats the steady torch-off request.
   // --------------------------------------------------------------------
   override fun repeatIdle(): Boolean {
      val request = factory.build(settings, locked, torch = false)
         ?: return false
      return safely { session.setRepeatingRequest(request, callback, handler) }
   }

   // --------------------------------------------------------------------
   // Side effect: stops repeating; used before closing.
   // --------------------------------------------------------------------
   fun stop() {
      safely { session.stopRepeating() }
   }

   // --------------------------------------------------------------------
   // Tags the frame, then feeds the settle tracker until it locks.
   // --------------------------------------------------------------------
   private fun onResult(request: CaptureRequest, result: TotalCaptureResult) {
      val ts = result.get(CaptureResult.SENSOR_TIMESTAMP) ?: return
      val torch = request.get(CaptureRequest.FLASH_MODE) ==
         CameraMetadata.FLASH_MODE_TORCH
      grabber.onCaptureCompleted(ts, torch)
      if (locked) return
      if (tracker.onResult(isSettled(result)) == SettleStep.LOCK_NOW) lock()
   }

   // --------------------------------------------------------------------
   // Side effect: locks focus with a one-shot trigger (if autofocus),
   // then repeats the locked idle request and reports.
   // --------------------------------------------------------------------
   private fun lock() {
      locked = true
      if (settings.focusMode == FocusMode.CONTINUOUS_THEN_LOCK) {
         val trigger = factory.build(
            settings, locked = true, torch = false, triggerFocus = true,
         )
         if (trigger != null) {
            safely { session.capture(trigger, callback, handler) }
         }
      }
      repeatIdle()
      onLocked(tracker.timedOut)
   }

   // --------------------------------------------------------------------
   // True when auto exposure (unless manual) and white balance report
   // converged. A missing state counts as settled: LEGACY devices may
   // not report it, and the timeout still bounds the wait.
   // --------------------------------------------------------------------
   private fun isSettled(r: CaptureResult): Boolean {
      val ae = r.get(CaptureResult.CONTROL_AE_STATE)
      val awb = r.get(CaptureResult.CONTROL_AWB_STATE)
      val aeOk = settings.manual || ae == null ||
         ae == CameraMetadata.CONTROL_AE_STATE_CONVERGED ||
         ae == CameraMetadata.CONTROL_AE_STATE_FLASH_REQUIRED ||
         ae == CameraMetadata.CONTROL_AE_STATE_LOCKED
      val awbOk = awb == null ||
         awb == CameraMetadata.CONTROL_AWB_STATE_CONVERGED ||
         awb == CameraMetadata.CONTROL_AWB_STATE_LOCKED
      return aeOk && awbOk
   }

   // --------------------------------------------------------------------
   // Runs a session call; false instead of a crash if the session or
   // device was closed under us.
   // --------------------------------------------------------------------
   private inline fun safely(call: () -> Unit): Boolean = try {
      call()
      true
   } catch (e: CameraAccessException) {
      false
   } catch (e: IllegalStateException) {
      false
   } catch (e: IllegalArgumentException) {
      false
   }
}
// ===== end CaptureLoop =====
