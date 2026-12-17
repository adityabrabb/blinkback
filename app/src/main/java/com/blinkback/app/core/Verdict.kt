// =======================================================================
// Verdict.kt
// The end-of-sweep result. It never says "room safe". It says what was
// found, which checks ran, which were skipped and why, and which spots
// were swept.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
//   finds          every candidate at LENS_LIKE or above, strongest first
//   checks         one report per Check
//   steps          the sweep steps in order
//   radio          radio hits seen during the sweep
//   startedAtMs    sweep start, phone clock
//   endedAtMs      sweep end, phone clock
// -----------------------------------------------------------------------
data class Verdict(
   val finds: List<LockResult>,
   val checks: List<CheckReport>,
   val steps: List<SweepStep>,
   val radio: List<RadioHit>,
   val startedAtMs: Long,
   val endedAtMs: Long,
) {
   // --------------------------------------------------------------------
   // Strongest level among the finds, NONE when nothing was found.
   // --------------------------------------------------------------------
   fun topLevel(): LockLevel =
      finds.maxOfOrNull { it.level } ?: LockLevel.NONE
}
// ===== end Verdict =====
