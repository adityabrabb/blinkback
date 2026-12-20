// =======================================================================
// SetupStep.kt
// The one thing to do next before a sweep can start, so the home screen
// needs a single button. Follows the same order as SetupGate.
// =======================================================================
package com.blinkback.app.ui.state

// -----------------------------------------------------------------------
// Each step with its button text, and the sentence above the button.
//   busy   nothing to tap: wait for a test to end
// -----------------------------------------------------------------------
enum class SetupStep(
   val button: String,
   val note: String,
   val busy: Boolean = false,
) {
   CAMERA(
      "Allow camera",
      "BlinkBack needs the camera to see a lens shine back. Pictures stay " +
         "on this phone.",
   ),
   CAMERA_BLOCKED(
      "Allow camera",
      "The camera is blocked. Allow it for BlinkBack in phone Settings.",
   ),
   TORCH(
      "Test the torch",
      "Point the phone at something nearby. It takes 3 seconds.",
   ),
   TORCH_FAILED(
      "Test again",
      "No light came back. Move closer to a wall or a bed and try again.",
   ),
   TORCH_RUNNING("Testing the torch", "Hold still.", busy = true),
   IR_RUNNING("Looking for infrared", "Keep pressing the remote.", true),
   FLASH(
      "I understand",
      "The torch flashes several times a second. If flashing light " +
         "affects you, turn on slow flash or ask someone else to sweep.",
   ),
   READY("Start", "Dim the lights first. A lens shines best in the dark.");

   companion object {

      // -----------------------------------------------------------------
      // The next step for a setup state; READY when nothing is left.
      // -----------------------------------------------------------------
      fun next(s: SetupState): SetupStep = when {
         s.cameraPermission == PermissionStatus.NOT_ASKED -> CAMERA
         s.cameraPermission == PermissionStatus.DENIED -> CAMERA_BLOCKED
         s.torchTest == TorchTestResult.NOT_RUN -> TORCH
         s.torchTest == TorchTestResult.FAILED -> TORCH_FAILED
         s.torchTest == TorchTestResult.RUNNING -> TORCH_RUNNING
         s.irCheck == IrCheckResult.RUNNING -> IR_RUNNING
         !s.flashWarningAcked -> FLASH
         else -> READY
      }
   }
}
// ===== end SetupStep =====
