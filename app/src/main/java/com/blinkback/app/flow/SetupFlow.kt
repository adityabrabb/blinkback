// =====================================================================
// SetupFlow.kt
// The setup screen's buttons: camera permission, the TV-remote IR
// check, the torch self-test, the flashing-light warning and slow
// flash. Results go back into the controller's SetupState.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.capability.StrobeSpeed
import com.blinkback.app.capability.TorchStatus
import com.blinkback.app.ui.state.IrCheckResult
import com.blinkback.app.ui.state.PermissionStatus
import com.blinkback.app.ui.state.TorchTestResult
import kotlinx.coroutines.launch

class SetupFlow internal constructor(private val c: SweepController) {
   // -----------------------------------------------------------------
   // The activity reports the camera permission answer here.
   fun onCameraPermission(granted: Boolean) {
      val status = if (granted) {
         PermissionStatus.GRANTED
      } else {
         PermissionStatus.DENIED
      }
      c.setup = c.setup.copy(cameraPermission = status)
   }

   // -----------------------------------------------------------------
   // TV-remote check: which camera (if any) sees infrared.
   fun runIrCheck(scope: kotlinx.coroutines.CoroutineScope) {
      c.setup = c.setup.copy(irCheck = IrCheckResult.RUNNING, irNote = "")
      scope.launch {
         val cap = c.checks().irCheck()
         c.ir = cap
         c.setup = c.setup.copy(
            irCheck = if (cap.canSeeIr) {
               IrCheckResult.SEES_IR
            } else {
               IrCheckResult.NO_IR
            },
            irNote = if (cap.canSeeIr) {
               SEES_IR_NOTE
            } else {
               cap.skipReport()?.reason ?: ""
            },
         )
      }
   }

   // -----------------------------------------------------------------
   // Torch self-test: a slow torch switches the sweep to slow flash.
   fun runTorchTest(scope: kotlinx.coroutines.CoroutineScope) {
      c.setup = c.setup.copy(torchTest = TorchTestResult.RUNNING)
      scope.launch {
         val r = c.checks().torchTest()
         val result = when {
            r.status != TorchStatus.OK -> TorchTestResult.FAILED
            r.speed == StrobeSpeed.FAST -> TorchTestResult.PASSED
            else -> TorchTestResult.SLOW
         }
         c.setup = c.setup.copy(
            torchTest = result,
            torchNote = r.skipReport()?.reason ?: "",
            slowFlash = c.setup.slowFlash || result == TorchTestResult.SLOW,
         )
      }
   }

   // The user read the flashing-light warning.
   fun onFlashWarningAck(ok: Boolean) {
      c.setup = c.setup.copy(flashWarningAcked = ok)
   }

   // Slow-flash switch on the setup screen.
   fun onSlowFlashChange(slow: Boolean) {
      c.setup = c.setup.copy(slowFlash = slow)
   }

   private companion object {
      const val SEES_IR_NOTE =
         "This phone sees infrared: the IR glow check will run"
   }
}
// ===== end SetupFlow =====
