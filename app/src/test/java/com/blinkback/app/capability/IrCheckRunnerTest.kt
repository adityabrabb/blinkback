// =======================================================================
// IrCheckRunnerTest.kt
// Choosing the camera for the IR pass: the stronger camera wins, a
// phone that sees nothing skips IR with the reason, a test that proved
// nothing asks for a retry instead of calling the phone IR-blind, a
// failing camera does not stop the other, and ids are cleaned.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.SyntheticFrames.frame
import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.LumaFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IrCheckRunnerTest {

   // --------------------------------------------------------------------
   // A remote flickering at this brightness; null = nothing seen.
   // --------------------------------------------------------------------
   private fun remote(level: Int?): List<LumaFrame> =
      List(30) { i -> frame(if (level != null && i % 2 == 0) level else null) }

   // --------------------------------------------------------------------
   // A source serving fixed frames per id; missing ids throw.
   // --------------------------------------------------------------------
   private class FakeSource(
      private val byId: Map<String, List<LumaFrame>>,
   ) : IrFrameSource {
      val calls = mutableListOf<String>()

      override suspend fun record(cameraId: String): List<LumaFrame> {
         calls += cameraId
         return byId[cameraId] ?: error("camera $cameraId failed")
      }
   }

   // --------------------------------------------------------------------
   // Picks the camera that sees the remote more strongly.
   // --------------------------------------------------------------------
   @Test
   fun picksStrongerCamera() = runBlocking {
      val src = FakeSource(mapOf("0" to remote(130), "1" to remote(250)))
      val cap = IrCheckRunner(src).run(listOf("0", "1"))
      assertEquals("1", cap.cameraId)
      assertTrue(cap.canSeeIr)
      assertNull(cap.skipReport())
      assertTrue(cap.strength() > 0.9f)
   }

   // --------------------------------------------------------------------
   // Equal sightings go to the camera tried first (the back camera).
   // --------------------------------------------------------------------
   @Test
   fun tieGoesToFirstCamera() = runBlocking {
      val src = FakeSource(mapOf("0" to remote(200), "1" to remote(200)))
      assertEquals("0", IrCheckRunner(src).run(listOf("0", "1")).cameraId)
   }

   // --------------------------------------------------------------------
   // Neither camera sees it: IR is unavailable, and the verdict says so.
   // --------------------------------------------------------------------
   @Test
   fun noCameraSeesInfrared() = runBlocking {
      val src = FakeSource(mapOf("0" to remote(null), "1" to remote(null)))
      val cap = IrCheckRunner(src).run(listOf("0", "1"))
      assertFalse(cap.canSeeIr)
      assertEquals(0f, cap.strength(), 0f)
      val report = cap.skipReport()!!
      assertEquals(Check.IR_GLOW, report.check)
      assertEquals(CheckStatus.UNAVAILABLE, report.status)
      assertEquals(CapabilityConstants.IR_CANT_SEE, report.reason)
      assertFalse(cap.needsRetry)
   }

   // --------------------------------------------------------------------
   // Runs IR on cameras "0" and "1" with these frames (null = the
   // camera fails) and checks the skip reads as inconclusive.
   // --------------------------------------------------------------------
   private fun assertInconclusive(
      back: List<LumaFrame>?,
      front: List<LumaFrame>?,
   ) = runBlocking {
      val byId = listOf("0" to back, "1" to front)
         .mapNotNull { (id, f) -> f?.let { id to it } }.toMap()
      val cap = IrCheckRunner(FakeSource(byId)).run(listOf("0", "1"))
      assertFalse(cap.canSeeIr)
      assertTrue(cap.needsRetry)
      assertEquals(
         CapabilityConstants.IR_INCONCLUSIVE,
         cap.skipReport()!!.reason,
      )
   }

   // --------------------------------------------------------------------
   // Room flicker on one camera proves nothing about its IR filter.
   // --------------------------------------------------------------------
   @Test
   fun roomFlickerIsInconclusive() {
      val flicker = List(30) { i ->
         frame(null, background = if (i % 2 == 0) 200 else 20)
      }
      assertInconclusive(flicker, remote(null))
   }

   // --------------------------------------------------------------------
   // Too few frames from a camera cannot show it is IR-blind.
   // --------------------------------------------------------------------
   @Test
   fun tooFewFramesIsInconclusive() =
      assertInconclusive(remote(200).take(5), remote(null))

   // --------------------------------------------------------------------
   // Hand shake against a steady light is not "can't see".
   // --------------------------------------------------------------------
   @Test
   fun handShakeIsInconclusive() {
      val shaky = List(30) { i ->
         frame(230, spotX = if (i % 2 == 0) 100 else 116)
      }
      assertInconclusive(remote(null), shaky)
   }

   // --------------------------------------------------------------------
   // The back camera saw nothing but the front one (often the
   // IR-transparent one) failed to open: not proof of an IR-blind phone.
   // --------------------------------------------------------------------
   @Test
   fun failedPlusNothingIsInconclusive() =
      assertInconclusive(remote(null), null)

   // --------------------------------------------------------------------
   // An injected dispatcher runs the analysis with the same result.
   // --------------------------------------------------------------------
   @Test
   fun injectedDispatcherIsUsed() = runBlocking {
      val src = FakeSource(mapOf("0" to remote(200)))
      val runner = IrCheckRunner(src, Dispatchers.Unconfined)
      assertEquals("0", runner.run(listOf("0")).cameraId)
   }

   // --------------------------------------------------------------------
   // A camera that throws is recorded as failed; the other still runs.
   // --------------------------------------------------------------------
   @Test
   fun failingCameraIsSkipped() = runBlocking {
      val src = FakeSource(mapOf("1" to remote(200)))
      val cap = IrCheckRunner(src).run(listOf("0", "1"))
      assertEquals("1", cap.cameraId)
      assertEquals(listOf("0"), cap.failed)
   }

   // --------------------------------------------------------------------
   // Every camera failing gives its own reason.
   // --------------------------------------------------------------------
   @Test
   fun allCamerasFailing() = runBlocking {
      val cap = IrCheckRunner(FakeSource(emptyMap())).run(listOf("0", "1"))
      assertEquals(
         CapabilityConstants.IR_CAMERA_FAILED,
         cap.skipReport()!!.reason,
      )
      assertFalse(cap.needsRetry)
   }

   // --------------------------------------------------------------------
   // No ids: nothing is opened and IR is reported unavailable.
   // --------------------------------------------------------------------
   @Test
   fun noCameraIds() = runBlocking {
      val src = FakeSource(emptyMap())
      val cap = IrCheckRunner(src).run(emptyList())
      assertTrue(src.calls.isEmpty())
      assertEquals(CapabilityConstants.IR_NO_CAMERA, cap.skipReport()!!.reason)
   }

   // --------------------------------------------------------------------
   // Blank and repeated ids are dropped, so no camera opens twice.
   // --------------------------------------------------------------------
   @Test
   fun idsAreCleaned() = runBlocking {
      val src = FakeSource(mapOf("0" to remote(200)))
      IrCheckRunner(src).run(listOf("0", "", " ", "0"))
      assertEquals(listOf("0"), src.calls)
   }
}
// ===== end IrCheckRunnerTest =====
