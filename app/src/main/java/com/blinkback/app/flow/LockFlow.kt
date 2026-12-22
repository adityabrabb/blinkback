// =====================================================================
// LockFlow.kt
// Decides when a blinking glint is strong enough for the step-aside
// test, runs its two moves and turns them into a LockResult. The moves
// must go in clearly different directions (aside, then up): glare on a
// polished edge survives a move across the edge, but not one along it.
// After each move the spot must still be blinking with the torch.
// Pure Kotlin (no android imports) so it runs in JVM unit tests.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.IrGlowFinder
import com.blinkback.app.core.LensScorer
import com.blinkback.app.core.LockJudge
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.LumaFrame
import com.blinkback.app.core.PixelShift
import com.blinkback.app.core.StepAsideJudge
import com.blinkback.app.core.StepAsideResult
import com.blinkback.app.vision.VisionConstants
import kotlin.math.hypot

// ---------------------------------------------------------------------
//   turned   how far a glint's spot moved between two frames because
//            the phone turned; null when unknown
// ---------------------------------------------------------------------
class LockFlow(
   private val judge: LockJudge,
   private val stepJudge: StepAsideJudge,
   private val irFinder: IrGlowFinder?,
   private val lens: LensScorer? = null,
   private val turned: (LumaFrame, LumaFrame, Candidate) -> PixelShift?,
) {
   private var testing: Candidate? = null
   private var before: LumaFrame? = null
   private var modelScore: Float? = null
   private var askedAtMs = 0L
   private val done = HashSet<Int>()

   // The first move once it has passed; null while still waiting for it.
   var firstMove: PixelShift? = null
      private set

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
      modelScore = lens?.score(torchOn, torchOff, best)
      askedAtMs = nowMs
      done += best.id
      return best
   }

   // -----------------------------------------------------------------
   // True once the user has had time to make the move asked for.
   fun due(nowMs: Long): Boolean =
      testing != null && nowMs - askedAtMs >= FlowConstants.STEP_ASIDE_WAIT_MS

   // -----------------------------------------------------------------
   // Judges the current move with the "after" frame. Returns null while
   // the test goes on: the move can't be judged yet, or the first one
   // passed and the second was just asked for. Each move gets up to
   // STEP_ASIDE_MAX_MS; after that the test counts as not judged. The
   // glint is never tested twice in one spot.
   fun finish(
      after: LumaFrame,
      live: List<Candidate>,
      dark: LumaFrame?,
      radioNearby: Boolean?,
      nowMs: Long,
   ): LockResult? {
      val c = testing ?: return null
      val b = before ?: return null
      val step = stepJudge.judge(b, after, c, turned(b, after, c))
      val judged = step.objectMatchScore >= VisionConstants.STEP_MIN_MATCH
      if (judged && !step.pinned) return decide(c, step, dark, radioNearby)
      if (judged && newDirection(step)) {
         val here = c.copy(x = step.landedX, y = step.landedY)
         val twin = live.firstOrNull { near(it, here) }
         if (twin != null) {
            done += twin.id   // the tracker may have renumbered it
            if (firstMove != null) return decide(here, step, dark, radioNearby)
            firstMove = step.moved
            testing = here
            before = after
            askedAtMs = nowMs
            return null
         }
      }
      if (nowMs - askedAtMs < FlowConstants.STEP_ASIDE_MAX_MS) return null
      return decide(c, null, dark, radioNearby)
   }

   // -----------------------------------------------------------------
   // Any direction will do for the first move; the second must differ.
   private fun newDirection(step: StepAsideResult): Boolean {
      val first = firstMove ?: return true
      return step.moved.crossing(first) >= VisionConstants.STEP_MIN_CROSSING
   }

   // -----------------------------------------------------------------
   // A glint blinking right now at the spot where this one landed.
   private fun near(l: Candidate, here: Candidate): Boolean =
      hypot(l.x - here.x, l.y - here.y) <=
         VisionConstants.STEP_LIVE_RADIUS_PX

   // -----------------------------------------------------------------
   // Ends the test with a decision; a null step means "not judged".
   private fun decide(
      c: Candidate,
      step: StepAsideResult?,
      dark: LumaFrame?,
      radioNearby: Boolean?,
   ): LockResult {
      val result =
         judge.decide(c, step, irNearby(dark, c), radioNearby, modelScore)
      endTest()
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
      endTest()
      done.clear()
   }

   // -----------------------------------------------------------------
   // Side effect: forgets the test in progress only.
   private fun endTest() {
      testing = null
      before = null
      modelScore = null
      firstMove = null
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
