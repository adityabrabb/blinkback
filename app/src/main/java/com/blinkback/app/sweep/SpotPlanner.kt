// =======================================================================
// SpotPlanner.kt
// The rule-based on-phone agent that runs the sweep. It picks the spot
// order for the room, then reacts to what happens at each spot: move
// on, re-check a lens-like glint, ask for dimmer light or a slower
// turn, or stop on a find. Every decision is logged with its reason.
// Pure: no Android, no clock, no I/O.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.RoomKind
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.SweepStep
import com.blinkback.app.sweep.SweepConstants.MAX_RECHECKS

// -----------------------------------------------------------------------
// Planner rules as pure state transitions.
// -----------------------------------------------------------------------
object SpotPlanner {

   // --------------------------------------------------------------------
   // A fresh plan for the room, every step pending, first spot chosen.
   // --------------------------------------------------------------------
   fun start(room: RoomKind): PlannerState {
      val plan = RoomPlans.forRoom(room)
      val steps = plan.mapIndexed { i, p ->
         SweepStep(
            index = i,
            spot = p.spot,
            instruction = SpotInstructions.forSpot(p.spot),
            coverage = 0f,
            outcome = StepOutcome.PENDING,
            note = "",
         )
      }
      val base = PlannerState(room, plan, 0, steps, 0, emptyList(), false)
      val first = plan.firstOrNull()
         ?: return finish(base, null, PlanReasons.done(steps))
      return logged(base, null, Decision.START, PlanReasons.first(first))
   }

   // --------------------------------------------------------------------
   // The planner's reply to one event at the current spot. Events after
   // the sweep has finished change nothing.
   // --------------------------------------------------------------------
   fun advance(state: PlannerState, event: PlanEvent): PlannerState {
      val spot = state.currentSpot() ?: return state
      return when (event) {
         PlanEvent.COVERAGE_REACHED -> moveOn(
            state, event, StepOutcome.CLEAR, "", PlanReasons.covered(spot),
         )
         PlanEvent.USER_SKIPPED -> moveOn(
            state, event, StepOutcome.SKIPPED, PlanReasons.NOTE_SKIPPED,
            PlanReasons.skipped(spot),
         )
         PlanEvent.LENS_LIKE -> lensLike(state, spot)
         PlanEvent.FOUND -> found(state, spot)
         PlanEvent.TOO_BRIGHT -> logged(
            state, event, Decision.DIM_LIGHTS, PlanReasons.tooBright(spot),
         )
         PlanEvent.TOO_FAST -> logged(
            state, event, Decision.SLOW_DOWN, PlanReasons.tooFast(spot),
         )
         PlanEvent.TOO_HOT ->
            notChecked(state, event, spot, PlanReasons.NOTE_TOO_HOT)
         PlanEvent.NO_SENSOR ->
            notChecked(state, event, spot, PlanReasons.NOTE_NO_SENSOR)
      }
   }

   // --------------------------------------------------------------------
   // Records coverage (0..1) for the current step. Coverage never goes
   // down, so a late or out-of-order reading cannot undo progress.
   // NaN and finished sweeps are ignored.
   // --------------------------------------------------------------------
   fun withCoverage(state: PlannerState, coverage: Float): PlannerState {
      val step = state.currentStep() ?: return state
      if (coverage.isNaN()) return state
      val value = maxOf(step.coverage, coverage.coerceIn(0f, 1f))
      val updated = step.copy(coverage = value)
      return state.copy(steps = replaced(state.steps, updated))
   }

   // --------------------------------------------------------------------
   // First lens-like glint at a spot: stay and re-check with a sideways
   // step. Still lens-like after MAX_RECHECKS: hand it to the user and
   // move on, so one stubborn glint cannot stall the sweep.
   // --------------------------------------------------------------------
   private fun lensLike(state: PlannerState, spot: PlannedSpot): PlannerState {
      if (state.rechecks < MAX_RECHECKS) {
         val next = state.copy(rechecks = state.rechecks + 1)
         return logged(
            next, PlanEvent.LENS_LIKE, Decision.RECHECK,
            PlanReasons.recheck(spot),
         )
      }
      return moveOn(
         state, PlanEvent.LENS_LIKE, StepOutcome.LENS_LIKE,
         PlanReasons.NOTE_CHECK_BY_HAND, PlanReasons.stillLensLike(spot),
      )
   }

