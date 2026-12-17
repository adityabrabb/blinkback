// =======================================================================
// CameraHeadingTest.kt
// The back camera's direction from a rotation matrix: flat on a table,
// upright facing north or east, tilted up, and bad input.
// =======================================================================
package com.blinkback.app.sweep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class CameraHeadingTest {
   private val tol = 1e-3f

   // --------------------------------------------------------------------
   // A matrix whose device Z column is set; only that column matters.
   // --------------------------------------------------------------------
   private fun zColumn(east: Float, north: Float, up: Float) =
      FloatArray(9).also {
         it[2] = east
         it[5] = north
         it[8] = up
      }

   // --------------------------------------------------------------------
   // Flat screen-up (identity): the back camera looks at the floor.
   // --------------------------------------------------------------------
   @Test
   fun flatLooksDown() {
      val identity = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
      val s = CameraHeading.fromMatrix(identity, 5L)!!
      assertEquals(-90f, s.pitchDeg, tol)
      assertEquals(5L, s.timestampNs)
   }

   // --------------------------------------------------------------------
   // Upright, camera facing north: azimuth 0, level.
   // --------------------------------------------------------------------
   @Test
   fun uprightNorth() {
      val r = floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)
      val s = CameraHeading.fromMatrix(r, 0L)!!
      assertEquals(0f, s.azimuthDeg, tol)
      assertEquals(0f, s.pitchDeg, tol)
   }

   // --------------------------------------------------------------------
   // Upright, camera facing east: azimuth 90.
   // --------------------------------------------------------------------
   @Test
   fun uprightEast() {
      val r = floatArrayOf(0f, 0f, -1f, -1f, 0f, 0f, 0f, 1f, 0f)
      assertEquals(90f, CameraHeading.fromMatrix(r, 0L)!!.azimuthDeg, tol)
   }

   // --------------------------------------------------------------------
   // Camera tilted 30 degrees up toward the west: azimuth 270, pitch 30.
   // --------------------------------------------------------------------
   @Test
   fun tiltedUpWest() {
      val a = Math.toRadians(30.0)
      val r = zColumn(cos(a).toFloat(), 0f, -sin(a).toFloat())
      val s = CameraHeading.fromMatrix(r, 0L)!!
      assertEquals(270f, s.azimuthDeg, tol)
      assertEquals(30f, s.pitchDeg, tol)
   }

   // --------------------------------------------------------------------
   // Short or NaN matrices give no sample; out-of-range up is clamped.
   // --------------------------------------------------------------------
   @Test
   fun badInput() {
      assertNull(CameraHeading.fromMatrix(FloatArray(4), 0L))
      assertNull(CameraHeading.fromMatrix(zColumn(Float.NaN, 0f, 0f), 0L))
      val s = CameraHeading.fromMatrix(zColumn(0f, 0f, -1.0001f), 0L)!!
      assertEquals(90f, s.pitchDeg, tol)
   }

   // --------------------------------------------------------------------
   // Angles wrap into 0 until 360, including the float edge case.
   // --------------------------------------------------------------------
   @Test
   fun normaliseWraps() {
      assertEquals(350f, CameraHeading.normalise(-10f), tol)
      assertEquals(10f, CameraHeading.normalise(730f), tol)
      assertEquals(0f, CameraHeading.normalise(360f), 0f)
      val tiny = CameraHeading.normalise(-1e-6f)
      assertEquals(true, tiny >= 0f && tiny < 360f)
   }
}
// ===== end CameraHeadingTest =====
