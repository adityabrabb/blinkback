// =======================================================================
// SetupGateTest.kt
// The sweep starts only with camera, a working torch and the flash
// warning read; every blocker is named, and IR never blocks.
// =======================================================================
package com.blinkback.app.ui.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupGateTest {

   private val ready = SetupState(
      cameraPermission = PermissionStatus.GRANTED,
      torchTest = TorchTestResult.PASSED,
      flashWarningAcked = true,
   )

   // --------------------------------------------------------------------
   // A fresh install lists camera, torch and warning, in that order.
   // --------------------------------------------------------------------
   @Test
   fun freshStateListsEveryBlockerInOrder() {
      val b = SetupGate.blockers(SetupState())
      assertEquals(3, b.size)
      assertTrue(b[0].contains("camera", ignoreCase = true))
      assertTrue(b[1].contains("torch", ignoreCase = true))
      assertTrue(b[2].contains("flashing", ignoreCase = true))
      assertFalse(SetupGate.canStart(SetupState()))
   }

   // --------------------------------------------------------------------
   // Ready state starts even though the IR check never ran or found no
   // IR: the verdict lists IR as skipped instead.
   // --------------------------------------------------------------------
   @Test
   fun irIsOptional() {
      assertTrue(SetupGate.canStart(ready))
      assertTrue(SetupGate.canStart(ready.copy(irCheck = IrCheckResult.NO_IR)))
   }

   // --------------------------------------------------------------------
   // A slow torch still allows the hold-still mode.
   // --------------------------------------------------------------------
   @Test
   fun slowTorchIsEnough() {
      val slow = ready.copy(torchTest = TorchTestResult.SLOW)
      assertTrue(SetupGate.canStart(slow))
   }

   // --------------------------------------------------------------------
   // Denied camera, a failed torch or a running test each block, with
   // their own words.
   // --------------------------------------------------------------------
   @Test
   fun eachBlockerHasItsOwnReason() {
      val denied = SetupGate.blockers(
         ready.copy(cameraPermission = PermissionStatus.DENIED),
      )
      assertTrue(denied.single().contains("Settings"))
      val noTorch = SetupGate.blockers(
         ready.copy(torchTest = TorchTestResult.FAILED),
      )
      assertTrue(noTorch.single().contains("Torch did not respond"))
      val irBusy = SetupGate.blockers(
         ready.copy(irCheck = IrCheckResult.RUNNING),
      )
      assertEquals(listOf("Wait for the IR check"), irBusy)
   }
}
// ===== end SetupGateTest =====
