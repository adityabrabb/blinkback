// =======================================================================
// SetupStepTest.kt
// The home button's order, that it agrees with SetupGate about when a
// sweep may start, and the room markers for every step outcome.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.ui.FakeStates
import org.junit.Assert.assertEquals
import org.junit.Test

class SetupStepTest {

   // --------------------------------------------------------------------
   // Camera, torch, flash warning, then ready.
   // --------------------------------------------------------------------
   @Test
   fun stepsComeInOrder() {
      var s = SetupState()
      assertEquals(SetupStep.CAMERA, SetupStep.next(s))
      s = s.copy(cameraPermission = PermissionStatus.GRANTED)
      assertEquals(SetupStep.TORCH, SetupStep.next(s))
      s = s.copy(torchTest = TorchTestResult.FAILED)
      assertEquals(SetupStep.TORCH_FAILED, SetupStep.next(s))
      s = s.copy(torchTest = TorchTestResult.SLOW)
      assertEquals(SetupStep.FLASH, SetupStep.next(s))
      s = s.copy(flashWarningAcked = true)
      assertEquals(SetupStep.READY, SetupStep.next(s))
   }

   // --------------------------------------------------------------------
   // READY shows exactly when the gate lets the sweep start, for every
   // mix of states.
   // --------------------------------------------------------------------
   @Test
   fun readyAgreesWithTheGate() {
      for (cam in PermissionStatus.entries) {
         for (torch in TorchTestResult.entries) {
            for (ir in IrCheckResult.entries) {
               for (ack in listOf(true, false)) {
                  val s = SetupState(
                     cameraPermission = cam, torchTest = torch,
                     irCheck = ir, flashWarningAcked = ack,
                  )
                  assertEquals(
                     "$s", SetupGate.canStart(s),
                     SetupStep.next(s) == SetupStep.READY,
                  )
               }
            }
         }
      }
   }

   // --------------------------------------------------------------------
   // The current place glows whatever its outcome; the rest show theirs.
   // --------------------------------------------------------------------
   @Test
   fun marksFollowTheSteps() {
      val steps = listOf(
         FakeStates.step(0, Spot.BED, StepOutcome.FOUND),
         FakeStates.step(1, Spot.MIRROR, StepOutcome.PENDING),
         FakeStates.step(2, Spot.SOCKETS, StepOutcome.PENDING),
      )
      val marks = RoomMarks.from(steps, now = 1)
      assertEquals(RoomMark.FOUND, marks[Spot.BED])
      assertEquals(RoomMark.NOW, marks[Spot.MIRROR])
      assertEquals(RoomMark.TODO, marks[Spot.SOCKETS])
      assertEquals(null, marks[Spot.SHOWER])
   }
}
// ===== end SetupStepTest =====
