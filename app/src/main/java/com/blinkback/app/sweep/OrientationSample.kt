// =======================================================================
// OrientationSample.kt
// Where the back camera pointed at one moment. Plain numbers, so the
// coverage maths can be tested without a phone.
// =======================================================================
package com.blinkback.app.sweep

// -----------------------------------------------------------------------
//   timestampNs   sensor time, nanoseconds (any monotonic base)
//   azimuthDeg    direction of the camera around the turn, 0 until 360;
//                 0 is north, or a fixed start direction when the
//                 compass-free sensor is used
//   pitchDeg      elevation of the camera, -90 (floor) .. 90 (ceiling)
// -----------------------------------------------------------------------
data class OrientationSample(
   val timestampNs: Long,
   val azimuthDeg: Float,
   val pitchDeg: Float,
) {
   // --------------------------------------------------------------------
   // False for NaN or infinite angles, which a sensor glitch can give;
   // such samples must not mark coverage or set off the speed buzz.
   // --------------------------------------------------------------------
   fun isValid(): Boolean = azimuthDeg.isFinite() && pitchDeg.isFinite()
}
// ===== end OrientationSample =====