   // --------------------------------------------------------------------
   // The app could not test the spot (hot phone, no sensor): end it as
   // SKIPPED with the app's own note, never CLEAR, and move on.
   // --------------------------------------------------------------------
   private fun notChecked(
      state: PlannerState, event: PlanEvent, spot: PlannedSpot, note: String,
   ): PlannerState = moveOn(
      state, event, StepOutcome.SKIPPED, note,
      PlanReasons.notChecked(spot, note),
   )

   // --------------------------------------------------------------------
   // A lock ends the sweep at once: the user's safety comes before the
   // remaining spots, which stay PENDING so the verdict shows them as
   // not swept.
   // --------------------------------------------------------------------
   private fun found(state: PlannerState, spot: PlannedSpot): PlannerState {
      val marked =
         withOutcome(state, StepOutcome.FOUND, PlanReasons.NOTE_FOUND)
      val stopped = logged(
         marked, PlanEvent.FOUND, Decision.STOP_FOUND, PlanReasons.found(spot),
      )
      return stopped.copy(finished = true)
   }

   // --------------------------------------------------------------------
   // Ends the current step with an outcome, then goes to the next spot
   // or finishes. The log line says what ended and where to go next.
   // --------------------------------------------------------------------
   private fun moveOn(
      state: PlannerState,
      event: PlanEvent,
      outcome: StepOutcome,
      note: String,
      ended: String,
   ): PlannerState {
      val marked = withOutcome(state, outcome, note)
      val nextIndex = state.current + 1
      val nextSpot = state.plan.getOrNull(nextIndex)
         ?: return finish(
            marked.copy(current = state.plan.size), event,
            PlanReasons.join(ended, PlanReasons.done(marked.steps)),
         )
      val moved = marked.copy(current = nextIndex, rechecks = 0)
      val reason = PlanReasons.join(ended, PlanReasons.next(nextSpot))
      return logged(moved, event, Decision.NEXT_SPOT, reason)
   }

   // --------------------------------------------------------------------
   // Logs DONE and marks the sweep finished.
   // --------------------------------------------------------------------
   private fun finish(
      state: PlannerState,
      event: PlanEvent?,
      reason: String,
   ): PlannerState =
      logged(state, event, Decision.DONE, reason).copy(finished = true)

   // --------------------------------------------------------------------
   // Sets outcome and note on the current step.
   // --------------------------------------------------------------------
   private fun withOutcome(
      state: PlannerState,
      outcome: StepOutcome,
      note: String,
   ): PlannerState {
      val step = state.currentStep() ?: return state
      val ended = step.copy(outcome = outcome, note = note)
      return state.copy(steps = replaced(state.steps, ended))
   }

   // --------------------------------------------------------------------
   // Appends one decision to the log, tagged with the current spot.
   // --------------------------------------------------------------------
   private fun logged(
      state: PlannerState,
      event: PlanEvent?,
      decision: Decision,
      reason: String,
   ): PlannerState {
      val step = AgentStep(
         seq = state.log.size,
         stepIndex = state.current,
         spot = state.plan.getOrNull(state.current)?.spot,
         event = event,
         decision = decision,
         reason = reason,
      )
      return state.copy(log = state.log + step)
   }

   // --------------------------------------------------------------------
   // A copy of the step list with one step swapped in by its index.
   // Out-of-range indexes leave the list unchanged.
   // --------------------------------------------------------------------
   private fun replaced(steps: List<SweepStep>, step: SweepStep) =
      steps.mapIndexed { i, old -> if (i == step.index) step else old }
}
// ===== end SpotPlanner =====
