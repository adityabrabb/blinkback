// =======================================================================
// TurnSpeedTest.kt
// Angular speed and the "too fast" flag: great-circle angles (including
// across north and near straight up), slow and fast turns, hysteresis,
// and timestamps that jump.
// =======================================================================
package com.blinkback.app.sweep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnSpeedTest {
   private val stepNs = 50_000_000L   // 20 Hz samples

   // --------------------------------------------------------------------
   // Feeds a level turn at degPerS for n samples, starting at t0.
   // --------------------------------------------------------------------
   private fun turn(s: TurnSpeed, degPerS: Float, n: Int, t0: Long = 0L) {
      val perStep = degPerS * stepNs / SweepConstants.NS_PER_SECOND
      for (i in 0 until n) {
         s.update(OrientationSample(t0 + i * stepNs, i * perStep, 0f))
      }
   }

   // --------------------------------------------------------------------
   // Angles: same direction, a quarter turn, across north, near the pole.
   // --------------------------------------------------------------------
   @Test
   fun greatCircleAngles() {
      fun a(az: Float, p: Float) = OrientationSample(0L, az, p)
      assertEquals(0f, TurnSpeed.angleBetween(a(10f, 5f), a(10f, 5f)), 0.01f)
      assertEquals(90f, TurnSpeed.angleBetween(a(0f, 0f), a(90f, 0f)), 0.01f)
      assertEquals(2f, TurnSpeed.angleBetween(a(359f, 0f), a(1f, 0f)), 0.01f)
      assertEquals(2f, TurnSpeed.angleBetween(a(0f, 89f), a(180f, 89f)), 0.01f)
   }

   // --------------------------------------------------------------------
   // A 12-second circle (30 deg/s limit) at 20 deg/s never buzzes.
   // --------------------------------------------------------------------
   @Test
   fun slowTurnIsFine() {
      val s = TurnSpeed()
      turn(s, 20f, 100)
      assertFalse(s.tooFast)
      assertEquals(20f, s.degPerSecond(), 0.5f)
   }

   // --------------------------------------------------------------------
   // A fast spin sets the flag; it stays set between 80 and 100 % of
   // the limit and clears below 80 %.
   // --------------------------------------------------------------------
   @Test
   fun fastTurnWithHysteresis() {
      val s = TurnSpeed()
      turn(s, 90f, 20)
      assertTrue(s.tooFast)
      turn(s, 27f, 100, t0 = 10_000_000_000L)
      assertTrue("27 deg/s is above 80 % of 30", s.tooFast)
      turn(s, 15f, 100, t0 = 20_000_000_000L)
      assertFalse(s.tooFast)
   }

   // --------------------------------------------------------------------
   // Gaps, repeats, backwards time and invalid samples give no speed.
   // --------------------------------------------------------------------
   @Test
   fun badTimingIgnored() {
      val s = TurnSpeed()
      s.update(OrientationSample(0L, 0f, 0f))
      s.update(OrientationSample(1_000_000_000L, 180f, 0f))   // 1 s gap
      s.update(OrientationSample(1_000_000_000L, 90f, 0f))    // repeat
      s.update(OrientationSample(900_000_000L, 0f, 0f))       // backwards
      s.update(OrientationSample(950_000_000L, Float.NaN, 0f))
      assertEquals(0f, s.degPerSecond(), 0f)
      assertFalse(s.tooFast)
   }

   // --------------------------------------------------------------------
   // Reset clears speed and flag.
   // --------------------------------------------------------------------
   @Test
   fun resetClears() {
      val s = TurnSpeed()
      turn(s, 120f, 10)
      s.reset()
      assertFalse(s.tooFast)
      assertEquals(0f, s.degPerSecond(), 0f)
   }
}
// ===== end TurnSpeedTest =====
