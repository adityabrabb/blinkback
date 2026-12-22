// =======================================================================
// StepAsideJudgeTest.kt
// The object around a glint is re-found after a sideways shift; a lens
// stays pinned to it, glare slides or vanishes (also over a bright
// button-like patch), and a changed or blank scene cannot be judged.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.LumaFrame
import com.blinkback.app.core.PixelShift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

// -----------------------------------------------------------------------
// Textured object shifted by (30, -6) between before and after.
// -----------------------------------------------------------------------
class StepAsideJudgeTest {
   private val w = 200
   private val h = 160
   private val cx = 100
   private val cy = 80
   private val shiftX = 30
   private val shiftY = -6
   private val judge = StepAsideTest()
   private val candidate = Candidate(1, 101f, 81f, 1.7f, 1f, 10, true)

   // --------------------------------------------------------------------
   // Textured scene seen with the object moved by (ox, oy), plus a 3x3
   // glint whose top-left is at (gx, gy) when gx >= 0.
   // --------------------------------------------------------------------
   private fun scene(
      texture: Texture, ox: Int, oy: Int, gx: Int, gy: Int, seed: Int,
   ): LumaFrame {
      val v = IntArray(w * h) { i -> texture.at(i % w - ox, i / w - oy) }
      if (gx >= 0) Synth.rect(v, w, gx, gy, gx + 3, gy + 3, 255)
      return Synth.frame(v, w, h, 0, true, Random(seed), noise = 3.0)
   }

   // --------------------------------------------------------------------
   // Same scene with a bright 14x14 patch (a white button) under the
   // glint spot, moving with the object.
   // --------------------------------------------------------------------
   private fun buttonScene(
      ox: Int, oy: Int, glint: Boolean, seed: Int,
   ): LumaFrame {
      val v = IntArray(w * h) { i -> object1.at(i % w - ox, i / w - oy) }
      val x = cx + ox
      val y = cy + oy
      Synth.rect(v, w, x - 6, y - 6, x + 8, y + 8, 200)
      if (glint) Synth.rect(v, w, x, y, x + 3, y + 3, 255)
      return Synth.frame(v, w, h, 0, true, Random(seed), noise = 3.0)
   }

   private val object1 = Texture(seed = 5)
   private val before = scene(object1, 0, 0, cx, cy, 1)

   @Test
   fun lensStaysPinnedToItsObject() {
      val after = scene(object1, shiftX, shiftY, cx + shiftX, cy + shiftY, 2)
      val r = judge.judge(before, after, candidate, PixelShift.NONE)
      assertTrue(r.pinned)
      assertTrue(r.driftPx < 1f)
      assertTrue(r.objectMatchScore > 0.9f)
   }

   @Test
   fun glareThatSlidesIsNotPinned() {
      val after = scene(
         object1, shiftX, shiftY, cx + shiftX + 12, cy + shiftY, 3,
      )
      val r = judge.judge(before, after, candidate, PixelShift.NONE)
      assertFalse(r.pinned)
      assertEquals(12f, r.driftPx, 1.5f)
      assertTrue(r.objectMatchScore >= VisionConstants.STEP_MIN_MATCH)
   }

   @Test
   fun glareThatVanishesIsNotPinned() {
      val after = scene(object1, shiftX, shiftY, -1, 0, 4)
      val r = judge.judge(before, after, candidate, PixelShift.NONE)
      assertFalse(r.pinned)
      assertTrue(r.objectMatchScore >= VisionConstants.STEP_MIN_MATCH)
      assertTrue(r.driftPx > VisionConstants.STEP_MAX_DRIFT_PX)
   }

   @Test
   fun glareThatVanishesFromABrightButtonIsNotPinned() {
      val start = buttonScene(0, 0, glint = true, seed = 7)
      val after = buttonScene(shiftX, shiftY, glint = false, seed = 8)
      val r = judge.judge(start, after, candidate, PixelShift.NONE)
      assertFalse(r.pinned)
      assertTrue(r.objectMatchScore >= VisionConstants.STEP_MIN_MATCH)
   }

   @Test
   fun lensOnABrightButtonStaysPinned() {
      val start = buttonScene(0, 0, glint = true, seed = 9)
      val after = buttonScene(shiftX, shiftY, glint = true, seed = 10)
      val r = judge.judge(start, after, candidate, PixelShift.NONE)
      assertTrue(r.pinned)
      assertTrue(r.driftPx < 1f)
   }

   @Test
   fun unmatchedSceneCannotBeJudged() {
      val other = Texture(seed = 99)
      val after = scene(other, 0, 0, cx, cy, 5)
      val r = judge.judge(before, after, candidate, PixelShift.NONE)
      assertFalse(r.pinned)
      assertTrue(r.objectMatchScore < VisionConstants.STEP_MIN_MATCH)
   }

   // The phone did not move, so a pinned glint proves nothing.
   @Test
   fun stillPhoneCannotBeJudged() {
      val after = scene(object1, 2, 1, cx + 2, cy + 1, 11)
      val r = judge.judge(before, after, candidate, PixelShift.NONE)
      assertFalse(r.pinned)
      assertTrue(r.objectMatchScore < VisionConstants.STEP_MIN_MATCH)
   }

   // The phone only turned: the picture moved but glare would survive it.
   @Test
   fun turnInPlaceCannotBeJudged() {
      val after = scene(object1, shiftX, shiftY, cx + shiftX, cy + shiftY, 12)
      val turn = PixelShift(shiftX + 3f, shiftY - 2f)
      val r = judge.judge(before, after, candidate, turn)
      assertFalse(r.pinned)
      assertTrue(r.objectMatchScore < VisionConstants.STEP_MIN_MATCH)
   }

   // The phone moved and turned back to keep the spot in view: the
   // picture hardly shifts, yet the test can still be judged.
   @Test
   fun stepWithTheSpotKeptInViewIsJudged() {
      val after = scene(object1, 2, 1, cx + 2, cy + 1, 13)
      val r = judge.judge(before, after, candidate, PixelShift(-28f, 1f))
      assertTrue(r.pinned)
      assertEquals(30f, r.moved.dx, 0.5f)
   }

   @Test
   fun unknownTurnCannotBeJudged() {
      val after = scene(object1, shiftX, shiftY, cx + shiftX, cy + shiftY, 14)
      assertFalse(judge.judge(before, after, candidate, null).pinned)
   }

   @Test
   fun blankSurfaceCannotBeJudged() {
      val flat = Synth.flat(100, w, h)
      Synth.rect(flat, w, cx, cy, cx + 3, cy + 3, 255)
      val plain = LumaFrame(
         w, h, ByteArray(w * h) { flat[it].toByte() }, 0L, true,
      )
      val r = judge.judge(plain, plain, candidate, PixelShift.NONE)
      assertFalse(r.pinned)
      assertEquals(0f, r.objectMatchScore, 0f)
   }

   @Test
   fun badCandidatePositionsDoNotCrash() {
      val after = scene(object1, shiftX, shiftY, cx + shiftX, cy + shiftY, 6)
      val outside = candidate.copy(x = -50f)
      val nan = candidate.copy(y = Float.NaN, radiusPx = Float.NaN)
      val corner = candidate.copy(x = 0f, y = 0f)
      for (c in listOf(outside, nan, corner)) {
         assertFalse(judge.judge(before, after, c, PixelShift.NONE).pinned)
      }
   }
}
// ===== end StepAsideJudgeTest =====
