// =====================================================================
// TurnMeter.kt
// Joins the rotation history and the camera's geometry: how much of a
// move between two frames came from turning the phone in place.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.LumaFrame
import com.blinkback.app.core.PixelShift
import com.blinkback.app.sweep.RotationHistory
import com.blinkback.app.vision.CameraView
import com.blinkback.app.vision.TurnShift

// ---------------------------------------------------------------------
//   focalRatio      focal length / sensor width of the open camera
//   sensorDegrees   its SENSOR_ORIENTATION
//   clockOffsetNs   added to frame times to match the rotation sensor's
// ---------------------------------------------------------------------
class TurnMeter(private val history: RotationHistory) {
   @Volatile var focalRatio = 0f
   @Volatile var sensorDegrees = 0
   @Volatile var clockOffsetNs = 0L

   // -----------------------------------------------------------------
   // Shift of the glint's spot caused by turning alone, or null when
   // the rotation at either frame is not known.
   fun between(b: LumaFrame, a: LumaFrame, c: Candidate): PixelShift? {
      val from = history.at(b.timestampNs + clockOffsetNs) ?: return null
      val to = history.at(a.timestampNs + clockOffsetNs) ?: return null
      val view = CameraView(focalRatio * b.width, sensorDegrees)
      return TurnShift.predict(from, to, c.x, c.y, b.width, b.height, view)
   }
}
// ===== end TurnMeter =====
