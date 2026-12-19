// =====================================================================
// LockFlow.kt
// Decides when a blinking glint is strong enough for the step-aside
// test, keeps the "before" frame, and turns the test into a LockResult.
// Pure Kotlin (no android imports) so it runs in JVM unit tests.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.IrGlowFinder
import com.blinkback.app.core.LensScorer
import com.blinkback.app.core.LockJudge
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.LumaFrame
import com.blinkback.app.core.StepAsideJudge
import com.blinkback.app.vision.VisionConstants
import kotlin.math.hypot

class LockFlow(
   private val judge: LockJudge,
   private val stepJudge: StepAsideJudge,
   private val irFinder: IrGlowFinder?,
   private val lens: LensScorer? = null,
) {
   private var testing: Candidate? = null
   private var before: LumaFrame? = null
   private var beforeOff: LumaFrame? = null
   private var askedAtMs = 0L
   private val done = HashSet<Int>()

   val busy: Boolean get() = testing != null

   // -----------------------------------------------------------------
   // Starts the step-aside test on the strongest ready glint that has
   // not been tested yet. Returns it, or null when nothing starts.
   fun maybeStart(
      candidates: List<Candidate>,
      torchOn: LumaFrame?,
      nowMs: Long,
      torchOff: LumaFrame? = null,
   ): Candidate? {
      if (testing != null || torchOn == null) return null
      val best = candidates
         .filter { ready(it) && it.id !in done }
         .maxByOrNull { it.blinkScore } ?: return null
      testing = best
      before = torchOn
      beforeOff = torchOff
      askedAtMs = nowMs
      return best
   }

   // -----------------------------------------------------------------
   // True once the user has had time to step a hand-width aside.
   fun due(nowMs: Long): Boolean =
      testing != null && nowMs - askedAtMs >= FlowConstants.STEP_ASIDE_WAIT_MS

   // -----------------------------------------------------------------
   // Judges the step-aside with the "after" frame and returns the lock
   // decision. While the shift can't be judged yet (the phone has not
   // moved) it keeps waiting and returns null, up to STEP_ASIDE_MAX_MS.
   // The glint is never tested twice in one spot.
   fun finish(
      after: LumaFrame,
      dark: LumaFrame?,
      radioNearby: Boolean?,
      nowMs: Long,
   ): LockResult? {
      val c = testing ?: return null
      val b = before ?: return null
      val step = stepJudge.judge(b, after, c)
      val waited = nowMs - askedAtMs
      val judged = step.objectMatchScore >= VisionConstants.STEP_MIN_MATCH
      if (!judged && waited < FlowConstants.STEP_ASIDE_MAX_MS) return null
      val model = lens?.score(b, beforeOff, c)
      val result =
         judge.decide(c, step, irNearby(dark, c), radioNearby, model)
      done += c.id
      testing = null
      before = null
      beforeOff = null
      return result
   }

   // -----------------------------------------------------------------
   // IR glow at the glint's spot, or null when the IR pass can't run.
   private fun irNearby(dark: LumaFrame?, c: Candidate): Boolean? {
      val finder = irFinder ?: return null
      val frame = dark ?: return null
      return finder.find(frame).any {
         hypot(it.x - c.x, it.y - c.y) <= FlowConstants.IR_NEAR_PX
      }
   }

   // -----------------------------------------------------------------
   // Forgets the test in progress and the tested glints (new spot).
   fun reset() {
      testing = null
      before = null
      beforeOff = null
      done.clear()
   }

   companion object {
      // ----------------------------------------------------------------
      // A glint is ready when it blinks with the torch and is point-sized.
      fun ready(c: Candidate): Boolean =
         c.pointLike &&
            c.blinkPairs >= VisionConstants.LOCK_MIN_BLINK_PAIRS &&
            c.blinkScore >= VisionConstants.LOCK_MIN_BLINK_SCORE
   }
}
// ===== end LockFlow =====
