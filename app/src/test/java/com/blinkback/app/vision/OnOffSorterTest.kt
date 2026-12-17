// =======================================================================
// OnOffSorterTest.kt
// The sorter must label by measured light, survive torch lag, throw out
// half-lit frames and refuse to guess when the torch is not visible.
// =======================================================================
package com.blinkback.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

// -----------------------------------------------------------------------
// Labels from frame means with lag, half-lit frames and no torch.
// -----------------------------------------------------------------------
class OnOffSorterTest {
   // --------------------------------------------------------------------
   // Mean of a frame lit or not, with a little scene jitter.
   // --------------------------------------------------------------------
   private fun mean(lit: Boolean, rng: Random): Float =
      (if (lit) 60f else 20f) + rng.nextFloat() - 0.5f

   // --------------------------------------------------------------------
   // Side effect on `sorter`: 30 strobed frames with no lag.
   // --------------------------------------------------------------------
   private fun warmUp(sorter: OnOffSorter, rng: Random) {
      for (i in 0 until 30) {
         sorter.recordAndLabel(mean(Synth.lit(i, 0), rng), Synth.requested(i))
      }
   }

   @Test
   fun torchLagOfTwoFramesStillSortsByMeasuredLight() {
      val sorter = OnOffSorter()
      val rng = Random(1)
      var mismatchedRequests = 0
      for (i in 0 until 60) {
         val lit = Synth.lit(i, 2)
         val req = Synth.requested(i)
         val label = sorter.recordAndLabel(mean(lit, rng), req)
         if (i < VisionConstants.SORT_MIN_FRAMES) continue
         val expected = if (lit) FrameLabel.ON else FrameLabel.OFF
         assertEquals("frame $i", expected, label)
         if (lit != Synth.requested(i)) mismatchedRequests++
      }
      assertTrue("lag must make requests disagree", mismatchedRequests > 10)
   }

   @Test
   fun firstFramesAreUnknownUntilTheWindowFills() {
      val sorter = OnOffSorter()
      val rng = Random(2)
      for (i in 0 until VisionConstants.SORT_MIN_FRAMES - 1) {
         val label = sorter.recordAndLabel(mean(Synth.lit(i, 0), rng), true)
         assertEquals(FrameLabel.UNKNOWN, label)
      }
   }

   @Test
   fun halfLitFrameIsAmbiguous() {
      val sorter = OnOffSorter()
      val rng = Random(3)
      warmUp(sorter, rng)
      assertEquals(FrameLabel.AMBIGUOUS, sorter.recordAndLabel(40f, true))
   }

   @Test
   fun slightlyLitFramesStillJoinTheirCluster() {
      val sorter = OnOffSorter()
      val rng = Random(4)
      warmUp(sorter, rng)
      assertEquals(FrameLabel.OFF, sorter.recordAndLabel(25f, false))
      assertEquals(FrameLabel.ON, sorter.recordAndLabel(56f, false))
   }

   @Test
   fun noVisibleTorchGivesUnknown() {
      val sorter = OnOffSorter()
      val rng = Random(5)
      var last = FrameLabel.ON
      for (i in 0 until 40) {
         val flat = 20f + rng.nextFloat()
         last = sorter.recordAndLabel(flat, Synth.requested(i))
      }
      assertEquals(FrameLabel.UNKNOWN, last)
   }

   @Test
   fun noTorchRequestInWindowGivesUnknown() {
      val sorter = OnOffSorter()
      val rng = Random(6)
      var last = FrameLabel.ON
      for (i in 0 until 40) {
         last = sorter.recordAndLabel(mean(Synth.lit(i, 0), rng), false)
      }
      assertEquals(FrameLabel.UNKNOWN, last)
   }

   @Test
   fun invalidMeansAreAmbiguousAndNotRecorded() {
      val sorter = OnOffSorter()
      for (bad in listOf(Float.NaN, -1f, 300f)) {
         assertEquals(FrameLabel.AMBIGUOUS, sorter.recordAndLabel(bad, true))
      }
      // ----- Nothing was recorded, so the next frame is still warm-up.
      assertEquals(FrameLabel.UNKNOWN, sorter.recordAndLabel(20f, true))
   }

   @Test
   fun resetReturnsToWarmUp() {
      val sorter = OnOffSorter()
      val rng = Random(7)
      warmUp(sorter, rng)
      sorter.reset()
      assertEquals(FrameLabel.UNKNOWN, sorter.recordAndLabel(60f, true))
   }

   @Test
   fun torchHeldOnWhileSceneDriftsGivesNoLabels() {
      val sorter = OnOffSorter()
      for (i in 0 until 60) {
         // ----- Lit throughout; a pan lifts the mean 1 level a frame.
         val label = sorter.recordAndLabel(60f + i, true)
         assertEquals("frame $i", FrameLabel.UNKNOWN, label)
      }
   }

   @Test
   fun burstStartAfterDriftingDarkWindowGivesNoFakeLabels() {
      val sorter = OnOffSorter()
      for (i in 0 until 23) {
         val label = sorter.recordAndLabel(10f + i, false)
         assertEquals("rest $i", FrameLabel.UNKNOWN, label)
      }
      // ----- First request of a burst; the torch has not lit yet.
      assertEquals(FrameLabel.UNKNOWN, sorter.recordAndLabel(33f, true))
   }

   @Test
   fun slowStrobeWithRestsAndLagSortsByLight() {
      val sorter = OnOffSorter()
      val rng = Random(8)
      val strobe = Strobe.SLOW
      var sorted = 0
      for (i in 0 until 150) {
         val lit = strobe.lit(i, 3)
         val label = sorter.recordAndLabel(mean(lit, rng), strobe.requested(i))
         if (label == FrameLabel.UNKNOWN) continue
         val expected = if (lit) FrameLabel.ON else FrameLabel.OFF
         assertEquals("frame $i", expected, label)
         sorted++
      }
      assertTrue("most burst frames sorted", sorted > 80)
   }

   @Test
   fun twoClusterSplitFindsBothLevels() {
      val values = floatArrayOf(20f, 21f, 19f, 60f, 61f, 59f, 40f)
      val split = TwoClusterSplit.split(values, 2)!!
      assertEquals(20f, split.offLevel, 0.6f)
      assertTrue(split.onLevel >= 59f)
   }

   @Test
   fun twoClusterSplitNeedsEnoughValues() {
      assertEquals(null, TwoClusterSplit.split(floatArrayOf(1f, 2f, 3f), 2))
   }
}
// ===== end OnOffSorterTest =====
