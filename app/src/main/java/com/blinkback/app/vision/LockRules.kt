// =======================================================================
// LockRules.kt
// The lock rule from LockResult.kt, as code:
//   LOCKED     blinks AND point-sized AND pinned on step-aside
//   CONFIRMED  LOCKED plus IR glow or a camera radio nearby
//   LENS_LIKE  two of the three optical checks (for example blink and
//              point with the step-aside missing or not judgeable)
//   NONE       anything less
// IR, radio and the lens model never lock on their own: a camera with
// none of them (SD-card only) can still be LOCKED by light alone.
// irGlowNearby should be true only when the glow was seen by a camera
// the TV-remote test showed can see IR (see IrGlowFinderImpl); without
// that, the controller passes null so the glow upgrades nothing.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.Check
import com.blinkback.app.core.LockJudge
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.StepAsideResult

// -----------------------------------------------------------------------
// LockJudge implementation. Stateless and pure.
// -----------------------------------------------------------------------
class LockRules : LockJudge {
   // --------------------------------------------------------------------
   // Sorts every check into passed / failed / not run, then picks the
   // level from the optical checks and the IR/radio upgrade.
   // --------------------------------------------------------------------
   override fun decide(
      candidate: Candidate,
      stepAside: StepAsideResult?,
      irGlowNearby: Boolean?,
      radioNearby: Boolean?,
      modelScore: Float?,
   ): LockResult {
      val tally = CheckTally()
      tally.record(Check.BLINK, blinkPassed(candidate))
      tally.record(Check.POINT_SIZE, candidate.pointLike)
      tally.record(Check.STEP_ASIDE, stepAsideOutcome(stepAside))
      tally.record(Check.IR_GLOW, irGlowNearby)
      tally.record(Check.RADIO, radioNearby)
      tally.record(Check.LENS_MODEL, modelOutcome(modelScore))
      val level = levelFor(tally.passed)
      return LockResult(
         candidate = candidate,
         level = level,
         passed = tally.passed,
         failed = tally.failed,
         notRun = tally.notRun,
         summary = LockSummary.sentence(level, tally.passed, tally.failed),
      )
   }

   // --------------------------------------------------------------------
   // Blink passes with a steady score over enough pairs; a few lucky
   // pairs are not enough.
   // --------------------------------------------------------------------
   private fun blinkPassed(candidate: Candidate): Boolean =
      candidate.blinkScore >= VisionConstants.LOCK_MIN_BLINK_SCORE &&
         candidate.blinkPairs >= VisionConstants.LOCK_MIN_BLINK_PAIRS

   // --------------------------------------------------------------------
   // Missing, or the object was not re-found: not run (no penalty).
   // Otherwise pinned passes and anything else fails.
   // --------------------------------------------------------------------
   private fun stepAsideOutcome(result: StepAsideResult?): Boolean? {
      if (result == null) return null
      val score = result.objectMatchScore
      if (!score.isFinite() || score < VisionConstants.STEP_MIN_MATCH) {
         return null
      }
      return result.pinned
   }

   // --------------------------------------------------------------------
   // No model, or a score that is not a number: not run.
   // --------------------------------------------------------------------
   private fun modelOutcome(score: Float?): Boolean? {
      if (score == null || !score.isFinite()) return null
      return score >= VisionConstants.MODEL_LENS_SCORE
   }

   // --------------------------------------------------------------------
   // Level from the passed checks. Only the three optical checks count
   // toward a lock; IR or radio only upgrade a lock that already holds.
   // --------------------------------------------------------------------
   private fun levelFor(passed: Set<Check>): LockLevel {
      val optical = OPTICAL.count { it in passed }
      val locked = optical == OPTICAL.size
      val upgrade = Check.IR_GLOW in passed || Check.RADIO in passed
      return when {
         locked && upgrade -> LockLevel.CONFIRMED
         locked -> LockLevel.LOCKED
         optical >= VisionConstants.LENS_LIKE_MIN_OPTICAL ->
            LockLevel.LENS_LIKE
         else -> LockLevel.NONE
      }
   }

   private companion object {
      // ----- The checks that use the torch and camera alone.
      val OPTICAL = listOf(Check.BLINK, Check.POINT_SIZE, Check.STEP_ASIDE)
   }
}

// -----------------------------------------------------------------------
// Collects each check into exactly one of passed / failed / not run.
// -----------------------------------------------------------------------
private class CheckTally {
   val passed = LinkedHashSet<Check>()
   val failed = LinkedHashSet<Check>()
   val notRun = LinkedHashSet<Check>()

   // --------------------------------------------------------------------
   // Side effect: files one check; null outcome means it did not run.
   // --------------------------------------------------------------------
   fun record(check: Check, outcome: Boolean?) {
      when (outcome) {
         true -> passed.add(check)
         false -> failed.add(check)
         null -> notRun.add(check)
      }
   }
}
// ===== end LockRules =====
