// =======================================================================
// StepAsideTest.kt
// The step-aside check. The user shifts the phone about a hand's width;
// the ring of object around the glint is re-found in the new frame and
// the glint must still shine from the same point of that object. A lens
// is part of its object and stays pinned; glare on a shiny surface
// depends on where the torch is, so it slides across or vanishes.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.LumaFrame
import com.blinkback.app.core.StepAsideJudge
import com.blinkback.app.core.StepAsideResult
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// StepAsideJudge built from the ring template, NCC search and glint
// locator. Stateless.
// -----------------------------------------------------------------------
class StepAsideTest : StepAsideJudge {
   // --------------------------------------------------------------------
   // Judges one candidate. objectMatchScore is the NCC of the re-found
   // ring; below STEP_MIN_MATCH (including 0 for a blank surface or an
   // inconsistent match) the test could not be judged and is never
   // pinned.
   // --------------------------------------------------------------------
   override fun judge(
      before: LumaFrame,
      after: LumaFrame,
      candidate: Candidate,
   ): StepAsideResult {
      if (!candidate.x.isFinite() || !candidate.y.isFinite()) {
         return CANNOT_JUDGE
      }
      val cx = candidate.x.roundToInt()
      val cy = candidate.y.roundToInt()
      if (!before.contains(cx, cy)) return CANNOT_JUDGE
      val ring = ringRadii(candidate.radiusPx)
      val full = RingTemplate.build(before, cx, cy, ring.first, ring.second, 1)
      if (full.size < VisionConstants.STEP_MIN_RING_PIXELS ||
         full.variance() < VisionConstants.STEP_MIN_TEMPLATE_VARIANCE
      ) {
         return CANNOT_JUDGE
      }
      val match = matchObject(before, after, cx, cy, ring, full)
         ?: return CANNOT_JUDGE
      if (match.score < VisionConstants.STEP_MIN_MATCH) {
         return StepAsideResult(false, 0f, match.score)
      }
      val level = full.mean().toInt() + VisionConstants.STEP_GLINT_MIN_CONTRAST
      val origin = GlintLocator.locate(
         before, cx, cy, VisionConstants.STEP_BEFORE_SEARCH_PX, level,
      ) ?: GlintSpot(cx.toFloat(), cy.toFloat(), level)
      return glintVerdict(after, origin, match)
   }

   // --------------------------------------------------------------------
   // Inner radius clears the glint (bigger glints clear more); the ring
   // always keeps a minimum width of object around it.
   // --------------------------------------------------------------------
   private fun ringRadii(glintRadius: Float): Pair<Float, Float> {
      val safe = if (glintRadius.isFinite()) glintRadius else 0f
      val inner = maxOf(
         VisionConstants.STEP_RING_INNER_MIN_PX,
         safe * VisionConstants.STEP_RING_INNER_SCALE,
      )
      val outer = maxOf(
         VisionConstants.STEP_RING_OUTER_PX,
         inner + VisionConstants.STEP_RING_MIN_WIDTH_PX,
      )
      return inner to outer
   }

   // --------------------------------------------------------------------
   // Finds the shift of the object, then searches back from where it
   // landed. On a smooth surface some wrong shift always correlates
   // well by chance, but it almost never maps straight back, so a match
   // that does not is scored 0 (not judgeable). A consistent shift is
   // scored with the full ring. Null when the object leaves the frame.
   // --------------------------------------------------------------------
   private fun matchObject(
      before: LumaFrame,
      after: LumaFrame,
      cx: Int,
      cy: Int,
      ring: Pair<Float, Float>,
      full: RingTemplate,
   ): PatchMatch? {
      val ahead = sparseSearch(before, after, cx, cy, ring)
      val back = sparseSearch(
         after, before, cx + ahead.dx, cy + ahead.dy, ring,
      )
      val slack = VisionConstants.STEP_CONSISTENCY_PX
      if (abs(ahead.dx + back.dx) > slack || abs(ahead.dy + back.dy) > slack) {
         return ahead.copy(score = 0f)
      }
      return PatchMatcher.scoreAt(
         full, after, cx, cy, ahead.dx, ahead.dy,
         VisionConstants.STEP_MIN_RING_PIXELS,
      )
   }

   // --------------------------------------------------------------------
   // Best shift of the sparse ring around (cx, cy) in `from` when
   // searched for in `into`.
   // --------------------------------------------------------------------
   private fun sparseSearch(
      from: LumaFrame,
      into: LumaFrame,
      cx: Int,
      cy: Int,
      ring: Pair<Float, Float>,
   ): PatchMatch {
      val stride = VisionConstants.STEP_SEARCH_STRIDE
      val sparse = RingTemplate.build(
         from, cx, cy, ring.first, ring.second, stride,
      )
      val minSparse = VisionConstants.STEP_MIN_RING_PIXELS / (stride * stride)
      return PatchMatcher.search(
         sparse, into, cx, cy, VisionConstants.STEP_SEARCH_PX, minSparse,
      )
   }

   // --------------------------------------------------------------------
   // Looks for the glint where the object says it should be. Found
   // within STEP_MAX_DRIFT_PX: pinned. Found further out: it slid, and
   // the drift is reported. Not found: it vanished, and the drift is
   // reported as the full search radius.
   // --------------------------------------------------------------------
   private fun glintVerdict(
      after: LumaFrame,
      origin: GlintSpot,
      match: PatchMatch,
   ): StepAsideResult {
      val ex = origin.x + match.dx
      val ey = origin.y + match.dy
      val level = match.ringMean.toInt() +
         VisionConstants.STEP_GLINT_MIN_CONTRAST
      val maxDrift = VisionConstants.STEP_MAX_DRIFT_PX
      val near = locateAround(after, ex, ey, maxDrift.toInt(), level)
      if (near != null) {
         val drift = hypot(near.x - ex, near.y - ey)
         if (drift <= maxDrift) {
            return StepAsideResult(true, drift, match.score)
         }
      }
      val searchPx = VisionConstants.STEP_GLINT_SEARCH_PX
      val far = locateAround(after, ex, ey, searchPx, level)
         ?: return StepAsideResult(false, searchPx.toFloat(), match.score)
      return StepAsideResult(false, hypot(far.x - ex, far.y - ey), match.score)
   }

   // --------------------------------------------------------------------
   // GlintLocator at a float position.
   // --------------------------------------------------------------------
   private fun locateAround(
      frame: LumaFrame,
      x: Float,
      y: Float,
      radius: Int,
      level: Int,
   ): GlintSpot? =
      GlintLocator.locate(frame, x.roundToInt(), y.roundToInt(), radius, level)

   private companion object {
      // ----- Not judged: no object to match, so nothing drifted.
      val CANNOT_JUDGE = StepAsideResult(false, 0f, 0f)
   }
}
// ===== end StepAsideTest =====
