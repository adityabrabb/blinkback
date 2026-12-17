// =======================================================================
// ComplaintFacts.kt
// The values a complaint draft is filled with, gathered from the find,
// the sweep and the saved files. Both language drafts read these same
// facts, so they can never disagree with each other.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.Check
import com.blinkback.app.core.EvidenceItem
import com.blinkback.app.core.EvidenceKind
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.Verdict
import java.time.ZoneId

// -----------------------------------------------------------------------
// One saved file as the complaint lists it.
// -----------------------------------------------------------------------
data class EvidenceLine(val fileName: String, val sha256Hex: String)

// -----------------------------------------------------------------------
//   place       what the user typed; blank shows a fill-in prompt
//   foundAtMs   phone clock time of the find
//   zone        time zone to print that time in
//   level       how sure the app was
//   spot        sweep spot where it was found, null if not known
//   agreed      checks the find passed
//   disagreed   checks it failed
//   notRun      checks that could not run for it
//   files       saved files with their SHA-256
// -----------------------------------------------------------------------
data class ComplaintFacts(
   val place: String,
   val foundAtMs: Long,
   val zone: ZoneId,
   val level: LockLevel,
   val spot: Spot?,
   val agreed: Set<Check>,
   val disagreed: Set<Check>,
   val notRun: Set<Check>,
   val files: List<EvidenceLine>,
) {
   companion object {

      // -----------------------------------------------------------------
      // Facts for one find. Complaint files are left out of the list
      // because a draft cannot hold its own hash.
      //   spot   where the sweep controller says this find was; when
      //          null it is inferred only if the sweep leaves no doubt
      // -----------------------------------------------------------------
      fun from(
         find: LockResult,
         verdict: Verdict,
         items: List<EvidenceItem>,
         place: String,
         foundAtMs: Long,
         zone: ZoneId,
         spot: Spot? = null,
      ): ComplaintFacts = ComplaintFacts(
         place = place.trim(),
         foundAtMs = foundAtMs,
         zone = zone,
         level = find.level,
         spot = spot ?: spotOf(verdict),
         agreed = find.passed,
         disagreed = find.failed,
         notRun = find.notRun,
         files = items
            .filter { it.kind != EvidenceKind.COMPLAINT }
            .sortedBy { it.fileName }
            .map { EvidenceLine(it.fileName, it.sha256Hex) },
      )

      // -----------------------------------------------------------------
      // The spot of the one find in a sweep: its only FOUND step, else
      // (no FOUND step) its only LENS_LIKE step. LockResult carries no
      // spot, so with several finds or several such steps a guess could
      // name the wrong place to the police; null makes the draft ask.
      // -----------------------------------------------------------------
      fun spotOf(verdict: Verdict): Spot? {
         if (verdict.finds.size > 1) return null
         val found = verdict.steps.filter { it.outcome == StepOutcome.FOUND }
         if (found.isNotEmpty()) return found.singleOrNull()?.spot
         return verdict.steps
            .filter { it.outcome == StepOutcome.LENS_LIKE }
            .singleOrNull()?.spot
      }
   }
}
// ===== end ComplaintFacts =====
