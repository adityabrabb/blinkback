// =======================================================================
// DeviceOpener.kt
// Opens a Camera2 device and its capture session, and reports anything
// that goes wrong later (camera taken by another app, device error) as
// one failure callback, so the session never crashes on a lost camera.
// =======================================================================
package com.blinkback.app.camera

import android.annotation.SuppressLint
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.view.Surface

// -----------------------------------------------------------------------
// What the opener reports, always on the camera thread.
//   onOpened   the device is open; return false if it is no longer
//              wanted and the opener closes it at once
//   onReady    the capture session is up
//   onFailed   plain-words reason; the device is already being closed
//   onClosed   the device finished closing, for whatever reason
// -----------------------------------------------------------------------
interface DeviceListener {
   fun onOpened(device: CameraDevice): Boolean
   fun onReady(session: CameraCaptureSession)
   fun onFailed(reason: String)
   fun onClosed()
}

class DeviceOpener(
   private val manager: CameraManager,
   private val thread: CameraThread,
) {

   // --------------------------------------------------------------------
   // Side effect: starts opening camera id with outputs as targets.
   // Returns false (and calls nothing) if the open was refused at once.
   // The caller has already checked the CAMERA permission.
   // --------------------------------------------------------------------
   @SuppressLint("MissingPermission")
   fun open(
      id: String,
      outputs: List<Surface>,
      listener: DeviceListener,
   ): Boolean =
      try {
         val callback = deviceCallback(outputs, listener)
         manager.openCamera(id, callback, thread.handler)
         true
      } catch (e: CameraAccessException) {
         false
      } catch (e: SecurityException) {
         false
      } catch (e: IllegalArgumentException) {
         false
      }

   // --------------------------------------------------------------------
   // Device events: on open, hand the device over (or close it if
   // unwanted) and build the session; on loss or error, close the
   // device and report; pass the final close on.
   // --------------------------------------------------------------------
   private fun deviceCallback(
      outputs: List<Surface>,
      listener: DeviceListener,
   ) = object : CameraDevice.StateCallback() {
      override fun onOpened(device: CameraDevice) {
         if (!listener.onOpened(device)) {
            device.close()
         } else if (!createSession(device, outputs, listener)) {
            device.close()
            listener.onFailed("Could not start the camera stream")
         }
      }

      override fun onDisconnected(device: CameraDevice) {
         device.close()
         listener.onFailed("Another app took the camera")
      }

      override fun onError(device: CameraDevice, error: Int) {
         device.close()
         listener.onFailed("Camera error $error")
      }

      override fun onClosed(device: CameraDevice) {
         listener.onClosed()
      }
   }

   // --------------------------------------------------------------------
   // Side effect: asks the device for a capture session. False if the
   // request was refused at once; later failure is reported by callback.
   // --------------------------------------------------------------------
   private fun createSession(
      device: CameraDevice,
      outputs: List<Surface>,
      listener: DeviceListener,
   ): Boolean {
      val config = SessionConfiguration(
         SessionConfiguration.SESSION_REGULAR,
         outputs.map { OutputConfiguration(it) },
         thread.executor,
         sessionCallback(device, listener),
      )
      return try {
         device.createCaptureSession(config)
         true
      } catch (e: CameraAccessException) {
         false
      } catch (e: IllegalStateException) {
         false
      } catch (e: IllegalArgumentException) {
         false
      }
   }

   // --------------------------------------------------------------------
   // Session events: hand over on success, close and report on failure.
   // --------------------------------------------------------------------
   private fun sessionCallback(
      device: CameraDevice,
      listener: DeviceListener,
   ) = object : CameraCaptureSession.StateCallback() {
      override fun onConfigured(session: CameraCaptureSession) {
         listener.onReady(session)
      }

      override fun onConfigureFailed(session: CameraCaptureSession) {
         device.close()
         listener.onFailed("This camera refused the frame size")
      }
   }
}
// ===== end DeviceOpener =====
