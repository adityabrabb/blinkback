// =======================================================================
// BlobFinderTest.kt
// Lens-sized points pass; streaks, big glare patches and evenly lit
// walls do not.
// =======================================================================
package com.blinkback.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

// -----------------------------------------------------------------------
// Shape rules on hand-made diff maps, plus component labelling.
// -----------------------------------------------------------------------
class BlobFinderTest {
   private val w = Synth.W
   private val h = Synth.H

   // --------------------------------------------------------------------
   // A diff map of a torch-lit room (level 40) with mild noise.
   // --------------------------------------------------------------------
   private fun diff(paint: (IntArray) -> Unit): GreyImage {
      val rng = Random(11)
      val v = Synth.flat(40)
      paint(v)
      for (i in v.indices) {
         v[i] = (v[i] + Synth.gauss(rng) * 3).toInt().coerceIn(0, 255)
      }
      return GreyImage(w, h, v)
   }

   @Test
   fun smallPointIsPointLike() {
      val glints = BlobFinder.find(
         diff { Synth.rect(it, w, 80, 60, 83, 63, 220) },
      )
      assertEquals(1, glints.size)
      assertTrue(glints[0].pointLike)
      assertEquals(81f, glints[0].blob.x, 0.5f)
      assertEquals(61f, glints[0].blob.y, 0.5f)
   }

   @Test
   fun elongatedStreakIsNotPointLike() {
      val glints = BlobFinder.find(
         diff { Synth.rect(it, w, 40, 30, 70, 34, 200) },
      )
      assertTrue(glints.isNotEmpty())
      assertTrue(glints.none { it.pointLike })
   }

   @Test
   fun diagonalEdgeIsNotPointLike() {
      val glints = BlobFinder.find(
         diff { v -> for (i in 0 until 25) v[(20 + i) * w + 30 + i] = 200 },
      )
      assertTrue(glints.isNotEmpty())
      assertTrue(glints.none { it.pointLike })
   }

   @Test
   fun largeGlarePatchIsNotPointLike() {
      val glints = BlobFinder.find(
         diff { Synth.rect(it, w, 30, 20, 100, 80, 180) },
      )
      assertTrue(glints.none { it.pointLike })
   }

   @Test
   fun evenlyLitWallGivesNothing() {
      assertTrue(BlobFinder.find(diff { }).isEmpty())
   }

   @Test
   fun shapeRulesMatchTheConstants() {
      val round = Blob(0f, 0f, 9, 200, 1f, 1f)
      assertTrue(BlobFinder.isPointLike(round))
      assertFalse(BlobFinder.isPointLike(round.copy(area = 100)))
      assertFalse(BlobFinder.isPointLike(round.copy(elongation = 5f)))
      assertFalse(BlobFinder.isPointLike(round.copy(fill = 0.2f)))
   }

   @Test
   fun componentsMeasureAndSeparateBlobs() {
      val mask = BooleanArray(25)
      val weights = IntArray(25) { 1 }
      mask[0] = true
      mask[6] = true          // diagonal neighbour of 0: same blob
      mask[24] = true
      weights[24] = 7
      val blobs = Components.find(mask, weights, 5, 5, 10, 10)
      assertEquals(2, blobs.size)
      assertEquals(7, blobs[0].peak)
      assertEquals(2, blobs[1].area)
   }

   @Test
   fun componentsDropOversizeAndRejectBadSizes() {
      val mask = BooleanArray(25) { true }
      val weights = IntArray(25)
      assertTrue(Components.find(mask, weights, 5, 5, 10, 10).isEmpty())
      assertTrue(Components.find(mask, IntArray(3), 5, 5, 99, 10).isEmpty())
   }
}
// ===== end BlobFinderTest =====
