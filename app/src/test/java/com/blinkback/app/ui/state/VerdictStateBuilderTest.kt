// =======================================================================
// VerdictStateBuilderTest.kt
// The verdict never says "safe", lists every check exactly once, counts
// only swept spots, and orders finds strongest first.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.LockLevel
import com.blinkback.app.ui.FakeStates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerdictStateBuilderTest {

   // --------------------------------------------------------------------
   // A confirmed camera plus a lens-like spot: one camera in the
   // headline, finds strongest first, top level CONFIRMED.
   // --------------------------------------------------------------------
   @Test
   fun foundCameraHeadline() {
      val s = VerdictStateBuilder.build(FakeStates.verdictFound())
      assertEquals("1 camera found", s.headline)
      assertTrue(s.subline.contains("1 lens-like spot"))
      assertEquals(LockLevel.CONFIRMED, s.topLevel)
      assertEquals(
         listOf(LockLevel.CONFIRMED, LockLevel.LENS_LIKE),
         s.finds.map { it.level },
      )
      assertEquals(4, s.finds.first().passed.size)
   }

   // --------------------------------------------------------------------
   // No find: headline counts the swept spots, skipped ones excluded.
   // --------------------------------------------------------------------
   @Test
   fun noFindCountsSweptSpots() {
      val s = VerdictStateBuilder.build(FakeStates.verdictNone())
      assertEquals("No camera found in the 5 spots you swept", s.headline)
      assertEquals(LockLevel.NONE, s.topLevel)
      assertEquals(3, s.coverage.viewpointsDone)
      assertEquals(2, s.coverage.hidingDone)
      assertEquals(3, s.coverage.hidingTotal)
   }

   // --------------------------------------------------------------------
   // The rule the whole app is built on: never "safe", in any outcome.
   // --------------------------------------------------------------------
   @Test
   fun neverSaysSafe() {
      val states = listOf(
         VerdictStateBuilder.build(FakeStates.verdictFound()),
         VerdictStateBuilder.build(FakeStates.verdictNone()),
         VerdictStateBuilder.build(
            FakeStates.verdictNone().copy(steps = emptyList()),
         ),
      )
      for (s in states) {
         val words = listOf(s.headline, s.subline) + s.byHand
         words.forEach { assertFalse(it, it.contains("safe", true)) }
      }
   }

   // --------------------------------------------------------------------
   // Every Check appears once; a missing report is SKIPPED, never RAN,
   // and a duplicate report does not make a second row.
   // --------------------------------------------------------------------
   @Test
   fun everyCheckListedOnce() {
      val reports = listOf(
         CheckReport(Check.BLINK, CheckStatus.RAN, ""),
         CheckReport(Check.BLINK, CheckStatus.SKIPPED, "dup"),
      )
      val lines = VerdictStateBuilder.checkLines(reports)
      assertEquals(Check.entries.size, lines.size)
      assertEquals(CheckStatus.RAN, lines.first().status)
      lines.drop(1).forEach {
         assertEquals(CheckStatus.SKIPPED, it.status)
         assertEquals(VerdictStateBuilder.NOT_REPORTED, it.reason)
         assertEquals("Skipped", it.statusText)
      }
   }

   // --------------------------------------------------------------------
   // Spots keep sweep order and carry outcome words.
   // --------------------------------------------------------------------
   @Test
   fun spotsInOrderWithWords() {
      val v = FakeStates.verdictFound()
      val s = VerdictStateBuilder.build(v.copy(steps = v.steps.reversed()))
      assertEquals("Bed", s.spots.first().label)
      assertEquals("Camera found", s.spots[3].outcomeText)
      assertEquals("Skipped", s.spots.last().outcomeText)
   }
}
// ===== end VerdictStateBuilderTest =====
