// =======================================================================
// BlinkTrackerTest.kt
// End to end on synthetic strobed frames: a lens that shines back only
// with the torch becomes a steady candidate; glare is not point-like;
// an empty noisy room and an always-on lamp give nothing.
// =======================================================================
package com.blinkback.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// -----------------------------------------------------------------------
// Feeds strobed synthetic rooms through the whole detector.
// -----------------------------------------------------------------------
class BlinkTrackerTest {
   private val w = Synth.W

   // --------------------------------------------------------------------
   // A 3x3 lens at (80..82, 60..62), bright only when the torch is lit.
   // --------------------------------------------------------------------
   private fun lens(scene: IntArray, lit: Boolean) {
      if (lit) Synth.rect(scene, w, 80, 60, 83, 63, 250)
   }

   @Test
   fun lensBrightOnlyInOnFramesBecomesAStrongCandidate() {
      val found = Synth.sweep(BlinkTracker(), 40, 0, 21, ::lens)
      assertEquals(1, found.size)
      val c = found[0]
      assertEquals(81f, c.x, 1f)
      assertEquals(61f, c.y, 1f)
      assertTrue(c.pointLike)
      assertTrue(c.blinkScore >= 0.9f)
      assertTrue(c.blinkPairs >= VisionConstants.LOCK_MIN_BLINK_PAIRS)
   }

   @Test
   fun twoPixelLensIsStillFound() {
      val found = Synth.sweep(BlinkTracker(), 40, 0, 22) { s, lit ->
         if (lit) Synth.rect(s, w, 50, 90, 52, 92, 240)
      }
      assertEquals(1, found.size)
      assertTrue(found[0].pointLike)
   }

   @Test
   fun torchLagOfTwoFramesStillFindsTheLens() {
      val found = Synth.sweep(BlinkTracker(), 40, 2, 23, ::lens)
      assertEquals(1, found.size)
      assertTrue(found[0].blinkScore >= 0.9f)
   }

   @Test
   fun downsampledDiffReportsFramePixels() {
      val found = Synth.sweep(BlinkTracker(downsample = 2), 40, 1, 24, ::lens)
      assertEquals(1, found.size)
      assertEquals(81f, found[0].x, 1.5f)
      assertEquals(61f, found[0].y, 1.5f)
   }

   @Test
   fun elongatedGlareIsNotPointLike() {
      val found = Synth.sweep(BlinkTracker(), 40, 0, 25) { s, lit ->
         if (lit) Synth.rect(s, w, 40, 30, 70, 34, 200)
      }
      assertTrue(found.none { it.pointLike })
   }

   @Test
   fun emptyNoisyRoomGivesNoCandidatesOver40Frames() {
      val tracker = BlinkTracker()
      for (seed in 30 until 35) {
         tracker.reset()
         val found = Synth.sweep(tracker, 40, 1, seed) { _, _ -> }
         assertTrue("seed $seed", found.isEmpty())
      }
   }

   @Test
   fun lampLitInBothFramesIsIgnored() {
      val found = Synth.sweep(BlinkTracker(), 40, 0, 26) { s, _ ->
         Synth.rect(s, w, 100, 40, 103, 43, 250)
      }
      assertTrue(found.isEmpty())
   }

   @Test
   fun resetForgetsTracksAndFrames() {
      val tracker = BlinkTracker()
      Synth.sweep(tracker, 40, 0, 27, ::lens)
      assertNotNull(tracker.latestOnFrame())
      tracker.reset()
      assertNull(tracker.latestOnFrame())
      val after = Synth.sweep(tracker, 3, 0, 28, ::lens)
      assertTrue(after.isEmpty())
   }

   @Test
   fun lensThatStopsBlinkingFades() {
      val tracker = BlinkTracker()
      Synth.sweep(tracker, 40, 0, 29, ::lens)
      val later = Synth.sweep(tracker, 60, 0, 30) { _, _ -> }
      assertFalse(later.any { it.pointLike && it.blinkScore > 0.9f })
   }
}
// ===== end BlinkTrackerTest =====
