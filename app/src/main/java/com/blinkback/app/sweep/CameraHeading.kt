// =======================================================================
// CameraHeading.kt
// Turns a rotation matrix into the direction the back camera faces.
// Android's own getOrientation() reports the azimuth of the phone's top
// edge and breaks down when the phone is held upright, which is exactly
// how a sweep holds it. The back camera looks along the phone's -Z
// axis, so its world direction is read straight from the matrix.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.sweep.SweepConstants.FULL_TURN_DEG
import com.blinkback.app.sweep.SweepConstants.ROTATION_MATRIX_SIZE
import kotlin.math.asin
import kotlin.math.atan2

// -----------------------------------------------------------------------
// Pure geometry on a 3x3 row-major rotation matrix R, where
// world = R * device, and world axes are (east, north, up).
// -----------------------------------------------------------------------
object CameraHeading {
   // ----- Matrix entries of the third column: the device Z axis in
   // ----- world coordinates.
   private const val Z_EAST = 2
   private const val Z_NORTH = 5
   private const val Z_UP = 8

   // --------------------------------------------------------------------
   // The camera's direction at timestampNs, or null when the matrix is
   // too short or holds NaN values.
   // --------------------------------------------------------------------
   fun fromMatrix(r: FloatArray, timestampNs: Long): OrientationSample? {
      if (r.size < ROTATION_MATRIX_SIZE) return null
      val east = -r[Z_EAST].toDouble()
      val north = -r[Z_NORTH].toDouble()
      val up = -r[Z_UP].toDouble()
      if (east.isNaN() || north.isNaN() || up.isNaN()) return null
      val azimuth = normalise(Math.toDegrees(atan2(east, north)).toFloat())
      val pitch = Math.toDegrees(asin(up.coerceIn(-1.0, 1.0))).toFloat()
      return OrientationSample(timestampNs, azimuth, pitch)
   }

   // --------------------------------------------------------------------
   // Wraps any angle into 0 until 360 degrees. A tiny negative angle
   // can round up to exactly 360 in float maths; that wraps to 0.
   // --------------------------------------------------------------------
   fun normalise(deg: Float): Float {
      val wrapped = deg % FULL_TURN_DEG
      val positive = if (wrapped < 0f) wrapped + FULL_TURN_DEG else wrapped
      return if (positive >= FULL_TURN_DEG) 0f else positive
   }
}
// ===== end CameraHeading =====
