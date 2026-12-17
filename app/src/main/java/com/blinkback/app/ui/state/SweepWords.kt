// =======================================================================
// SweepWords.kt
// Text the sweep screen derives from its state: step counter, coverage
// percent and the spoken description of each lock ring.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.ui.UiConstants
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// Pure helpers so the screen holds no arithmetic of its own.
// -----------------------------------------------------------------------
object SweepWords {

   // --------------------------------------------------------------------
   // "Step 3 of 9". A broken index is clamped into the plan so the
   // counter never reads "Step 12 of 9" or "Step 0 of 9".
   // --------------------------------------------------------------------
   fun stepLabel(stepIndex: Int, stepCount: Int): String {
      val count = stepCount.coerceAtLeast(UiConstants.ONE)
      val shown = (stepIndex + UiConstants.ONE).coerceIn(
         UiConstants.ONE, count,
      )
      return "Step $shown of $count"
   }

   // --------------------------------------------------------------------
   // Coverage 0..1 as a whole percent 0..100; NaN reads as 0.
   // --------------------------------------------------------------------
   fun coveragePercent(coverage: Float): Int {
      if (coverage.isNaN()) return 0
      val clamped = coverage.coerceIn(
         UiConstants.NORM_MIN, UiConstants.NORM_MAX,
      )
      return (clamped * UiConstants.PERCENT_FULL).roundToInt()
   }

   // --------------------------------------------------------------------
   // What TalkBack reads for one ring, e.g. "LOCKED at upper left.
   // Camera lens: blinks with the torch, point-sized, stays pinned".
   // --------------------------------------------------------------------
   fun ringDescription(overlay: CandidateOverlay): String =
      "${LevelWords.tag(overlay.level)} at " +
         "${PositionWords.describe(overlay.x, overlay.y)}. " +
         LevelWords.meaning(overlay.level)
}
// ===== end SweepWords =====
