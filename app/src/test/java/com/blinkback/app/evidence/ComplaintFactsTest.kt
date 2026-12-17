// =======================================================================
// ComplaintFactsTest.kt
// Which sweep spot a complaint names: the caller's spot first, else one
// inferred only when the sweep leaves no doubt, else none (the draft
// then asks the user).
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.SweepStep
import com.blinkback.app.core.Verdict
import com.blinkback.app.evidence.EvidenceFixtures.FOUND_AT_MS
import com.blinkback.app.evidence.EvidenceFixtures.IST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComplaintFactsTest {

   // --------------------------------------------------------------------
   // A finished sweep step at the given spot.
   // --------------------------------------------------------------------
   private fun step(index: Int, spot: Spot, outcome: StepOutcome) =
      SweepStep(index, spot, "Turn", 1f, outcome, "")

   // --------------------------------------------------------------------
   // The fixture verdict with its steps replaced.
   // --------------------------------------------------------------------
   private fun verdictWith(vararg steps: SweepStep): Verdict =
      EvidenceFixtures.verdict().copy(steps = steps.toList())

   // --------------------------------------------------------------------
   // One FOUND step wins over an earlier LENS_LIKE one; no steps at all
   // gives no spot.
   // --------------------------------------------------------------------
   @Test
   fun singleFoundStepNamed() {
      val verdict = EvidenceFixtures.verdict()
      assertEquals(Spot.SOCKETS, ComplaintFacts.spotOf(verdict))
      assertNull(ComplaintFacts.spotOf(verdictWith()))
   }

   // --------------------------------------------------------------------
   // Two FOUND steps: either could be this find, so no spot is named.
   // --------------------------------------------------------------------
   @Test
   fun twoFoundStepsGiveNoSpot() {
      val verdict = verdictWith(
         step(0, Spot.BED, StepOutcome.FOUND),
         step(1, Spot.MIRROR, StepOutcome.FOUND),
      )
      assertNull(ComplaintFacts.spotOf(verdict))
      val facts = ComplaintFacts.from(
         EvidenceFixtures.find(), verdict, emptyList(), "", FOUND_AT_MS, IST,
      )
      val en = ComplaintDraft.draft(facts, Language.ENGLISH)
      assertTrue(en.contains(ComplaintEnglish.SPOT_PROMPT))
   }

   // --------------------------------------------------------------------
   // Several finds in one sweep: no spot, even with one FOUND step.
   // --------------------------------------------------------------------
   @Test
   fun severalFindsGiveNoSpot() {
      val find = EvidenceFixtures.find()
      val verdict = EvidenceFixtures.verdict().copy(finds = listOf(find, find))
      assertNull(ComplaintFacts.spotOf(verdict))
   }

   // --------------------------------------------------------------------
   // No FOUND step: a single LENS_LIKE step is named, two are not.
   // --------------------------------------------------------------------
   @Test
   fun lensLikeOnlyWhenSingle() {
      val one = verdictWith(
         step(0, Spot.BED, StepOutcome.CLEAR),
         step(1, Spot.CHARGERS, StepOutcome.LENS_LIKE),
      )
      assertEquals(Spot.CHARGERS, ComplaintFacts.spotOf(one))
      val two = verdictWith(
         step(0, Spot.BED, StepOutcome.LENS_LIKE),
         step(1, Spot.CHARGERS, StepOutcome.LENS_LIKE),
      )
      assertNull(ComplaintFacts.spotOf(two))
   }

   // --------------------------------------------------------------------
   // A spot given by the sweep controller beats any inference.
   // --------------------------------------------------------------------
   @Test
   fun callerSpotWins() {
      val facts = ComplaintFacts.from(
         EvidenceFixtures.find(), EvidenceFixtures.verdict(), emptyList(),
         "", FOUND_AT_MS, IST, Spot.SMOKE_DETECTOR,
      )
      assertEquals(Spot.SMOKE_DETECTOR, facts.spot)
   }
}
// ===== end ComplaintFactsTest =====
