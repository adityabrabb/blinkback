// =======================================================================
// TurnShiftTest.kt
// Turning the phone must move the picture the right way and by the right
// amount, for the usual sideways sensor and for an upright one.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.PixelShift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

class TurnShiftTest {
   private val rad = Math.toRadians(5.0)
   private val move = (FOCAL * tan(rad)).toFloat()

   // ----- Phone upright, camera facing north: device x is east, y is up
   // ----- and z (out of the screen) is south.
   private val north = floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)

   // ----- The same phone turned right (towards east) by 5 degrees.
   private val right = run {
      val c = cos(rad).toFloat()
      val s = sin(rad).toFloat()
      floatArrayOf(c, 0f, -s, -s, 0f, -c, 0f, 1f, 0f)
   }

   // ----- The same phone tilted up by 5 degrees.
   private val up = run {
      val c = cos(rad).toFloat()
      val s = sin(rad).toFloat()
      floatArrayOf(1f, 0f, 0f, 0f, -s, -c, 0f, c, -s)
   }

   private fun centre(to: FloatArray, deg: Int): PixelShift =
      TurnShift.predict(
         north, to, W / 2f, H / 2f, W, H, CameraView(FOCAL, deg),
      )!!

   @Test
   fun noTurnNoShift() {
      val s = centre(north, 90)
      assertEquals(0f, s.length, 0.01f)
   }

   // Upright frame: turning right slides the picture left.
   @Test
   fun turningRightMovesAnUprightPictureLeft() {
      val s = centre(right, 0)
      assertEquals(-move, s.dx, 0.1f)
      assertEquals(0f, s.dy, 0.1f)
   }

   // Tilting up slides the picture down.
   @Test
   fun tiltingUpMovesAnUprightPictureDown() {
      val s = centre(up, 0)
      assertEquals(0f, s.dx, 0.1f)
      assertEquals(move, s.dy, 0.1f)
   }

   // A 90 degree sensor: upright x is minus frame y, upright y is frame
   // x (the same rule OverlayMapper draws rings with).
   @Test
   fun sidewaysSensorSwapsTheAxes() {
      val r = centre(right, 90)
      assertEquals(0f, r.dx, 0.1f)
      assertEquals(move, r.dy, 0.1f)
      val t = centre(up, 90)
      assertEquals(move, t.dx, 0.1f)
      assertEquals(0f, t.dy, 0.1f)
   }

   @Test
   fun badInputGivesNull() {
      val v = CameraView(FOCAL, 90)
      assertNull(TurnShift.predict(FloatArray(4), north, 1f, 1f, W, H, v))
      assertNull(
         TurnShift.predict(north, north, 1f, 1f, W, H, CameraView(0f, 90)),
      )
   }

   private companion object {
      const val W = 640
      const val H = 480
      const val FOCAL = 480f
   }
}
// ===== end TurnShiftTest =====
