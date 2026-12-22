// =======================================================================
// CameraInfo.kt
// Plain description of one camera, read once from Camera2 by
// CameraCatalog. No Android types, so choosing a camera, a frame size
// and an exposure plan can all be unit-tested on the computer.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// Which way a camera faces. The IR check may pick the front camera
// because many phones filter infrared less on it.
// -----------------------------------------------------------------------
enum class Facing { BACK, FRONT, EXTERNAL, UNKNOWN }

// -----------------------------------------------------------------------
// Camera2 hardware level. Below FULL, per-frame control of the torch
// is not guaranteed, so the strobe timing must be measured, not assumed.
// -----------------------------------------------------------------------
enum class HardwareLevel { LEGACY, LIMITED, FULL, LEVEL_3, EXTERNAL, UNKNOWN }

// -----------------------------------------------------------------------
// A frame size in pixels.
// -----------------------------------------------------------------------
data class FrameSize(val width: Int, val height: Int) {
   val area: Long get() = width.toLong() * height.toLong()
}

// -----------------------------------------------------------------------
// One camera as BlinkBack needs to know it.
//   id                    Camera2 id (logical camera)
//   hasFlash              a torch sits beside this lens
//   manualSensor          exposure time and ISO can be set directly
//   exposureRangeNs       allowed exposure times, null when unknown
//   isoRange              allowed ISO values, null when unknown
//   minFocusDiopters      closest focus as 1 / metres; 0 = fixed focus
//   hasAutoFocus          continuous autofocus is offered
//   aeCompensationRange   exposure compensation steps allowed
//   aeCompensationStepEv  EV per compensation step
//   yuvSizes              sizes the YUV_420_888 output supports
//   focusCalibrated       lens focus distances are real diopters
//                         (APPROXIMATE or CALIBRATED). When false, only
//                         0 (infinity) and minFocusDiopters mean
//                         anything, so a fixed 1 m focus is not possible
//   aeFpsRanges           frame-rate ranges auto exposure accepts
//   sensorDegrees         sensor rotation from the phone's natural
//                         orientation (0, 90, 180 or 270)
//   focalRatio            focal length / sensor width; how much the
//                         picture moves when the phone turns
//   realtimeClock         frame times use the same clock as the motion
//                         sensors
// Defaults are the safe "not offered" values.
// -----------------------------------------------------------------------
data class CameraInfo(
   val id: String,
   val facing: Facing,
   val hasFlash: Boolean,
   val hardwareLevel: HardwareLevel,
   val manualSensor: Boolean,
   val exposureRangeNs: LongRange?,
   val isoRange: IntRange?,
   val minFocusDiopters: Float,
   val hasAutoFocus: Boolean,
   val aeCompensationRange: IntRange,
   val aeCompensationStepEv: Float,
   val yuvSizes: List<FrameSize>,
   val focusCalibrated: Boolean = false,
   val aeFpsRanges: List<IntRange> = emptyList(),
   val sensorDegrees: Int = DEFAULT_SENSOR_DEGREES,
   val focalRatio: Float = DEFAULT_FOCAL_RATIO,
   val realtimeClock: Boolean = true,
)

const val DEFAULT_SENSOR_DEGREES = 90   // back camera on most phones
const val DEFAULT_FOCAL_RATIO = 0.75f   // about 67 degrees wide, typical
// ===== end CameraInfo =====
