// =======================================================================
// CoverageTrackerTest.kt
// One turn at a viewpoint: a slow circle reaches the goal; a fast spin
// buzzes once and does not count as coverage; steep aim or tremor
// near vertical cannot fake a turn; reset starts over.
// =======================================================================
package com.blinkback.app.sweep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverageTrackerTest {
   private val stepNs = 50_000_000L   // 20 Hz samples

   // --------------------------------------------------------------------
   // Feeds a level turn; returns every update.
   // --------------------------------------------------------------------
   private fun turn(
      t: CoverageTracker,
      degPerS: Float,
      degrees: Float,
      pitch: Float = 0f,
   ) = buildList {
      val perStep = degPerS * stepNs / SweepConstants.NS_PER_SECOND
      val n = (degrees / perStep).toInt()
      for (i in 0..n) {
         add(t.add(OrientationSample(i * stepNs, i * perStep, pitch)))
      }
   }

   // --------------------------------------------------------------------
   // A slow full circle covers every column and reaches the goal.
   // --------------------------------------------------------------------
   @Test
   fun slowCircleReachesGoal() {
      val t = CoverageTracker()
      val updates = turn(t, 20f, 360f)
      assertTrue(updates.last().goalReached)
      assertEquals(1f, updates.last().turnCoverage, 0f)
      assertTrue(updates.none { it.tooFast })
   }

   // --------------------------------------------------------------------
   // A half circle is half the goal's way: not reached.
   // --------------------------------------------------------------------
   @Test
   fun halfCircleNotEnough() {
      val t = CoverageTracker()
      val last = turn(t, 20f, 180f).last()
      assertFalse(last.goalReached)
      assertEquals(13f / 24, last.turnCoverage, 1e-6f)
   }

   // --------------------------------------------------------------------
   // A fast spin buzzes exactly once and barely counts as coverage.
   // --------------------------------------------------------------------
   @Test
   fun fastSpinBuzzesOnceAndIsNotCounted() {
      val t = CoverageTracker()
      val updates = turn(t, 90f, 360f)
      assertEquals(1, updates.count { it.startedTooFast })
      assertTrue(updates.last().tooFast)
      assertTrue(updates.last().turnCoverage < 0.2f)
      assertFalse(updates.last().goalReached)
   }

   // --------------------------------------------------------------------
   // A slow circle aimed at the floor or the ceiling never reaches the
   // goal: it does not face the walls.
   // --------------------------------------------------------------------
   @Test
   fun steepCircleNeverReachesGoal() {
      for (pitch in listOf(-85f, 80f)) {
         val last = turn(CoverageTracker(), 20f, 360f, pitch).last()
         assertFalse(last.tooFast)
         assertFalse(last.goalReached)
         assertEquals(0f, last.turnCoverage, 0f)
      }
   }

   // --------------------------------------------------------------------
   // Phone held flat, camera at the floor: tremor swings the azimuth
   // through every column while the true motion stays tiny. None of it
   // counts towards the turn.
   // --------------------------------------------------------------------
   @Test
   fun tremorNearVerticalCountsNothing() {
      val t = CoverageTracker()
      var last = t.current()
      for (i in 0 until 200) {
         val az = (i * 37 % 360).toFloat()
         last = t.add(OrientationSample(i * stepNs, az, -89.5f))
      }
      assertEquals(0f, last.turnCoverage, 0f)
      assertFalse(last.goalReached)
   }

   // --------------------------------------------------------------------
   // Reset clears coverage and speed; current() adds nothing.
   // --------------------------------------------------------------------
   @Test
   fun resetStartsOver() {
      val t = CoverageTracker()
      turn(t, 20f, 360f)
      t.reset()
      val now = t.current()
      assertEquals(0f, now.turnCoverage, 0f)
      assertEquals(0f, now.degPerSecond, 0f)
      assertFalse(now.startedTooFast)
      assertFalse(t.isMarked(0, 4))
   }
}
// ===== end CoverageTrackerTest =====
