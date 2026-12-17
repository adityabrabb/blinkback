// =======================================================================
// CameraStatus.kt
// What the camera session is doing, for the controller and the UI.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// Session life cycle.
//   CLOSED     nothing open
//   OPENING    device and capture session being set up
//   SETTLING   exposure, white balance and focus settling, torch off
//   READY      locked, torch off; a strobe burst may start
//   STROBING   a torch burst is playing
//   ERROR      failed; message says why. close() then open() to retry
// -----------------------------------------------------------------------
enum class CameraState { CLOSED, OPENING, SETTLING, READY, STROBING, ERROR }

// -----------------------------------------------------------------------
//   cameraId         open camera, empty when closed
//   frameSize        size of frames sent to the sink, null when closed
//   settings         exposure plan in use, null when closed
//   settleTimedOut   locked after a timeout instead of settling; the
//                    exposure may be off, worth showing as a hint
//   message          plain-words reason for ERROR, else empty
// -----------------------------------------------------------------------
data class CameraStatus(
   val state: CameraState,
   val cameraId: String = "",
   val frameSize: FrameSize? = null,
   val settings: ExposureSettings? = null,
   val settleTimedOut: Boolean = false,
   val message: String = "",
)

// -----------------------------------------------------------------------
// Frame counters for the sweep report.
//   fps          measured sensor frame rate
//   delivered    frames the sink took
//   dropped      frames dropped because the sink was busy
// -----------------------------------------------------------------------
data class FrameStats(val fps: Double, val delivered: Long, val dropped: Long)
// ===== end CameraStatus =====
