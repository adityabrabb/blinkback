// =======================================================================
// VerdictStateBuilder.kt
// Turns the core Verdict into what the verdict screen shows. Every
// check appears exactly once: a check the sweep never reported is
// listed as skipped, so the screen never claims a check that did not
// run.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.Verdict

// -----------------------------------------------------------------------
// Pure builder; no Android, no clocks.
// -----------------------------------------------------------------------
object VerdictStateBuilder {

   // ----- Reason shown for a check missing from the sweep's reports.
   const val NOT_REPORTED = "Not run in this sweep"

   // ----- What a phone cannot do, for the user to do by hand.
   val BY_HAND: List<String> = listOf(
      "Shine your torch into small holes in chargers, sockets, " +
         "clocks and smoke detectors.",
      "Unplug chargers and adapters you did not bring.",
      "Cover or turn away anything you are still unsure about.",
   )

   // --------------------------------------------------------------------
   // The full verdict screen state.
   // --------------------------------------------------------------------
   fun build(verdict: Verdict): VerdictState {
      val finds = findLines(verdict.finds)
      val cameras = finds.count { LevelWords.isCamera(it.level) }
      val lensLike = finds.count { it.level == LockLevel.LENS_LIKE }
      val progress = SpotProgress.from(verdict.steps)
      val swept = progress.viewpointsDone + progress.hidingDone
      return VerdictState(
         headline = VerdictHeadline.headline(cameras, lensLike, swept),
         subline = VerdictHeadline.subline(cameras, lensLike, swept),
         topLevel = finds.firstOrNull()?.level ?: LockLevel.NONE,
         finds = finds,
         checks = checkLines(verdict.checks),
         spots = verdict.steps.sortedBy { it.index }.map {
            SpotLine(
               it.spot, it.spot.label, it.outcome,
               CheckWords.outcome(it.outcome), it.note,
            )
         },
         coverage = progress,
         byHand = BY_HAND,
      )
   }

   // --------------------------------------------------------------------
   // Find cards for LENS_LIKE and above, strongest first.
   // --------------------------------------------------------------------
   fun findLines(finds: List<LockResult>): List<FindLine> =
      finds
         .filter { it.level != LockLevel.NONE }
         .sortedByDescending { it.level }
         .map { r ->
            FindLine(
               level = r.level,
               tag = LevelWords.tag(r.level),
               summary = r.summary,
               passed = Check.entries
                  .filter { it in r.passed }
                  .map { CheckWords.name(it) },
            )
         }

   // --------------------------------------------------------------------
   // One row per Check in enum order. The first report for a check
   // wins; checks with no report are listed as skipped.
   // --------------------------------------------------------------------
   fun checkLines(reports: List<CheckReport>): List<CheckLine> =
      Check.entries.map { check ->
         val report = reports.firstOrNull { it.check == check }
            ?: CheckReport(check, CheckStatus.SKIPPED, NOT_REPORTED)
         CheckLine(
            name = CheckWords.name(check),
            status = report.status,
            statusText = CheckWords.status(report.status),
            reason = report.reason,
         )
      }
}
// ===== end VerdictStateBuilder =====
