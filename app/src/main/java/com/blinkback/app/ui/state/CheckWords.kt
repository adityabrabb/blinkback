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
   // The user-facing name of a check, with its sense name in brackets.
   // --------------------------------------------------------------------
   fun name(check: Check): String = when (check) {
      Check.BLINK -> "Blinks with the torch (Chamak)"
      Check.POINT_SIZE -> "Point-sized, not a streak"
      Check.STEP_ASIDE -> "Stays pinned when you step aside"
      Check.IR_GLOW -> "Night-vision glow (Laal)"
      Check.RADIO -> "Camera hotspot or Bluetooth (Signal)"
      Check.LENS_MODEL -> "On-phone lens model"
   }

   // --------------------------------------------------------------------
   // Status as a word, so colour is never the only signal.
   // --------------------------------------------------------------------
   fun status(status: CheckStatus): String = when (status) {
      CheckStatus.RAN -> "RAN"
      CheckStatus.SKIPPED -> "SKIPPED"
      CheckStatus.UNAVAILABLE -> "NOT ON THIS PHONE"
   }

   // --------------------------------------------------------------------
   // Step outcome as a word for the spot list.
   // --------------------------------------------------------------------
   fun outcome(outcome: StepOutcome): String = when (outcome) {
      StepOutcome.PENDING -> "NOT REACHED"
      StepOutcome.CLEAR -> "NOTHING SEEN"
      StepOutcome.LENS_LIKE -> "LENS-LIKE"
      StepOutcome.FOUND -> "FOUND"
      StepOutcome.SKIPPED -> "SKIPPED"
   }
}
// ===== end CheckWords =====
