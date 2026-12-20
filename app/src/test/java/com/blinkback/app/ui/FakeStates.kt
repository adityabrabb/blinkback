// =======================================================================
// FakeStates.kt
// Realistic made-up sweeps and screen states, shared by the logic tests
// and the screenshot tests. Built through the real builders where one
// exists, so the screenshots show what the controller would show.
// =======================================================================
package com.blinkback.app.ui

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.SweepStep
import com.blinkback.app.core.Verdict
import com.blinkback.app.ui.state.CandidateOverlay
import com.blinkback.app.ui.state.IrCheckResult
import com.blinkback.app.ui.state.LightingHint
import com.blinkback.app.ui.state.PermissionStatus
import com.blinkback.app.ui.state.RoomMarks
import com.blinkback.app.ui.state.SetupState
import com.blinkback.app.ui.state.SpotProgress
import com.blinkback.app.ui.state.SweepState
import com.blinkback.app.ui.state.TorchTestResult

// -----------------------------------------------------------------------
// Fixture factory. Everything is a function so tests can't share state.
// -----------------------------------------------------------------------
object FakeStates {

   // --------------------------------------------------------------------
   // A lock result with the given level and passed checks.
   // --------------------------------------------------------------------
   fun lock(
      id: Int,
      level: LockLevel,
      passed: Set<Check>,
      summary: String,
   ): LockResult = LockResult(
      Candidate(id, 400f, 300f, 3f, 0.92f, 8, true),
      level, passed, emptySet(), emptySet(), summary,
   )

   // --------------------------------------------------------------------
   // A sweep step with an outcome and note.
   // --------------------------------------------------------------------
   fun step(i: Int, spot: Spot, outcome: StepOutcome, note: String = "") =
      SweepStep(i, spot, "", 1f, outcome, note)

   // --------------------------------------------------------------------
   // A first-run setup with nothing done yet.
   // --------------------------------------------------------------------
   fun setupFresh(): SetupState = SetupState()

   // --------------------------------------------------------------------
   // A setup where everything has run and the sweep can start.
   // --------------------------------------------------------------------
   fun setupReady(): SetupState = SetupState(
      cameraPermission = PermissionStatus.GRANTED,
      irCheck = IrCheckResult.SEES_IR,
      irNote = "The selfie camera sees the remote's IR best.",
      torchTest = TorchTestResult.PASSED,
      torchNote = "Torch blinks 8 times a second on this phone.",
      flashWarningAcked = true,
      slowFlash = false,
   )

   // --------------------------------------------------------------------
   // Mid-sweep at the switch board with three rings of each level.
   // --------------------------------------------------------------------
   fun sweepLocked(): SweepState = SweepState(
      stepIndex = 5,
      stepCount = 9,
      spot = Spot.SOCKETS,
      instruction = "Hold the phone 1 m from the switch board and move " +
         "slowly left to right.",
      coverage = 0.64f,
      overlays = listOf(
         CandidateOverlay(3, 0.22f, 0.70f, LockLevel.LENS_LIKE),
         CandidateOverlay(2, 0.80f, 0.18f, LockLevel.LOCKED),
         CandidateOverlay(1, 0.58f, 0.46f, LockLevel.CONFIRMED),
      ),
      torchOn = true,
      lighting = LightingHint.TOO_BRIGHT,
      progress = SpotProgress(4, 4, 1, 5),
      marks = RoomMarks.from(
         listOf(
            step(0, Spot.BED, StepOutcome.CLEAR),
            step(1, Spot.SHOWER, StepOutcome.CLEAR),
            step(2, Spot.TOILET, StepOutcome.CLEAR),
            step(3, Spot.MIRROR, StepOutcome.LENS_LIKE),
            step(4, Spot.SMOKE_DETECTOR, StepOutcome.CLEAR),
            step(5, Spot.SOCKETS, StepOutcome.PENDING),
            step(6, Spot.CHARGERS, StepOutcome.PENDING),
            step(7, Spot.CLOCK_OR_DECOR, StepOutcome.PENDING),
            step(8, Spot.GEYSER_OR_VENT, StepOutcome.PENDING),
         ),
         now = 5,
      ),
   )

   // --------------------------------------------------------------------
   // Every check as the sweep reported it, one skipped, one missing on
   // this phone.
   // --------------------------------------------------------------------
   fun checks(irStatus: CheckStatus, irReason: String) = listOf(
      CheckReport(Check.BLINK, CheckStatus.RAN, ""),
      CheckReport(Check.POINT_SIZE, CheckStatus.RAN, ""),
      CheckReport(Check.STEP_ASIDE, CheckStatus.RAN, ""),
      CheckReport(Check.IR_GLOW, irStatus, irReason),
      CheckReport(
         Check.RADIO, CheckStatus.SKIPPED,
         "Radio skipped: nearby-devices permission was denied",
      ),
      CheckReport(
         Check.LENS_MODEL, CheckStatus.UNAVAILABLE,
         "No lens model in this prototype build",
      ),
   )

   // --------------------------------------------------------------------
   // A sweep that found a confirmed charger camera and a lens-like spot.
   // --------------------------------------------------------------------
   fun verdictFound(): Verdict = Verdict(
      finds = listOf(
         lock(
            7, LockLevel.LENS_LIKE, setOf(Check.BLINK),
            "Blinks with the torch but slid when you stepped aside.",
         ),
         lock(
            4, LockLevel.CONFIRMED,
            setOf(Check.BLINK, Check.POINT_SIZE, Check.STEP_ASIDE,
               Check.IR_GLOW),
            "A lens in the charger left of the bed, with IR LEDs round it.",
         ),
      ),
      checks = checks(CheckStatus.RAN, ""),
      steps = listOf(
         step(0, Spot.BED, StepOutcome.CLEAR),
         step(1, Spot.MIRROR, StepOutcome.LENS_LIKE, "Shiny screw head?"),
         step(2, Spot.CHANGING_SPOT, StepOutcome.CLEAR),
         step(3, Spot.CHARGERS, StepOutcome.FOUND, "Charger left of bed"),
         step(4, Spot.SMOKE_DETECTOR, StepOutcome.SKIPPED, "Too high"),
      ),
      radio = emptyList(),
      startedAtMs = 0L,
      endedAtMs = 60_000L,
   )

   // --------------------------------------------------------------------
   // A sweep with no find, IR not possible on this phone, one spot
   // skipped.
   // --------------------------------------------------------------------
   fun verdictNone(): Verdict = Verdict(
      finds = emptyList(),
      checks = checks(
         CheckStatus.UNAVAILABLE,
         "IR skipped: this phone's cameras can't see infrared",
      ),
      steps = listOf(
         step(0, Spot.BED, StepOutcome.CLEAR),
         step(1, Spot.SHOWER, StepOutcome.CLEAR),
         step(2, Spot.MIRROR, StepOutcome.CLEAR),
         step(3, Spot.SOCKETS, StepOutcome.CLEAR),
         step(4, Spot.CHARGERS, StepOutcome.CLEAR),
         step(5, Spot.GEYSER_OR_VENT, StepOutcome.SKIPPED, "Out of reach"),
      ),
      radio = emptyList(),
      startedAtMs = 0L,
      endedAtMs = 75_000L,
   )
}
// ===== end FakeStates =====
