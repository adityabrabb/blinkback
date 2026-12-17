// =======================================================================
// ReadingsBuilder.kt
// Builds readings.json: the sweep behind a find (steps walked, radio
// signals heard, how every check went, start and end times). Saved as
// its own hashed file so the complaint can point to it.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.LockResult
import com.blinkback.app.core.RadioHit
import com.blinkback.app.core.SweepStep
import com.blinkback.app.core.Verdict
import com.blinkback.app.evidence.EvidenceConstants.CLOCK_LABEL

// -----------------------------------------------------------------------
// Pure builder over the Verdict; deterministic like the manifest.
// -----------------------------------------------------------------------
object ReadingsBuilder {

   // --------------------------------------------------------------------
   // The readings text for one find within its sweep.
   // --------------------------------------------------------------------
   fun build(find: LockResult, verdict: Verdict): String = JsonText.render(
      JsonObject(
         listOf(
            "time_source" to JsonString(CLOCK_LABEL),
            "sweep_started_utc" to
               JsonString(PhoneTime.utcIso(verdict.startedAtMs)),
            "sweep_ended_utc" to
               JsonString(PhoneTime.utcIso(verdict.endedAtMs)),
            "top_level" to JsonString(verdict.topLevel().name),
            "finds_in_sweep" to JsonLong(verdict.finds.size.toLong()),
            "this_find" to ManifestBuilder.lock(find),
            "checks" to ManifestBuilder.checks(verdict.checks),
            "steps" to steps(verdict.steps),
            "radio" to radio(verdict.radio),
         ),
      ),
   )

   // --------------------------------------------------------------------
   // Sweep steps in walking order.
   // --------------------------------------------------------------------
   private fun steps(steps: List<SweepStep>): JsonArray = JsonArray(
      steps.sortedBy { it.index }.map {
         JsonObject(
            listOf(
               "index" to JsonLong(it.index.toLong()),
               "spot" to JsonString(it.spot.name),
               "instruction" to JsonString(it.instruction),
               "coverage" to JsonFloat(it.coverage),
               "outcome" to JsonString(it.outcome.name),
               "note" to JsonString(it.note),
            ),
         )
      },
   )

   // --------------------------------------------------------------------
   // Radio hits, strongest first, then by address so ties are stable.
   // --------------------------------------------------------------------
   private fun radio(hits: List<RadioHit>): JsonArray = JsonArray(
      hits.sortedWith(
         compareByDescending<RadioHit> { it.rssiDbm }
            .thenBy { it.address },
      ).map {
         JsonObject(
            listOf(
               "source" to JsonString(it.source.name),
               "name" to JsonString(it.name),
               "address" to JsonString(it.address),
               "rssi_dbm" to JsonLong(it.rssiDbm.toLong()),
               "reason" to JsonString(it.reason),
            ),
         )
      },
   )
}
// ===== end ReadingsBuilder =====
