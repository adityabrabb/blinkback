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
)
// ===== end CameraInfo =====
