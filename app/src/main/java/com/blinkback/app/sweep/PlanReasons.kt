// =======================================================================
// PlanReasons.kt
// The sentences the planner logs for each decision, and the notes it
// puts on sweep steps. Kept apart from the decision logic so the words
// can be reviewed (and later translated) without touching the rules.
// None of them ever says the room is safe.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.SpotRole
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.SweepStep
import java.util.Locale

// -----------------------------------------------------------------------
// Reason and note text builders. Pure functions of their inputs.
// -----------------------------------------------------------------------
object PlanReasons {
   const val NOTE_SKIPPED = "skipped by you"
   const val NOTE_CHECK_BY_HAND = "lens-like: check by hand"
   const val NOTE_FOUND = "lens locked"
   const val NOTE_TOO_HOT = "not checked: phone too hot, torch may be off"
   const val NOTE_NO_SENSOR = "not checked: no rotation sensor"

   // ----- Notes the app sets on its own, as opposed to a user skip.
   private val SYSTEM_NOTES = setOf(NOTE_TOO_HOT, NOTE_NO_SENSOR)

   // --------------------------------------------------------------------
   // A spot's label as it reads mid-sentence.
   // --------------------------------------------------------------------
   private fun name(p: PlannedSpot): String =
      p.spot.label.lowercase(Locale.ROOT)

   // --------------------------------------------------------------------
   // Two reasons in one log line, e.g. "turn covered; next: mirror".
   // --------------------------------------------------------------------
   fun join(first: String, second: String): String = "$first; $second"

   // --------------------------------------------------------------------
   // The opening decision: where to start and why.
   // --------------------------------------------------------------------
   fun first(p: PlannedSpot): String =
      "first: ${name(p)}, because ${p.why}"

   // --------------------------------------------------------------------
   // Where to go next and why, from the plan's reason.
   // --------------------------------------------------------------------
   fun next(p: PlannedSpot): String =
      "next: ${name(p)}, because ${p.why}"

   // --------------------------------------------------------------------
   // What finished at a spot: a turn at a viewpoint, a close check at a
   // hiding spot.
   // --------------------------------------------------------------------
   fun covered(p: PlannedSpot): String = when (p.spot.role) {
      SpotRole.VIEWPOINT -> "turn covered at ${name(p)}"
      SpotRole.HIDING -> "close check done at ${name(p)}"
   }

   // --------------------------------------------------------------------
   // A user skip, logged as hers so the verdict can list it.
   // --------------------------------------------------------------------
   fun skipped(p: PlannedSpot): String = "you skipped ${name(p)}"

   // --------------------------------------------------------------------
   // A spot the app could not test, with the cause from the step note,
   // so the user is not blamed for a skip she did not make.
   // --------------------------------------------------------------------
   fun notChecked(p: PlannedSpot, note: String): String =
      "${name(p)} $note"

   // --------------------------------------------------------------------
   // True for a step the app ended as not checked, false for user skips
   // and every other outcome.
   // --------------------------------------------------------------------
   fun isNotChecked(step: SweepStep): Boolean =
      step.outcome == StepOutcome.SKIPPED && step.note in SYSTEM_NOTES

   // --------------------------------------------------------------------
   // Asks for the step-aside test: a lens stays pinned to its
   // object when the phone shifts, glare slides.
   // --------------------------------------------------------------------
   fun recheck(p: PlannedSpot): String =
      "lens-like glint at ${name(p)}: step a hand's width aside and " +
         "hold still to re-check it"

   // --------------------------------------------------------------------
   // A glint that never fully locked: the user checks it herself.
   // --------------------------------------------------------------------
   fun stillLensLike(p: PlannedSpot): String =
      "glint at ${name(p)} is still only lens-like, check it by hand"

   // --------------------------------------------------------------------
   // Safety first on a find: staff may be the planter, so the advice
   // is to step out and call the police, not to alert the front desk.
   // --------------------------------------------------------------------
   fun found(p: PlannedSpot): String =
      "lens locked at ${name(p)}: stop, don't touch it or tell staff, " +
         "step out and call 112"

   // --------------------------------------------------------------------
   // Room light swamps a weak torch glint; dimming or moving
   // closer restores the contrast.
   // --------------------------------------------------------------------
   fun tooBright(p: PlannedSpot): String =
      "too bright for the torch at ${name(p)}: dim the lights or " +
         "move closer"

   // --------------------------------------------------------------------
   // Slow-down cue, with the same circle time the instruction
   // gave.
   // --------------------------------------------------------------------
   fun tooFast(p: PlannedSpot): String =
      "turning too fast at ${name(p)}: slow down, one circle in about " +
         "${SpotInstructions.secondsPerTurn()} seconds"

   // --------------------------------------------------------------------
   // End-of-sweep summary: counts what was checked and what was not,
   // and says plainly that it is not a "room safe" verdict.
   // --------------------------------------------------------------------
   fun done(steps: List<SweepStep>): String {
      val clear = steps.count { it.outcome == StepOutcome.CLEAR }
      val notChecked = steps.count { isNotChecked(it) }
      val skipped =
         steps.count { it.outcome == StepOutcome.SKIPPED } - notChecked
      val lensLike = steps.count { it.outcome == StepOutcome.LENS_LIKE }
      return "done: $clear of ${steps.size} spots checked clear, " +
         "$skipped skipped, $notChecked not checked, $lensLike " +
         "lens-like; this lists what was checked, it is not a " +
         "safe-room verdict"
   }
}
// ===== end PlanReasons =====
