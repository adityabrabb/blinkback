// =======================================================================
// CoverageTrackerTest.kt
// One turn at a viewpoint: a slow circle reaches the goal; a fast spin
// buzzes once and does not count as coverage; reset starts over.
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
   private fun turn(t: CoverageTracker, degPerS: Float, degrees: Float) =
      buildList {
         val perStep = degPerS * stepNs / SweepConstants.NS_PER_SECOND
         val n = (degrees / perStep).toInt()
         for (i in 0..n) {
            add(t.add(OrientationSample(i * stepNs, i * perStep, 0f)))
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
