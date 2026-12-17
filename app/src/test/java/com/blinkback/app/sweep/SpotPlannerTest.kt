// =======================================================================
// SpotPlannerTest.kt
// The rule-based sweep agent: where it starts, how it reacts to each
// event, that a find stops the sweep, that a stubborn lens-like glint
// cannot stall it, and that every decision is logged with a reason.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.RoomKind
import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotPlannerTest {

   // --------------------------------------------------------------------
   // Feeds the same event n times.
   // --------------------------------------------------------------------
   private fun repeatEvent(s: PlannerState, e: PlanEvent, n: Int) =
      (1..n).fold(s) { acc, _ -> SpotPlanner.advance(acc, e) }

   // --------------------------------------------------------------------
   // A hotel sweep opens at the bed, every step pending, one START.
   // --------------------------------------------------------------------
   @Test
   fun hotelStartsAtBedWithReason() {
      val s = SpotPlanner.start(RoomKind.HOTEL_ROOM)
      assertEquals(Spot.BED, s.currentSpot()?.spot)
      assertTrue(s.steps.all { it.outcome == StepOutcome.PENDING })
      assertTrue(s.steps.all { it.instruction.isNotBlank() })
      assertEquals(1, s.log.size)
      assertEquals(Decision.START, s.log[0].decision)
      assertNull(s.log[0].event)
      assertEquals(
         "first: bed, because you sleep and change there",
         s.log[0].reason,
      )
   }

   // --------------------------------------------------------------------
   // In a washroom, the mirror comes after the toilet "because it
   // faces the shower", and finished turns are marked CLEAR.
   // --------------------------------------------------------------------
   @Test
   fun coverageMovesOnWithReason() {
      val start = SpotPlanner.start(RoomKind.WASHROOM)
      val s = repeatEvent(start, PlanEvent.COVERAGE_REACHED, 2)
      assertEquals(Spot.MIRROR, s.currentSpot()?.spot)
      assertEquals(StepOutcome.CLEAR, s.steps[0].outcome)
      assertEquals(StepOutcome.CLEAR, s.steps[1].outcome)
      val last = s.lastDecision()!!
      assertEquals(Decision.NEXT_SPOT, last.decision)
      assertEquals(PlanEvent.COVERAGE_REACHED, last.event)
      assertEquals(
         "turn covered at toilet; next: mirror, because it faces the shower",
         last.reason,
      )
   }

   // --------------------------------------------------------------------
   // First lens-like glint: stay and re-check. Second: hand it to the
   // user, mark the step, move on and reset the re-check count.
   // --------------------------------------------------------------------
   @Test
   fun lensLikeRechecksOnceThenMovesOn() {
      val start = SpotPlanner.start(RoomKind.TRIAL_ROOM)
      val once = SpotPlanner.advance(start, PlanEvent.LENS_LIKE)
      assertEquals(0, once.current)
      assertEquals(1, once.rechecks)
      assertEquals(Decision.RECHECK, once.lastDecision()?.decision)
      assertEquals(StepOutcome.PENDING, once.steps[0].outcome)

      val twice = SpotPlanner.advance(once, PlanEvent.LENS_LIKE)
      assertEquals(1, twice.current)
      assertEquals(0, twice.rechecks)
      assertEquals(StepOutcome.LENS_LIKE, twice.steps[0].outcome)
      assertEquals(PlanReasons.NOTE_CHECK_BY_HAND, twice.steps[0].note)
      assertEquals(Decision.NEXT_SPOT, twice.lastDecision()?.decision)
   }

   // --------------------------------------------------------------------
   // A glint that slid away on re-check: the turn still ends CLEAR.
   // --------------------------------------------------------------------
   @Test
   fun recheckThenCoverageIsClear() {
      val start = SpotPlanner.start(RoomKind.HOTEL_ROOM)
      val s = SpotPlanner.advance(
         SpotPlanner.advance(start, PlanEvent.LENS_LIKE),
         PlanEvent.COVERAGE_REACHED,
      )
      assertEquals(StepOutcome.CLEAR, s.steps[0].outcome)
      assertEquals(0, s.rechecks)
   }

   // --------------------------------------------------------------------
   // A find stops the sweep at once; the rest stays PENDING (not swept)
   // and later events change nothing.
   // --------------------------------------------------------------------
   @Test
   fun foundStopsSweep() {
      val start = SpotPlanner.start(RoomKind.HOTEL_ROOM)
      val atShower = SpotPlanner.advance(start, PlanEvent.COVERAGE_REACHED)
      val s = SpotPlanner.advance(atShower, PlanEvent.FOUND)
      assertTrue(s.finished)
      assertNull(s.currentSpot())
      assertEquals(StepOutcome.FOUND, s.steps[1].outcome)
      assertTrue(s.steps.drop(2).all { it.outcome == StepOutcome.PENDING })
      val last = s.lastDecision()!!
      assertEquals(Decision.STOP_FOUND, last.decision)
      assertEquals(Spot.SHOWER, last.spot)
      assertTrue(last.reason.contains("call 112"))
      assertSame(s, SpotPlanner.advance(s, PlanEvent.COVERAGE_REACHED))
   }

   // --------------------------------------------------------------------
   // Skipping is logged as the user's choice and marked SKIPPED.
   // --------------------------------------------------------------------
   @Test
   fun skipMarksStep() {
      val start = SpotPlanner.start(RoomKind.PG_OR_HOSTEL)
      val s = SpotPlanner.advance(start, PlanEvent.USER_SKIPPED)
      assertEquals(StepOutcome.SKIPPED, s.steps[0].outcome)
      assertEquals(PlanReasons.NOTE_SKIPPED, s.steps[0].note)
      assertTrue(s.lastDecision()!!.reason.startsWith("you skipped bed"))
   }

   // --------------------------------------------------------------------
   // Too bright and too fast keep the user at the spot with a cue.
   // --------------------------------------------------------------------
   @Test
   fun cuesKeepSpot() {
      val start = SpotPlanner.start(RoomKind.HOTEL_ROOM)
      val bright = SpotPlanner.advance(start, PlanEvent.TOO_BRIGHT)
      val fast = SpotPlanner.advance(bright, PlanEvent.TOO_FAST)
      assertEquals(0, fast.current)
      assertEquals(StepOutcome.PENDING, fast.steps[0].outcome)
      assertEquals(Decision.DIM_LIGHTS, fast.log[1].decision)
      assertEquals(Decision.SLOW_DOWN, fast.log[2].decision)
      assertTrue(fast.log[2].reason.contains("12 seconds"))
   }

   // --------------------------------------------------------------------
   // Covering every spot ends with DONE, counts, and no safe claim.
   // --------------------------------------------------------------------
   @Test
   fun fullSweepEndsDone() {
      val start = SpotPlanner.start(RoomKind.TRIAL_ROOM)
      val n = start.plan.size
      val s = repeatEvent(start, PlanEvent.COVERAGE_REACHED, n)
      assertTrue(s.finished)
      assertNull(s.currentStep())
      val last = s.lastDecision()!!
      assertEquals(Decision.DONE, last.decision)
      assertEquals(n, last.stepIndex)
      assertNull(last.spot)
      assertTrue(last.reason.contains("$n of $n spots checked clear"))
      assertFalse(last.reason.contains("room is safe"))
      assertEquals((0..n).toList(), s.log.map { it.seq })
   }

   // --------------------------------------------------------------------
   // Coverage is clamped, never goes down, and ignores NaN.
   // --------------------------------------------------------------------
   @Test
   fun coverageClampsAndNeverDrops() {
      var s = SpotPlanner.start(RoomKind.WASHROOM)
      s = SpotPlanner.withCoverage(s, 0.6f)
      assertEquals(0.6f, s.steps[0].coverage, 0f)
      s = SpotPlanner.withCoverage(s, 0.2f)
      assertEquals(0.6f, s.steps[0].coverage, 0f)
      s = SpotPlanner.withCoverage(s, Float.NaN)
      assertEquals(0.6f, s.steps[0].coverage, 0f)
      s = SpotPlanner.withCoverage(s, 7f)
      assertEquals(1f, s.steps[0].coverage, 0f)
      assertEquals(0f, s.steps[1].coverage, 0f)
   }

   // --------------------------------------------------------------------
   // After the sweep ends, coverage updates are ignored.
   // --------------------------------------------------------------------
   @Test
   fun coverageIgnoredWhenFinished() {
      val start = SpotPlanner.start(RoomKind.WASHROOM)
      val done = SpotPlanner.advance(start, PlanEvent.FOUND)
      assertSame(done, SpotPlanner.withCoverage(done, 0.5f))
   }
}
// ===== end SpotPlannerTest =====
