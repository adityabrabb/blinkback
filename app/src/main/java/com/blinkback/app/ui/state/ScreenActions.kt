// =======================================================================
// ScreenActions.kt
// The callbacks each screen can fire. Screens hold no logic of their
// own: a tap only calls one of these, and the controller decides what
// happens (asking permission, firing ACTION_DIAL, sharing files).
// =======================================================================
package com.blinkback.app.ui.state

// -----------------------------------------------------------------------
// Setup screen taps. Defaults do nothing, so previews and tests can
// pass only the callbacks they care about.
// -----------------------------------------------------------------------
data class SetupActions(
   val onAllowCamera: () -> Unit = {},
   val onRunIrCheck: () -> Unit = {},
   val onRunTorchTest: () -> Unit = {},
   val onFlashWarningAck: (Boolean) -> Unit = {},
   val onSlowFlashChange: (Boolean) -> Unit = {},
   val onStart: () -> Unit = {},
   val onOpenTestTable: () -> Unit = {},
)

// -----------------------------------------------------------------------
// Sweep screen taps.
// -----------------------------------------------------------------------
data class SweepActions(
   val onSkipSpot: () -> Unit = {},
   val onFinish: () -> Unit = {},
)

// -----------------------------------------------------------------------
// Verdict screen taps.
// -----------------------------------------------------------------------
data class VerdictActions(
   val onWhatNext: () -> Unit = {},
   val onSweepAgain: () -> Unit = {},
)

// -----------------------------------------------------------------------
// After-find taps. The controller fires ACTION_DIAL for the calls, so
// the user still confirms the call in the dialer.
// -----------------------------------------------------------------------
data class AfterFindActions(
   val onCall112: () -> Unit = {},
   val onCall181: () -> Unit = {},
   val onShareEvidence: () -> Unit = {},
   val onViewComplaint: () -> Unit = {},
   val onBack: () -> Unit = {},
)

// -----------------------------------------------------------------------
// Test table taps.
// -----------------------------------------------------------------------
data class TestTableActions(
   val onBack: () -> Unit = {},
)

// -----------------------------------------------------------------------
// Every screen's callbacks in one bundle, for the screen host.
// -----------------------------------------------------------------------
data class UiActions(
   val setup: SetupActions = SetupActions(),
   val sweep: SweepActions = SweepActions(),
   val verdict: VerdictActions = VerdictActions(),
   val afterFind: AfterFindActions = AfterFindActions(),
   val testTable: TestTableActions = TestTableActions(),
)
// ===== end ScreenActions =====
