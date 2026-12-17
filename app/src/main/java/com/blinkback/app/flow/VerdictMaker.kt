// =====================================================================
// VerdictMaker.kt
// Turns a finished sweep into what the screens and the test log need:
// the list of checks with honest skip reasons, the run record, the
// after-find steps and the test-table rows. Pure Kotlin.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.capability.IrCapability
import com.blinkback.app.capability.LightingAdvice
import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.Verdict
import com.blinkback.app.evidence.SafetySteps
import com.blinkback.app.evidence.StoreResult
import com.blinkback.app.telemetry.Lighting
import com.blinkback.app.telemetry.PerfSnapshot
import com.blinkback.app.telemetry.RunRecord
import com.blinkback.app.ui.state.AfterFindState
import com.blinkback.app.ui.state.AfterFindStep
import com.blinkback.app.ui.state.TestRun

object VerdictMaker {
   // -----------------------------------------------------------------
   // Every check, with what ran and why the rest did not.
   fun checks(ir: IrCapability?, radio: CheckReport?): List<CheckReport> =
      listOf(
         CheckReport(Check.BLINK, CheckStatus.RAN, ""),
         CheckReport(Check.POINT_SIZE, CheckStatus.RAN, ""),
         CheckReport(Check.STEP_ASIDE, CheckStatus.RAN, ""),
         irReport(ir),
         radio ?: CheckReport(
            Check.RADIO, CheckStatus.UNAVAILABLE, "Radio scan did not finish",
         ),
         CheckReport(
            Check.LENS_MODEL, CheckStatus.SKIPPED, FlowConstants.NO_LENS_MODEL,
         ),
      )

   // -----------------------------------------------------------------
   // The IR pass only runs once the TV-remote check found an IR camera.
   private fun irReport(ir: IrCapability?): CheckReport {
      if (ir != null && ir.canSeeIr) {
         return CheckReport(Check.IR_GLOW, CheckStatus.RAN, "")
      }
      return ir?.skipReport() ?: CheckReport(
         Check.IR_GLOW, CheckStatus.SKIPPED, FlowConstants.NO_IR_CHECK,
      )
   }

   // -----------------------------------------------------------------
   // The finished sweep as a Verdict.
   fun verdict(r: SweepRun, ir: IrCapability?, endMs: Long): Verdict =
      Verdict(
         finds = r.finds.toList(),
         checks = checks(ir, r.radioStart?.report),
         steps = r.planner.steps,
         radio = r.radioStart?.hits ?: emptyList(),
         startedAtMs = r.startedAtMs,
         endedAtMs = endMs,
      )

   // -----------------------------------------------------------------
   // The run's lighting for the log: "too bright" means lights were on.
   fun lighting(advice: LightingAdvice): Lighting =
      if (advice == LightingAdvice.TOO_BRIGHT) {
         Lighting.LIGHTS_ON
      } else {
         Lighting.DIMMED
      }

   // -----------------------------------------------------------------
   // One CSV row for the public test table.
   fun record(
      runId: String,
      verdict: Verdict,
      lighting: Lighting,
      start: PerfSnapshot,
      end: PerfSnapshot,
      fps: Double?,
   ): RunRecord = RunRecord(
      runId = runId,
      timeMs = verdict.endedAtMs,
      target = FlowConstants.RUN_TARGET,
      distanceM = null,
      lighting = lighting,
      result = verdict.topLevel(),
      checksPassed = verdict.finds.flatMap { it.passed }.toSet(),
      fps = fps,
      batteryStart = start.power.batteryPct,
      batteryEnd = end.power.batteryPct,
      tempStartC = start.power.tempC,
      tempEndC = end.power.tempC,
      notes = "",
   )

   // -----------------------------------------------------------------
   // The after-find screen: where it was, the fixed safety steps, and
   // whether the evidence folder was saved.
   fun afterFind(verdict: Verdict, saved: StoreResult?): AfterFindState {
      val where = verdict.steps
         .firstOrNull { it.outcome == StepOutcome.FOUND }
         ?.spot?.label ?: ""
      val steps = SafetySteps.ALL.map {
         AfterFindStep(it.order, it.english, it.hindi)
      }
      val note = when (saved) {
         is StoreResult.Saved -> saved.note
         is StoreResult.Failed -> saved.reason
         null -> "No evidence saved"
      }
      return AfterFindState(
         level = verdict.topLevel(),
         where = where,
         steps = steps,
         evidenceSaved = saved is StoreResult.Saved,
         evidenceNote = note,
      )
   }

   // -----------------------------------------------------------------
   // Logged runs as test-table rows, newest last.
   fun testRuns(records: List<RunRecord>): List<TestRun> =
      records.mapIndexed { i, r ->
         TestRun(
            number = i + 1,
            hasCamera = r.result >= LockLevel.LOCKED,
            setup = r.target,
            distanceM = r.distanceM ?: 0f,
            lightsOn = r.lighting == Lighting.LIGHTS_ON,
            result = r.result,
            secondsToLock = null,
         )
      }
}
// ===== end VerdictMaker =====
