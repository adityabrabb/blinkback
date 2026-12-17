// =======================================================================
// SessionCaptureTarget.kt
// Camera2 side of CaptureTarget: builds requests with the factory,
// sends them to the session, and turns every capture result into a
// torch tag for the FrameGrabber plus an auto-state report for the
// capture loop. Thin Android wrapper; decisions live in CaptureLoop.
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
//   handler    camera thread that receives capture results
//   listener   gets each result's auto state; set once the loop exists
// -----------------------------------------------------------------------
class SessionCaptureTarget(
   private val session: CameraCaptureSession,
   private val factory: CaptureRequestFactory,
   private val grabber: FrameGrabber,
   private val handler: Handler,
) : CaptureTarget {

   @Volatile
   var listener: AutoStateListener? = null

   private val callback = object : CameraCaptureSession.CaptureCallback() {
      override fun onCaptureCompleted(
         s: CameraCaptureSession,
         request: CaptureRequest,
         result: TotalCaptureResult,
      ) = onResult(request, result)
   }

   // --------------------------------------------------------------------
   // Side effect: repeats one request.
   // --------------------------------------------------------------------
   override fun repeat(spec: RequestSpec): Boolean {
      val request = factory.build(spec) ?: return false
      return safely { session.setRepeatingRequest(request, callback, handler) }
   }

   // --------------------------------------------------------------------
   // Side effect: repeats the requests in order.
   // --------------------------------------------------------------------
   override fun repeatBurst(specs: List<RequestSpec>): Boolean {
      if (specs.isEmpty()) return false
      val burst = specs.map { factory.build(it) ?: return false }
      return safely { session.setRepeatingBurst(burst, callback, handler) }
   }

   // --------------------------------------------------------------------
   // Side effect: sends one request once, ahead of the repeating one.
   // --------------------------------------------------------------------
   override fun captureOnce(spec: RequestSpec): Boolean {
      val request = factory.build(spec) ?: return false
      return safely { session.capture(request, callback, handler) }
   }

   // --------------------------------------------------------------------
   // Side effect: stops repeating; harmless on a closed session.
   // --------------------------------------------------------------------
   override fun stopRepeating() {
      safely { session.stopRepeating() }
   }

   // --------------------------------------------------------------------
   // Side effect: tags the frame, then reports the auto state.
   // --------------------------------------------------------------------
   private fun onResult(request: CaptureRequest, result: TotalCaptureResult) {
      val ts = result.get(CaptureResult.SENSOR_TIMESTAMP) ?: return
      val torch = request.get(CaptureRequest.FLASH_MODE) ==
         CameraMetadata.FLASH_MODE_TORCH
      grabber.onCaptureCompleted(ts, torch)
      listener?.onAutoState(aeSettled(result), awbSettled(result))
   }

   // --------------------------------------------------------------------
   // True when auto exposure reports converged, locked or flash
   // needed, or reports nothing.
   // --------------------------------------------------------------------
   private fun aeSettled(r: CaptureResult): Boolean {
      val ae = r.get(CaptureResult.CONTROL_AE_STATE) ?: return true
      return ae == CameraMetadata.CONTROL_AE_STATE_CONVERGED ||
         ae == CameraMetadata.CONTROL_AE_STATE_FLASH_REQUIRED ||
         ae == CameraMetadata.CONTROL_AE_STATE_LOCKED
   }

   // --------------------------------------------------------------------
   // True when white balance reports converged or locked, or nothing.
   // --------------------------------------------------------------------
   private fun awbSettled(r: CaptureResult): Boolean {
      val awb = r.get(CaptureResult.CONTROL_AWB_STATE) ?: return true
      return awb == CameraMetadata.CONTROL_AWB_STATE_CONVERGED ||
         awb == CameraMetadata.CONTROL_AWB_STATE_LOCKED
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
// ===== end SessionCaptureTarget =====
