// =======================================================================
// BlinkTrackerStrobeTest.kt
// The whole detector on the strobes the camera really plays (FAST
// [on, off] and SLOW 6/6, in 2 s bursts with 1 s rests) and with the
// phone turning 6 px per frame, as in the slow circle at each spot.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// -----------------------------------------------------------------------
// Lens, empty room, glare and a turning phone under FAST and SLOW.
// -----------------------------------------------------------------------
class BlinkTrackerStrobeTest {
   private val w = Synth.W
   private val strobes = listOf(Strobe.FAST, Strobe.SLOW)

   // ----- Two bursts and the rest between them.
   private val frames = 150

   // ----- Turning test: a wide frame, 6 px per frame, lens on row 60.
   private val panW = 400
   private val panPx = 6
   private val panFrames = 48
   private val lensWorldX = 380
   private val room = Texture(seed = 11, cell = 16)

   // --------------------------------------------------------------------
   // A 3x3 lens at (80..82, 60..62), bright only when the torch is lit.
   // --------------------------------------------------------------------
   private fun lens(scene: IntArray, lit: Boolean) {
      if (lit) Synth.rect(scene, w, 80, 60, 83, 63, 250)
   }

   // --------------------------------------------------------------------
   // Textured room turning past the phone, plus the lens fixed in it.
   // --------------------------------------------------------------------
   private fun turning(withLens: Boolean) =
      { scene: IntArray, lit: Boolean, i: Int ->
         val offset = i * panPx
         Synth.addTexture(scene, panW, room, offset)
         val x = lensWorldX - offset
         if (withLens && lit) Synth.rect(scene, panW, x, 60, x + 3, 63, 250)
      }

   // --------------------------------------------------------------------
   // Runs one strobe through a fresh tracker over a turning room.
   // --------------------------------------------------------------------
   private fun turn(strobe: Strobe, withLens: Boolean): List<Candidate> =
      Synth.run(
         BlinkTracker(), strobe, panFrames, 1, 40, panW, turning(withLens),
      )

   @Test
   fun lensIsFoundUnderFastAndSlowBurstsWithRests() {
      for (strobe in strobes) {
         val found = Synth.run(BlinkTracker(), strobe, frames, 1, 41) {
            s, lit, _ -> lens(s, lit)
         }
         assertEquals("$strobe", 1, found.size)
         assertEquals(81f, found[0].x, 1f)
         assertTrue(found[0].pointLike)
         assertTrue(found[0].blinkScore >= 0.9f)
         val pairs = found[0].blinkPairs
         assertTrue("$strobe", pairs >= VisionConstants.LOCK_MIN_BLINK_PAIRS)
      }
   }

   @Test
   fun emptyRoomGivesNothingUnderFastAndSlow() {
      for (strobe in strobes) for (seed in 42 until 45) {
         val found = Synth.run(BlinkTracker(), strobe, frames, 2, seed) {
            _, _, _ ->
         }
         assertTrue("$strobe seed $seed", found.isEmpty())
      }
   }

   @Test
   fun glareStreakIsNotPointLikeUnderFastAndSlow() {
      for (strobe in strobes) {
         val found = Synth.run(BlinkTracker(), strobe, frames, 1, 46) {
            s, lit, _ -> if (lit) Synth.rect(s, w, 40, 30, 70, 34, 200)
         }
         assertTrue("$strobe", found.none { it.pointLike })
      }
   }

   @Test
   fun oneSlowFlashIsNotEnoughButAFewAre() {
      // ----- Camera idle for 24 frames, then 6/6 flashes.
      val one = Strobe(6, 6, burst = 12, rest = 1000, delay = 24)
      val three = one.copy(burst = 36)
      val paint = { s: IntArray, lit: Boolean, _: Int -> lens(s, lit) }
      val afterOne = Synth.run(BlinkTracker(), one, 60, 0, 47, w, paint)
      assertTrue(afterOne.isEmpty())
      val afterThree = Synth.run(BlinkTracker(), three, 72, 0, 47, w, paint)
      assertEquals(1, afterThree.size)
   }

   @Test
   fun lensIsFollowedWhileThePhoneTurns() {
      for (strobe in strobes) {
         val found = turn(strobe, withLens = true)
         val points = found.filter { it.pointLike }
         assertEquals("$strobe", 1, points.size)
         assertEquals(61f, points[0].y, 1.5f)
         assertTrue(points[0].blinkScore >= 0.9f)
         val pairs = points[0].blinkPairs
         assertTrue("$strobe", pairs >= VisionConstants.LOCK_MIN_BLINK_PAIRS)
      }
   }

   @Test
   fun turningEmptyRoomGivesNoPointCandidates() {
      for (strobe in strobes) {
         val found = turn(strobe, withLens = false)
         assertTrue("$strobe", found.none { it.pointLike })
      }
   }
}
// ===== end BlinkTrackerStrobeTest =====
