// =======================================================================
// TorchSelfTestTest.kt
// The torch self-test: lag of 0, 1 and 3 frames; a ramping torch gets
// the medium strobe; an erratic torch gets hold-still; no
// torch, too few frames and bad values are handled.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.SyntheticFrames.torch
import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckStatus
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TorchSelfTestTest {
   private val pattern = TorchSelfTest.testPattern()

   // --------------------------------------------------------------------
   // A clean torch at this lag: fast strobe, lag measured exactly.
   // --------------------------------------------------------------------
   private fun assertCleanAtLag(lag: Int) {
      val r = TorchSelfTest.analyze(torch(pattern, lag))
      assertEquals(TorchStatus.OK, r.status)
      assertEquals(lag, r.lagFrames)
      assertEquals(StrobeSpeed.FAST, r.speed)
      assertTrue(r.cleanAlternation)
      assertEquals(1f, r.fastAgreement, 0f)
      assertEquals(listOf(true, false), r.pattern())
   }

   // --------------------------------------------------------------------
   // Torch on the very frame it is asked for.
   // --------------------------------------------------------------------
   @Test
   fun lagZero() = assertCleanAtLag(0)

   // --------------------------------------------------------------------
   // Torch one frame late.
   // --------------------------------------------------------------------
   @Test
   fun lagOne() = assertCleanAtLag(1)

   // --------------------------------------------------------------------
   // Torch three frames late; the lead runs rule out lag 1.
   // --------------------------------------------------------------------
   @Test
   fun lagThree() = assertCleanAtLag(3)

   // --------------------------------------------------------------------
   // The test pattern is 3 s at 30 fps and starts dark.
   // --------------------------------------------------------------------
   @Test
   fun testPatternShape() {
      assertEquals(90, pattern.size)
      assertFalse(pattern.first())
      assertTrue(pattern.count { it } in 40..50)
   }

   // --------------------------------------------------------------------
   // A torch needing two frames to change: single frames are half-lit,
   // so the medium [on, on, off, off] strobe is recommended.
   // --------------------------------------------------------------------
   @Test
   fun rampingTorchGetsMedium() {
      val r = TorchSelfTest.analyze(torch(pattern, lag = 1, ramp = true))
      assertEquals(StrobeSpeed.MEDIUM, r.speed)
      assertEquals(1, r.lagFrames)
      assertTrue(r.cleanAlternation)
      assertTrue(r.fastAgreement < 0.5f)
      assertEquals(listOf(true, true, false, false), r.pattern())
   }

   // --------------------------------------------------------------------
   // A torch that ignores the requests gets the hold-still mode.
   // --------------------------------------------------------------------
   @Test
   fun erraticTorchGetsHoldStill() {
      val rnd = Random(7)
      val samples = torch(pattern, 0).map {
         it.copy(meanLuma = if (rnd.nextBoolean()) 180f else 40f)
      }
      val r = TorchSelfTest.analyze(samples)
      assertEquals(TorchStatus.OK, r.status)
      assertEquals(StrobeSpeed.HOLD_STILL, r.speed)
      assertFalse(r.cleanAlternation)
      assertEquals(30, r.runFrames)
   }

   // --------------------------------------------------------------------
   // Brightness that never changes means no torch; the blink check is
   // reported unavailable.
   // --------------------------------------------------------------------
   @Test
   fun noTorch() {
      val samples = torch(pattern, 0).mapIndexed { i, s ->
         s.copy(meanLuma = 50f + (i % 2) * 0.5f)
      }
      val r = TorchSelfTest.analyze(samples)
      assertEquals(TorchStatus.NO_TORCH, r.status)
      assertFalse(r.cleanAlternation)
      val report = r.skipReport()!!
      assertEquals(Check.BLINK, report.check)
      assertEquals(CheckStatus.UNAVAILABLE, report.status)
   }

   // --------------------------------------------------------------------
   // Too few frames, or a torch never asked for, cannot be judged.
   // --------------------------------------------------------------------
   @Test
   fun notEnoughData() {
      val short = TorchSelfTest.analyze(torch(pattern, 0).take(10))
      assertEquals(TorchStatus.NOT_ENOUGH_DATA, short.status)
      assertNull(short.skipReport())
      val neverOn = torch(List(60) { false }, 0)
      val r = TorchSelfTest.analyze(neverOn)
      assertEquals(TorchStatus.NOT_ENOUGH_DATA, r.status)
      assertEquals(TorchStatus.NOT_ENOUGH_DATA,
         TorchSelfTest.analyze(emptyList()).status)
   }

   // --------------------------------------------------------------------
   // A broken brightness value is treated as half-lit, not a crash.
   // --------------------------------------------------------------------
   @Test
   fun badBrightnessIsTolerated() {
      val samples = torch(pattern, 0).toMutableList()
      samples[40] = samples[40].copy(meanLuma = Float.NaN)
      samples[41] = samples[41].copy(meanLuma = -3f)
      assertEquals(StrobeSpeed.FAST, TorchSelfTest.analyze(samples).speed)
   }

   // --------------------------------------------------------------------
   // Hold-still runs last about a second at the measured frame rate.
   // --------------------------------------------------------------------
   @Test
   fun holdRunFollowsFrameRate() {
      val slowFps = torch(pattern, 0, frameNs = 66_666_667L).map {
         it.copy(meanLuma = 50f)
      }
      assertEquals(15, TorchSelfTest.analyze(slowFps).runFrames)
      assertEquals(30, TorchSelfTest.holdRunFrames(0))
      assertEquals(30, TorchSelfTest.holdRunFrames(120))
   }
}
// ===== end TorchSelfTestTest =====
