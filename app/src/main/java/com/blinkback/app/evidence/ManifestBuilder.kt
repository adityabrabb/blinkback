// =======================================================================
// ManifestBuilder.kt
// Builds manifest.json: every file with its kind and SHA-256, the lock
// result, the checks, the app version and phone-clock times. This text
// is what gets signed, so it is built deterministically: fixed key
// order, files sorted by name, check sets sorted by enum order.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.EvidenceItem
import com.blinkback.app.core.LockResult
import com.blinkback.app.evidence.EvidenceConstants.CLOCK_LABEL
import com.blinkback.app.evidence.EvidenceConstants.MANIFEST_FORMAT

// -----------------------------------------------------------------------
// Everything the manifest records.
//   folderName    the pack folder
//   items         files already written, each with its hash
//   find          the lock result being reported
//   checks        how each check went over the whole sweep
//   appVersion    versionName of the app that made the pack
//   createdAtMs   phone clock when the manifest was built
// -----------------------------------------------------------------------
data class ManifestInput(
   val folderName: String,
   val items: List<EvidenceItem>,
   val find: LockResult,
   val checks: List<CheckReport>,
   val appVersion: String,
   val createdAtMs: Long,
)

// -----------------------------------------------------------------------
// Pure builder: same input, same bytes.
// -----------------------------------------------------------------------
object ManifestBuilder {

   // --------------------------------------------------------------------
   // The manifest text, ready to write and sign.
   // --------------------------------------------------------------------
   fun build(input: ManifestInput): String = JsonText.render(
      JsonObject(
         listOf(
            "format" to JsonString(MANIFEST_FORMAT),
            "folder" to JsonString(input.folderName),
            "app_version" to JsonString(input.appVersion),
            "time_source" to JsonString(CLOCK_LABEL),
            "created_at_ms" to JsonLong(input.createdAtMs),
            "created_at_utc" to
               JsonString(PhoneTime.utcIso(input.createdAtMs)),
            "lock" to lock(input.find),
            "checks" to checks(input.checks),
            "files" to files(input.items),
         ),
      ),
   )

   // --------------------------------------------------------------------
   // The lock decision and which checks it passed, failed or skipped.
   // --------------------------------------------------------------------
   fun lock(find: LockResult): JsonObject = JsonObject(
      listOf(
         "level" to JsonString(find.level.name),
         "summary" to JsonString(find.summary),
         "checks_passed" to checkSet(find.passed),
         "checks_failed" to checkSet(find.failed),
         "checks_not_run" to checkSet(find.notRun),
         "candidate" to candidate(find.candidate),
      ),
   )

   // --------------------------------------------------------------------
   // Where the glint was in the frame and how it behaved.
   // --------------------------------------------------------------------
   private fun candidate(c: Candidate): JsonObject = JsonObject(
      listOf(
         "id" to JsonLong(c.id.toLong()),
         "x_px" to JsonFloat(c.x),
         "y_px" to JsonFloat(c.y),
         "radius_px" to JsonFloat(c.radiusPx),
         "blink_score" to JsonFloat(c.blinkScore),
         "blink_pairs" to JsonLong(c.blinkPairs.toLong()),
         "point_like" to JsonBool(c.pointLike),
      ),
   )

   // --------------------------------------------------------------------
   // A set of checks in enum order, so set iteration order never leaks.
   // --------------------------------------------------------------------
   private fun checkSet(set: Set<Check>): JsonArray =
      JsonArray(set.sortedBy { it.ordinal }.map { JsonString(it.name) })

   // --------------------------------------------------------------------
   // Sweep-wide check reports, one per check, in enum order.
   // --------------------------------------------------------------------
   fun checks(reports: List<CheckReport>): JsonArray = JsonArray(
      reports.sortedBy { it.check.ordinal }.map {
         JsonObject(
            listOf(
               "check" to JsonString(it.check.name),
               "status" to JsonString(it.status.name),
               "reason" to JsonString(it.reason),
            ),
         )
      },
   )

   // --------------------------------------------------------------------
   // Every file with kind, hash and phone-clock time, sorted by name.
   // --------------------------------------------------------------------
   private fun files(items: List<EvidenceItem>): JsonArray = JsonArray(
      items.sortedBy { it.fileName }.map {
         JsonObject(
            listOf(
               "name" to JsonString(it.fileName),
               "kind" to JsonString(it.kind.name),
               "sha256" to JsonString(it.sha256Hex),
               "created_at_ms" to JsonLong(it.createdAtMs),
               "created_at_utc" to
                  JsonString(PhoneTime.utcIso(it.createdAtMs)),
            ),
         )
      },
   )
}
// ===== end ManifestBuilder =====
