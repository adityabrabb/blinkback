// =======================================================================
// CaptureRequestFactory.kt
// Builds the Camera2 capture requests: the same locked exposure, white
// balance and focus every frame, with only the torch changing between
// torch-on and torch-off requests. Thin Android wrapper over the plan
// made in ExposurePlanner.
// =======================================================================
package com.blinkback.app.camera

import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.view.Surface

// -----------------------------------------------------------------------
// Request builder for one open device.
//   reader    the ImageReader surface (vision frames), always a target
//   preview   optional on-screen preview surface
// -----------------------------------------------------------------------
class CaptureRequestFactory(
   private val device: CameraDevice,
   private val reader: Surface,
   private val preview: Surface?,
) {

   // --------------------------------------------------------------------
   // One request, or null if the device is closed or rejects it.
   //   locked        auto controls held (after settling)
   //   torch         FLASH_MODE_TORCH for this frame, else OFF
   //   triggerFocus  one-shot autofocus lock trigger (single capture
   //                 only, never repeated)
   // The preview is left out of torch-on frames unless
   // PREVIEW_ON_TORCH_FRAMES, so the screen does not flash.
   // --------------------------------------------------------------------
   fun build(
      settings: ExposureSettings,
      locked: Boolean,
      torch: Boolean,
      triggerFocus: Boolean = false,
   ): CaptureRequest? = try {
      val b = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
      b.addTarget(reader)
      val showPreview = !torch || CameraConstants.PREVIEW_ON_TORCH_FRAMES
      if (preview != null && showPreview) {
         b.addTarget(preview)
      }
      applyExposure(b, settings, locked)
      applyFocus(b, settings, triggerFocus)
      b.set(
         CaptureRequest.FLASH_MODE,
         if (torch) CameraMetadata.FLASH_MODE_TORCH
         else CameraMetadata.FLASH_MODE_OFF,
      )
      b.build()
   } catch (e: CameraAccessException) {
      null
   } catch (e: IllegalStateException) {
      null
   } catch (e: IllegalArgumentException) {
      null
   }

   // --------------------------------------------------------------------
   // Side effect on b: exposure and white balance. Manual: AE off with
   // the planned time and ISO. Auto: AE on (torch needs ON or OFF, not
   // an auto-flash mode), biased down, 50 Hz antibanding, and locked
   // once settled. Stabilisation is off so on and off frames line up.
   // --------------------------------------------------------------------
   private fun applyExposure(
      b: CaptureRequest.Builder,
      s: ExposureSettings,
      locked: Boolean,
   ) {
      b.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
      b.set(
         CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
         CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_OFF,
      )
      if (s.manual) {
         b.set(
            CaptureRequest.CONTROL_AE_MODE,
            CameraMetadata.CONTROL_AE_MODE_OFF,
         )
         b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, s.exposureNs)
         b.set(CaptureRequest.SENSOR_SENSITIVITY, s.iso)
         b.set(CaptureRequest.SENSOR_FRAME_DURATION, s.frameDurationNs)
      } else {
         b.set(
            CaptureRequest.CONTROL_AE_MODE,
            CameraMetadata.CONTROL_AE_MODE_ON,
         )
         b.set(
            CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,
            s.aeCompensationSteps,
         )
         b.set(
            CaptureRequest.CONTROL_AE_ANTIBANDING_MODE,
            CameraMetadata.CONTROL_AE_ANTIBANDING_MODE_50HZ,
         )
         b.set(CaptureRequest.CONTROL_AE_LOCK, locked)
      }
      b.set(
         CaptureRequest.CONTROL_AWB_MODE,
         CameraMetadata.CONTROL_AWB_MODE_AUTO,
      )
      b.set(CaptureRequest.CONTROL_AWB_LOCK, locked)
   }

   // --------------------------------------------------------------------
   // Side effect on b: focus. Fixed distance turns AF off and sets the
   // lens; continuous AF runs until a single trigger request locks it.
   // --------------------------------------------------------------------
   private fun applyFocus(
      b: CaptureRequest.Builder,
      s: ExposureSettings,
      trigger: Boolean,
   ) {
      when (s.focusMode) {
         FocusMode.FIXED_LENS -> Unit
         FocusMode.FIXED_DISTANCE -> {
            b.set(
               CaptureRequest.CONTROL_AF_MODE,
               CameraMetadata.CONTROL_AF_MODE_OFF,
            )
            b.set(CaptureRequest.LENS_FOCUS_DISTANCE, s.focusDiopters)
         }
         FocusMode.CONTINUOUS_THEN_LOCK -> {
            b.set(
               CaptureRequest.CONTROL_AF_MODE,
               CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
            )
            if (trigger) {
               b.set(
                  CaptureRequest.CONTROL_AF_TRIGGER,
                  CameraMetadata.CONTROL_AF_TRIGGER_START,
               )
            }
         }
      }
   }
}
// ===== end CaptureRequestFactory =====
