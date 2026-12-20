// =======================================================================
// VerdictState.kt
// What the verdict screen shows. Built from core Verdict by
// VerdictStateBuilder; it never says "room safe", only what was found,
// what ran, what was skipped and why.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome

// -----------------------------------------------------------------------
// One find card.
//   level     how sure; LENS_LIKE and above only
//   tag       the level's label, e.g. "Camera lens"
//   summary   the lock judge's one plain sentence
//   passed    names of the checks it passed
// -----------------------------------------------------------------------
data class FindLine(
   val level: LockLevel,
   val tag: String,
   val summary: String,
   val passed: List<String>,
)

// -----------------------------------------------------------------------
// One check row: its name, whether it ran, and the reason if not.
// -----------------------------------------------------------------------
data class CheckLine(
   val name: String,
   val status: CheckStatus,
   val statusText: String,
   val reason: String,
)

// -----------------------------------------------------------------------
// One spot row: the place, what happened there, and any note.
// -----------------------------------------------------------------------
data class SpotLine(
   val spot: Spot,
   val label: String,
   val outcome: StepOutcome,
   val outcomeText: String,
   val note: String,
)

// -----------------------------------------------------------------------
//   headline   e.g. "1 camera found" or "No camera found in the 5 spots
//              you swept"
//   subline    what the headline cannot promise, or what else to check
//   topLevel   strongest find level, NONE when nothing was found
//   finds      find cards, strongest first
//   checks     one row per check, ran or skipped with reasons
//   spots      one row per sweep step
//   coverage   places and hiding spots done
//   byHand     things a phone cannot check, for the user to do
// -----------------------------------------------------------------------
data class VerdictState(
   val headline: String,
   val subline: String,
   val topLevel: LockLevel,
   val finds: List<FindLine>,
   val checks: List<CheckLine>,
   val spots: List<SpotLine>,
   val coverage: SpotProgress,
   val byHand: List<String>,
)
// ===== end VerdictState =====
