// =======================================================================
// CheckWords.kt
// Plain names for each check and its status, and for each step outcome,
// so the verdict reads as sentences rather than enum names.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.StepOutcome

// -----------------------------------------------------------------------
// Pure enum-to-words maps.
// -----------------------------------------------------------------------
object CheckWords {

   // --------------------------------------------------------------------
   // The user-facing name of a check.
   // --------------------------------------------------------------------
   fun name(check: Check): String = when (check) {
      Check.BLINK -> "Blinks with the torch"
      Check.POINT_SIZE -> "Point-sized, not a streak"
      Check.STEP_ASIDE -> "Stays pinned when you step aside"
      Check.IR_GLOW -> "Night-vision glow"
      Check.RADIO -> "Camera hotspot or Bluetooth"
      Check.LENS_MODEL -> "On-phone lens model"
   }

   // --------------------------------------------------------------------
   // Status as a word, so colour is never the only signal.
   // --------------------------------------------------------------------
   fun status(status: CheckStatus): String = when (status) {
      CheckStatus.RAN -> "Done"
      CheckStatus.SKIPPED -> "Skipped"
      CheckStatus.UNAVAILABLE -> "Not on this phone"
   }

   // --------------------------------------------------------------------
   // Step outcome as a word for the spot list.
   // --------------------------------------------------------------------
   fun outcome(outcome: StepOutcome): String = when (outcome) {
      StepOutcome.PENDING -> "Not reached"
      StepOutcome.CLEAR -> "Nothing seen"
      StepOutcome.LENS_LIKE -> "Check by hand"
      StepOutcome.FOUND -> "Camera found"
      StepOutcome.SKIPPED -> "Skipped"
   }
}
// ===== end CheckWords =====
