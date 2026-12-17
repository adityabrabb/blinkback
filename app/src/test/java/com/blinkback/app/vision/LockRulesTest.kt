// =======================================================================
// LockRulesTest.kt
// Every branch of the lock rule in LockResult.kt.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.Check
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.StepAsideResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// -----------------------------------------------------------------------
// One case per lock branch, plus the plain-words summary.
// -----------------------------------------------------------------------
class LockRulesTest {
   private val rules = LockRules()
   private val lens = Candidate(1, 10f, 10f, 1.5f, 0.95f, 12, true)
   private val pinned = StepAsideResult(true, 0.5f, 0.92f)
   private val slid = StepAsideResult(false, 12f, 0.9f)
   private val unjudged = StepAsideResult(false, 0f, 0.2f)

   // --------------------------------------------------------------------
   // decide() with named defaults: nothing beyond the candidate.
   // --------------------------------------------------------------------
   private fun decide(
      c: Candidate = lens,
      step: StepAsideResult? = pinned,
      ir: Boolean? = null,
      radio: Boolean? = null,
      model: Float? = null,
   ): LockResult = rules.decide(c, step, ir, radio, model)

   @Test
   fun allThreeOpticalChecksLock() {
      val r = decide()
      assertEquals(LockLevel.LOCKED, r.level)
      assertEquals(
         setOf(Check.BLINK, Check.POINT_SIZE, Check.STEP_ASIDE),
         r.passed,
      )
      assertEquals(
         setOf(Check.IR_GLOW, Check.RADIO, Check.LENS_MODEL),
         r.notRun,
      )
      assertTrue(r.summary.startsWith("Lens found:"))
   }

   @Test
   fun irGlowConfirmsALock() {
      val r = decide(ir = true)
      assertEquals(LockLevel.CONFIRMED, r.level)
      assertTrue(r.summary.contains("small lights glow in the dark"))
      assertFalse(r.summary.contains("night-vision"))
   }

   @Test
   fun radioConfirmsALock() {
      val r = decide(radio = true, ir = false)
      assertEquals(LockLevel.CONFIRMED, r.level)
      assertTrue(Check.IR_GLOW in r.failed)
      assertTrue(r.summary.contains("camera radio"))
   }

   @Test
   fun missingStepAsideIsLensLike() {
      val r = decide(step = null)
      assertEquals(LockLevel.LENS_LIKE, r.level)
      assertTrue(Check.STEP_ASIDE in r.notRun)
      assertTrue(r.summary.startsWith("Lens-like, check by hand"))
      assertTrue(r.summary.contains("could not be judged"))
   }

   @Test
   fun inconclusiveStepAsideIsNotRunNotFailed() {
      val r = decide(step = unjudged)
      assertEquals(LockLevel.LENS_LIKE, r.level)
      assertTrue(Check.STEP_ASIDE in r.notRun)
      assertFalse(Check.STEP_ASIDE in r.failed)
   }

   @Test
   fun slidingGlintIsTwoOfThreeLensLike() {
      val r = decide(step = slid)
      assertEquals(LockLevel.LENS_LIKE, r.level)
      assertTrue(Check.STEP_ASIDE in r.failed)
      assertTrue(r.summary.contains("slid or vanished"))
   }

   @Test
   fun blinkAndPinnedButNotPointIsLensLike() {
      val r = decide(c = lens.copy(pointLike = false))
      assertEquals(LockLevel.LENS_LIKE, r.level)
      assertTrue(Check.POINT_SIZE in r.failed)
   }

   @Test
   fun pointAndPinnedWithoutBlinkIsLensLike() {
      val r = decide(c = lens.copy(blinkScore = 0.3f))
      assertEquals(LockLevel.LENS_LIKE, r.level)
      assertTrue(Check.BLINK in r.failed)
   }

   @Test
   fun tooFewBlinkPairsFailBlink() {
      val few = VisionConstants.LOCK_MIN_BLINK_PAIRS - 1
      assertTrue(Check.BLINK in decide(c = lens.copy(blinkPairs = few)).failed)
   }

   @Test
   fun irOrRadioDoNotUpgradeLensLike() {
      val r = decide(step = null, ir = true, radio = true)
      assertEquals(LockLevel.LENS_LIKE, r.level)
   }

   @Test
   fun modelRaisesLensLikeTextButNeverLocks() {
      val r = decide(step = null, model = 0.95f)
      assertEquals(LockLevel.LENS_LIKE, r.level)
      assertTrue(r.summary.contains("lens model"))
      val weak = lens.copy(pointLike = false)
      assertEquals(
         LockLevel.NONE,
         decide(c = weak, step = slid, model = 0.99f).level,
      )
   }

   @Test
   fun lowModelScoreFailsWithoutChangingTheLevel() {
      val r = decide(model = 0.1f)
      assertEquals(LockLevel.LOCKED, r.level)
      assertTrue(Check.LENS_MODEL in r.failed)
      assertTrue(Check.LENS_MODEL in decide(model = Float.NaN).notRun)
   }

   @Test
   fun radioNeverLocksAlone() {
      val nothing = lens.copy(blinkScore = 0f, pointLike = false)
      val r = decide(c = nothing, step = null, radio = true, ir = true)
      assertEquals(LockLevel.NONE, r.level)
      assertTrue(r.summary.startsWith("Not a lens: it "))
   }

   @Test
   fun onePassPlusMissingStepAsideIsNone() {
      val r = decide(c = lens.copy(blinkScore = 0f), step = null)
      assertEquals(LockLevel.NONE, r.level)
      assertTrue(r.summary.contains("does not blink"))
      val noPoint = decide(c = lens.copy(pointLike = false), step = null)
      assertEquals(LockLevel.NONE, noPoint.level)
      assertTrue(noPoint.summary.contains("not a point"))
   }

   @Test
   fun everyCheckIsFiledExactlyOnce() {
      val r = decide(step = slid, ir = false, radio = true, model = 0.8f)
      val all = r.passed + r.failed + r.notRun
      assertEquals(Check.entries.toSet(), all)
      assertEquals(
         Check.entries.size,
         r.passed.size + r.failed.size + r.notRun.size,
      )
   }

   @Test
   fun joinWordsReadsNaturally() {
      assertEquals("", LockSummary.joinWords(emptyList()))
      assertEquals("a", LockSummary.joinWords(listOf("a")))
      assertEquals("a and b", LockSummary.joinWords(listOf("a", "b")))
      assertEquals("a, b and c", LockSummary.joinWords(listOf("a", "b", "c")))
   }
}
// ===== end LockRulesTest =====
