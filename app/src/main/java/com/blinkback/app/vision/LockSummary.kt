// =======================================================================
// LockSummary.kt
// One plain sentence for the user about a lock decision: what the spot
// did, and for a partial pass, what is missing. No jargon, no scores.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Check
import com.blinkback.app.core.LockLevel

// -----------------------------------------------------------------------
// Builds the LockResult summary. Pure.
// -----------------------------------------------------------------------
object LockSummary {
   // --------------------------------------------------------------------
   // Sentence for the level, naming passed and missing optical checks;
   // a lens-model pass adds a line to a lens-like result only.
   // --------------------------------------------------------------------
   fun sentence(
      level: LockLevel,
      passed: Set<Check>,
      failed: Set<Check>,
   ): String = when (level) {
      LockLevel.CONFIRMED ->
         "Lens found and confirmed: it " +
            joinWords(opticalPassed(passed)) +
            ", and ${joinWords(upgrades(passed))} at the same spot."
      LockLevel.LOCKED ->
         "Lens found: it ${joinWords(opticalPassed(passed))}."
      LockLevel.LENS_LIKE -> lensLike(passed, failed)
      LockLevel.NONE -> notLens(failed)
   }

   // --------------------------------------------------------------------
   // "Lens-like, check by hand", what it did, what is missing, and the
   // model's agreement when it had any.
   // --------------------------------------------------------------------
   private fun lensLike(passed: Set<Check>, failed: Set<Check>): String {
      val gaps = OPTICAL.filter { it !in passed }
         .map { missingWords(it, failed) }
      val model = if (Check.LENS_MODEL in passed) MODEL_AGREES else ""
      return "Lens-like, check by hand: it " +
         "${joinWords(opticalPassed(passed))}, but ${joinWords(gaps)}." + model
   }

   // --------------------------------------------------------------------
   // Why it is not a lens: the optical checks it failed, if any.
   // --------------------------------------------------------------------
   private fun notLens(failed: Set<Check>): String {
      val reasons = OPTICAL.filter { it in failed }.map { failWords(it) }
      return if (reasons.isEmpty()) "Not a lens: too few checks passed yet."
      else "Not a lens: it ${joinWords(reasons)}."
   }

   // --------------------------------------------------------------------
   // Plain phrases for the optical checks that passed, in fixed order.
   // --------------------------------------------------------------------
   private fun opticalPassed(passed: Set<Check>): List<String> =
      OPTICAL.filter { it in passed }.map { passWords(it) }

   // --------------------------------------------------------------------
   // Plain phrases for the IR and radio upgrades that passed. The glow
   // is described as measured (small lights in the dark), not called
   // night-vision: one frame cannot tell IR LEDs from status LEDs.
   // --------------------------------------------------------------------
   private fun upgrades(passed: Set<Check>): List<String> = buildList {
      if (Check.IR_GLOW in passed) add("small lights glow in the dark")
      if (Check.RADIO in passed) add("a camera radio is nearby")
   }

   // --------------------------------------------------------------------
   // What a passed optical check means.
   // --------------------------------------------------------------------
   private fun passWords(check: Check): String = PASS_WORDS[check] ?: ""

   // --------------------------------------------------------------------
   // What a failed optical check means.
   // --------------------------------------------------------------------
   private fun failWords(check: Check): String = FAIL_WORDS[check] ?: ""

   // --------------------------------------------------------------------
   // An optical check that did not pass: failed, or not run yet.
   // --------------------------------------------------------------------
   private fun missingWords(check: Check, failed: Set<Check>): String =
      if (check in failed) failWords(check)
      else "the ${NAMES[check] ?: "check"} could not be judged yet"

   // --------------------------------------------------------------------
   // "a", "a and b", "a, b and c".
   // --------------------------------------------------------------------
   fun joinWords(parts: List<String>): String = when (parts.size) {
      0 -> ""
      1 -> parts[0]
      else -> parts.dropLast(1).joinToString(", ") + " and " + parts.last()
   }

   private val OPTICAL =
      listOf(Check.BLINK, Check.POINT_SIZE, Check.STEP_ASIDE)
   private val PASS_WORDS = mapOf(
      Check.BLINK to "blinks with the torch",
      Check.POINT_SIZE to "is a tiny round point",
      Check.STEP_ASIDE to "stays pinned when you step aside",
   )
   private val FAIL_WORDS = mapOf(
      Check.BLINK to "does not blink steadily with the torch",
      Check.POINT_SIZE to "is a streak or a patch, not a point",
      Check.STEP_ASIDE to "slid or vanished when you stepped aside",
   )
   private val NAMES = mapOf(
      Check.BLINK to "blink test",
      Check.POINT_SIZE to "size test",
      Check.STEP_ASIDE to "step-aside test",
   )
   private const val MODEL_AGREES =
      " The lens model also says it looks like a lens."
}
// ===== end LockSummary =====
