// =======================================================================
// TurnShift.kt
// How far a still point moves in the picture when the phone only turns.
// Turning in place moves the whole picture but not the torch, so glare
// stays put on its object just like a lens does. Taking this part away
// from the measured move leaves the part that came from truly moving
// the phone, which is the only part the step-aside test may count.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.PixelShift
import kotlin.math.cos
import kotlin.math.sin

// -----------------------------------------------------------------------
// How the back camera sees.
//   focalPx         focal length in frame pixels
//   sensorDegrees   clockwise turn that makes the frame upright
// -----------------------------------------------------------------------
data class CameraView(val focalPx: Float, val sensorDegrees: Int)

// -----------------------------------------------------------------------
// Pure pinhole geometry. Rotation matrices are 3x3 row-major with
// world = R * device; device axes are x right, y up, z out of the screen,
// so the back camera looks along -z.
// -----------------------------------------------------------------------
object TurnShift {
   private const val SIDE = 3

   // --------------------------------------------------------------------
   // Shift of the frame point (x, y) caused by the turn from rBefore to
   // rAfter, or null when the point ends up behind the camera or the
   // input is unusable.
   // --------------------------------------------------------------------
   fun predict(
      rBefore: FloatArray,
      rAfter: FloatArray,
      x: Float,
      y: Float,
      width: Int,
      height: Int,
      view: CameraView,
   ): PixelShift? {
      val size = SIDE * SIDE
      if (rBefore.size < size || rAfter.size < size) return null
      if (!(view.focalPx > 0f)) return null
      val angle = Math.toRadians(view.sensorDegrees.toDouble())
      val c = cos(angle)
      val s = sin(angle)
      val px = x - width / 2.0
      val py = y - height / 2.0
      // ----- Frame point turned upright, then as a device-axis ray.
      val ray = doubleArrayOf(
         px * c - py * s, -(px * s + py * c), -view.focalPx.toDouble(),
      )
      val seen = toDevice(rAfter, toWorld(rBefore, ray))
      val depth = -seen[2]
      if (!(depth > 0.0)) return null
      val u = seen[0] / depth * view.focalPx
      val v = -seen[1] / depth * view.focalPx
      // ----- Back from upright to frame axes.
      val dx = (u * c + v * s - px).toFloat()
      val dy = (-u * s + v * c - py).toFloat()
      return if (dx.isFinite() && dy.isFinite()) PixelShift(dx, dy) else null
   }

   // ----- R * d
   private fun toWorld(r: FloatArray, d: DoubleArray) =
      DoubleArray(SIDE) { i ->
         (0 until SIDE).sumOf { r[i * SIDE + it] * d[it] }
      }

   // ----- R transposed * w (the inverse of a rotation)
   private fun toDevice(r: FloatArray, w: DoubleArray) =
      DoubleArray(SIDE) { i ->
         (0 until SIDE).sumOf { r[it * SIDE + i] * w[it] }
      }
}
// ===== end TurnShift =====
