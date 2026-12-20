// =======================================================================
// RoomMarks.kt
// What each place in the drawn room shows: still to do, being checked,
// clear, look again, or a camera. Pure logic from the sweep's steps.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.SweepStep

// -----------------------------------------------------------------------
// One marker's look.
// -----------------------------------------------------------------------
enum class RoomMark { TODO, NOW, CLEAR, CHECK, FOUND, SKIPPED }

// -----------------------------------------------------------------------
// Builds the markers. A place not in the plan gets no marker.
// -----------------------------------------------------------------------
object RoomMarks {

   // --------------------------------------------------------------------
   // Before a sweep: every planned place is still to do.
   // --------------------------------------------------------------------
   fun planned(spots: List<Spot>): Map<Spot, RoomMark> =
      spots.associateWith { RoomMark.TODO }

   // --------------------------------------------------------------------
   // During or after a sweep. now is the index of the step being checked,
   // or null once the sweep is over.
   // --------------------------------------------------------------------
   fun from(steps: List<SweepStep>, now: Int? = null): Map<Spot, RoomMark> =
      steps.associate {
         it.spot to if (it.index == now) RoomMark.NOW else of(it.outcome)
      }

   // --------------------------------------------------------------------
   // The marker for a finished step.
   // --------------------------------------------------------------------
   fun of(outcome: StepOutcome): RoomMark = when (outcome) {
      StepOutcome.PENDING -> RoomMark.TODO
      StepOutcome.CLEAR -> RoomMark.CLEAR
      StepOutcome.LENS_LIKE -> RoomMark.CHECK
      StepOutcome.FOUND -> RoomMark.FOUND
      StepOutcome.SKIPPED -> RoomMark.SKIPPED
   }
}
// ===== end RoomMarks =====
