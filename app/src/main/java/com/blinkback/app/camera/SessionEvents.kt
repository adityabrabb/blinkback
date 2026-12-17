// =======================================================================
// SessionEvents.kt
// Turns one rig's device events into state changes in the session
// slot. Every change names the rig, so events from a rig that was
// replaced or closed are dropped by the slot instead of reviving old
// state or closing the new camera.
// =======================================================================
package com.blinkback.app.camera

import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.view.Surface

// -----------------------------------------------------------------------
//   slot       the session's slot
//   owner      the rig these events belong to
//   preview    optional preview surface, passed to the capture requests
//   settings   exposure plan to start with
// -----------------------------------------------------------------------
internal class SessionEvents(
   private val slot: SessionSlot<CameraRig>,
   private val owner: CameraRig,
   private val preview: Surface?,
   private val settings: ExposureSettings,
) : DeviceListener {

   // --------------------------------------------------------------------
   // Side effect: the rig takes the device; false (device gets closed)
   // when the rig was already released.
   // --------------------------------------------------------------------
   override fun onOpened(device: CameraDevice): Boolean =
      owner.adoptDevice(device)

   // --------------------------------------------------------------------
   // Side effect: wires the session and starts settling, or reports
   // ERROR if the stream would not start. Ignored for a stale rig.
   // --------------------------------------------------------------------
   override fun onReady(session: CameraCaptureSession) {
      slot.locked {
         if (slot.current() !== owner) return@locked
         val started = owner.attach(session, preview, settings, ::onLocked)
         if (started) {
            slot.setStateIf(owner, CameraState.OPENING, CameraState.SETTLING)
         } else {
            slot.fail(owner, "Camera stream did not start")
         }
      }
   }

   // --------------------------------------------------------------------
   // Side effect: reports ERROR with reason if this rig is still open.
   // --------------------------------------------------------------------
   override fun onFailed(reason: String) {
      slot.fail(owner, reason)
   }

   // --------------------------------------------------------------------
   // Side effect: lets the rig end its thread once released.
   // --------------------------------------------------------------------
   override fun onClosed() {
      owner.onDeviceClosed()
   }

   // --------------------------------------------------------------------
   // Side effect: settling ended; the camera is READY for bursts.
   // --------------------------------------------------------------------
   private fun onLocked(timedOut: Boolean) {
      slot.setStateIf(owner, CameraState.SETTLING, CameraState.READY) {
         it.copy(settleTimedOut = timedOut)
      }
   }
}
// ===== end SessionEvents =====
