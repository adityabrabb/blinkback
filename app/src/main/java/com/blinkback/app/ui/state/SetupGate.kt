// =======================================================================
// SetupGate.kt
// Decides whether a sweep may start, and says in plain words what is
// still missing, so the start button is never silently greyed out.
// =======================================================================
package com.blinkback.app.ui.state

// -----------------------------------------------------------------------
// Pure rules over SetupState. The IR check is optional: when it has not
// run, the verdict lists IR as skipped instead of blocking the sweep.
// -----------------------------------------------------------------------
object SetupGate {

   // --------------------------------------------------------------------
   // Everything that still blocks the sweep, in the order to fix it.
   // Empty means the sweep can start.
   // --------------------------------------------------------------------
   fun blockers(state: SetupState): List<String> {
      val out = mutableListOf<String>()
      when (state.cameraPermission) {
         PermissionStatus.GRANTED -> Unit
         PermissionStatus.NOT_ASKED -> out += "Allow the camera"
         PermissionStatus.DENIED ->
            out += "Camera is blocked: allow it in phone Settings"
      }
      when (state.torchTest) {
         TorchTestResult.PASSED, TorchTestResult.SLOW -> Unit
         TorchTestResult.NOT_RUN -> out += "Run the torch test"
         TorchTestResult.RUNNING -> out += "Wait for the torch test"
         TorchTestResult.FAILED ->
            out += "Torch did not respond: the glint check needs it"
      }
      if (state.irCheck == IrCheckResult.RUNNING) {
         out += "Wait for the IR check"
      }
      if (!state.flashWarningAcked) {
         out += "Read the flashing-light warning"
      }
      return out
   }

   // --------------------------------------------------------------------
   // True when nothing blocks the sweep.
   // --------------------------------------------------------------------
   fun canStart(state: SetupState): Boolean = blockers(state).isEmpty()
}
// ===== end SetupGate =====
