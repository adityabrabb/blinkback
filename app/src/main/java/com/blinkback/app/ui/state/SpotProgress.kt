// =======================================================================
// SpotProgress.kt
// Coverage counted in places, not degrees: a lens only shines back
// toward where it points, so "82% of directions" means little. This
// counts the places you'd be seen from and the hiding spots checked.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.SpotRole
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.SweepStep

// -----------------------------------------------------------------------
//   viewpointsDone    VIEWPOINT steps finished (not pending or skipped)
//   viewpointsTotal   VIEWPOINT steps in the plan
//   hidingDone        HIDING steps finished
//   hidingTotal       HIDING steps in the plan
// -----------------------------------------------------------------------
data class SpotProgress(
   val viewpointsDone: Int,
   val viewpointsTotal: Int,
   val hidingDone: Int,
   val hidingTotal: Int,
) {

   // --------------------------------------------------------------------
   // The coverage line, e.g. "4 of 4 places you'd be seen from, 9 of 11
   // hiding spots checked".
   // --------------------------------------------------------------------
   fun text(): String =
      "$viewpointsDone of $viewpointsTotal places you'd be seen from, " +
         "$hidingDone of $hidingTotal hiding spots checked"

   companion object {

      // -----------------------------------------------------------------
      // Counts a step list. A step counts as done only once it has a
      // result: skipped and pending steps never count as covered.
      // -----------------------------------------------------------------
      fun from(steps: List<SweepStep>): SpotProgress {
         val views = steps.filter { it.spot.role == SpotRole.VIEWPOINT }
         val hides = steps.filter { it.spot.role == SpotRole.HIDING }
         return SpotProgress(
            viewpointsDone = views.count { isDone(it.outcome) },
            viewpointsTotal = views.size,
            hidingDone = hides.count { isDone(it.outcome) },
            hidingTotal = hides.size,
         )
      }

      // -----------------------------------------------------------------
      // True for outcomes that mean the spot was actually swept.
      // -----------------------------------------------------------------
      fun isDone(outcome: StepOutcome): Boolean =
         outcome != StepOutcome.PENDING && outcome != StepOutcome.SKIPPED
   }
}
// ===== end SpotProgress =====
