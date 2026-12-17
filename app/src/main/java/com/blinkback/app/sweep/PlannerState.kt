// =======================================================================
// PlannerState.kt
// Everything the sweep planner knows at one moment. Immutable: each
// event makes a new state, so the UI can hold the latest one and tests
// can compare states directly.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.RoomKind
import com.blinkback.app.core.SweepStep

// -----------------------------------------------------------------------
//   room       the room kind the plan was made for
//   plan       ordered spots with their reasons
//   current    index of the spot in progress; plan.size once done
//   steps      one sweep step per planned spot, same order
//   rechecks   re-checks already asked for at the current spot
//   log        every decision so far, oldest first
//   finished   true after DONE or STOP_FOUND; later events are ignored
// -----------------------------------------------------------------------
data class PlannerState(
   val room: RoomKind,
   val plan: List<PlannedSpot>,
   val current: Int,
   val steps: List<SweepStep>,
   val rechecks: Int,
   val log: List<AgentStep>,
   val finished: Boolean,
) {
   // --------------------------------------------------------------------
   // The spot in progress, or null once the sweep is over.
   // --------------------------------------------------------------------
   fun currentSpot(): PlannedSpot? =
      if (finished) null else plan.getOrNull(current)

   // --------------------------------------------------------------------
   // The sweep step in progress, or null once the sweep is over.
   // --------------------------------------------------------------------
   fun currentStep(): SweepStep? =
      if (finished) null else steps.getOrNull(current)

   // --------------------------------------------------------------------
   // The newest decision, for the guide line on screen.
   // --------------------------------------------------------------------
   fun lastDecision(): AgentStep? = log.lastOrNull()
}
// ===== end PlannerState =====
