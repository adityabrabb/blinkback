// =======================================================================
// CameraCatalog.kt
// Lists the phone's cameras as plain CameraInfo: which way each faces,
// whether it has a torch, its Camera2 hardware level and whether it
// allows manual exposure. The glint check uses the back camera; the IR
// check uses this list to try front and back.
// Thin Android wrapper: all choosing happens in CameraChoice.
// =======================================================================
package com.blinkback.app.camera

import android.graphics.ImageFormat
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata

class CameraCatalog(private val manager: CameraManager) {

   // --------------------------------------------------------------------
   // Every camera Camera2 lists (logical ids). Empty if the camera
   // service fails; one unreadable camera is skipped, not fatal.
   // --------------------------------------------------------------------
   fun list(): List<CameraInfo> {
      val ids = try {
         manager.cameraIdList.toList()
      } catch (e: CameraAccessException) {
         emptyList()
      }
      return ids.mapNotNull { describe(it) }
   }

   // --------------------------------------------------------------------
   // One camera, or null when it cannot be read.
   // --------------------------------------------------------------------
   fun describe(id: String): CameraInfo? {
      val chars = try {
         manager.getCameraCharacteristics(id)
      } catch (e: CameraAccessException) {
         return null
      } catch (e: IllegalArgumentException) {
         return null
      }
      return toInfo(id, chars)
   }

   // --------------------------------------------------------------------
   // Reads the keys BlinkBack needs. Missing keys get safe defaults
   // (no torch, no manual control) so a check is skipped, not faked.
   // --------------------------------------------------------------------
   private fun toInfo(id: String, c: CameraCharacteristics): CameraInfo {
      val caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
      val manual = caps?.contains(
         CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR,
      ) ?: false
      val exposure =
         c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
      val iso = c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
      val afModes = c.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
      val comp = c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
      val step = c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)
      return CameraInfo(
         id = id,
         facing = facingOf(c.get(CameraCharacteristics.LENS_FACING)),
         hasFlash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false,
         hardwareLevel = levelOf(
            c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL),
         ),
         manualSensor = manual,
         exposureRangeNs = exposure?.let { it.lower..it.upper },
         isoRange = iso?.let { it.lower..it.upper },
         minFocusDiopters = c.get(
            CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE,
         ) ?: 0f,
         hasAutoFocus = afModes?.contains(
            CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
         ) ?: false,
         aeCompensationRange = comp?.let { it.lower..it.upper } ?: 0..0,
         aeCompensationStepEv = step?.toFloat() ?: 0f,
         yuvSizes = yuvSizes(c),
         focusCalibrated = isFocusCalibrated(c),
         aeFpsRanges = c.get(
            CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES,
         )?.map { it.lower..it.upper } ?: emptyList(),
         sensorDegrees = c.get(CameraCharacteristics.SENSOR_ORIENTATION)
            ?: DEFAULT_SENSOR_DEGREES,
         focalRatio = focalRatio(c),
         realtimeClock =
            c.get(CameraCharacteristics.SENSOR_INFO_TIMESTAMP_SOURCE) ==
               CameraMetadata.SENSOR_INFO_TIMESTAMP_SOURCE_REALTIME,
      )
   }

   // --------------------------------------------------------------------
   // Focal length over sensor width, or the typical value when either
   // is missing.
   // --------------------------------------------------------------------
   private fun focalRatio(c: CameraCharacteristics): Float {
      val focal = c.get(
         CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS,
      )?.firstOrNull() ?: return DEFAULT_FOCAL_RATIO
      val width = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
         ?.width ?: return DEFAULT_FOCAL_RATIO
      return if (focal > 0f && width > 0f) focal / width
      else DEFAULT_FOCAL_RATIO
   }

   // --------------------------------------------------------------------
   // True when focus distances are real diopters. Unknown counts as
   // uncalibrated, so the planner falls back to autofocus.
   // --------------------------------------------------------------------
   private fun isFocusCalibrated(c: CameraCharacteristics): Boolean {
      val cal = c.get(
         CameraCharacteristics.LENS_INFO_FOCUS_DISTANCE_CALIBRATION,
      ) ?: return false
      return cal !=
         CameraMetadata.LENS_INFO_FOCUS_DISTANCE_CALIBRATION_UNCALIBRATED
   }

   // --------------------------------------------------------------------
   // Sizes the YUV_420_888 output supports; empty when unknown.
   // --------------------------------------------------------------------
   private fun yuvSizes(c: CameraCharacteristics): List<FrameSize> {
      val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
      val sizes = map?.getOutputSizes(ImageFormat.YUV_420_888)
      return sizes?.map { FrameSize(it.width, it.height) } ?: emptyList()
   }

   // --------------------------------------------------------------------
   // Camera2 facing constant to Facing.
   // --------------------------------------------------------------------
   private fun facingOf(value: Int?): Facing = when (value) {
      CameraMetadata.LENS_FACING_BACK -> Facing.BACK
      CameraMetadata.LENS_FACING_FRONT -> Facing.FRONT
      CameraMetadata.LENS_FACING_EXTERNAL -> Facing.EXTERNAL
      else -> Facing.UNKNOWN
   }

   // --------------------------------------------------------------------
   // Camera2 hardware level constant to HardwareLevel.
   // --------------------------------------------------------------------
   private fun levelOf(value: Int?): HardwareLevel = when (value) {
      CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY ->
         HardwareLevel.LEGACY
      CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED ->
         HardwareLevel.LIMITED
      CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> HardwareLevel.FULL
      CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> HardwareLevel.LEVEL_3
      CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL ->
         HardwareLevel.EXTERNAL
      else -> HardwareLevel.UNKNOWN
   }
}
// ===== end CameraCatalog =====
