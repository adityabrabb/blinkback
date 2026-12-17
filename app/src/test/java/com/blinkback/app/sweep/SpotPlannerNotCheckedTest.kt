// =======================================================================
// SpotPlannerNotCheckedTest.kt
// Spots the app could not test (phone too hot, no rotation sensor):
// they end as not checked with the app's own note, never CLEAR, never
// blamed on the user, and the closing summary counts them apart from
// user skips.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.RoomKind
import com.blinkback.app.core.StepOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotPlannerNotCheckedTest {

   // --------------------------------------------------------------------
   // A hot phone ends the spot as not checked and moves on.
   // --------------------------------------------------------------------
   @Test
   fun tooHotMovesOnAsNotChecked() {
      val start = SpotPlanner.start(RoomKind.HOTEL_ROOM)
      val s = SpotPlanner.advance(start, PlanEvent.TOO_HOT)
      assertEquals(1, s.current)
      assertEquals(StepOutcome.SKIPPED, s.steps[0].outcome)
      assertEquals(PlanReasons.NOTE_TOO_HOT, s.steps[0].note)
      val last = s.lastDecision()!!
      assertEquals(Decision.NEXT_SPOT, last.decision)
      assertEquals(PlanEvent.TOO_HOT, last.event)
      assertTrue(last.reason.startsWith("bed not checked: phone too hot"))
      assertFalse(last.reason.contains("you skipped"))
   }

   // --------------------------------------------------------------------
   // No rotation sensor: same path, its own note.
   // --------------------------------------------------------------------
   @Test
   fun noSensorMovesOnAsNotChecked() {
      val start = SpotPlanner.start(RoomKind.WASHROOM)
      val s = SpotPlanner.advance(start, PlanEvent.NO_SENSOR)
      assertEquals(1, s.current)
      assertEquals(StepOutcome.SKIPPED, s.steps[0].outcome)
      assertEquals(PlanReasons.NOTE_NO_SENSOR, s.steps[0].note)
      assertTrue(PlanReasons.isNotChecked(s.steps[0]))
   }

   // --------------------------------------------------------------------
   // A sweep ended by these events never yields a CLEAR step, and the
   // summary separates not-checked spots from user skips.
   // --------------------------------------------------------------------
   @Test
   fun summaryCountsNotCheckedApart() {
      var s = SpotPlanner.start(RoomKind.TRIAL_ROOM)
      val n = s.plan.size
      s = SpotPlanner.advance(s, PlanEvent.USER_SKIPPED)
      while (!s.finished) s = SpotPlanner.advance(s, PlanEvent.TOO_HOT)
      assertTrue(s.steps.none { it.outcome == StepOutcome.CLEAR })
      val reason = s.lastDecision()!!.reason
      assertEquals(Decision.DONE, s.lastDecision()!!.decision)
      assertTrue(reason.contains("0 of $n spots checked clear"))
      assertTrue(reason.contains("1 skipped, ${n - 1} not checked"))
   }

   // --------------------------------------------------------------------
   // A user skip is not mistaken for an app not-check.
   // --------------------------------------------------------------------
   @Test
   fun userSkipIsNotNotChecked() {
      val start = SpotPlanner.start(RoomKind.PG_OR_HOSTEL)
      val s = SpotPlanner.advance(start, PlanEvent.USER_SKIPPED)
      assertFalse(PlanReasons.isNotChecked(s.steps[0]))
   }
}
// ===== end SpotPlannerNotCheckedTest =====
