// =======================================================================
// IrGlowFinderTest.kt
// A ring of night-vision LEDs in a dark frame is one glow; a lone hot
// pixel or two far-apart dots are not.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// -----------------------------------------------------------------------
// LED clusters in dark noisy frames.
// -----------------------------------------------------------------------
class IrGlowFinderTest {
   private val w = Synth.W
   private val h = Synth.H
   private val finder = IrGlowFinderImpl()

   // --------------------------------------------------------------------
   // Dark noisy room with whatever `paint` adds.
   // --------------------------------------------------------------------
   private fun dark(seed: Int, paint: (IntArray) -> Unit): LumaFrame {
      val v = Synth.flat(8)
      paint(v)
      return Synth.frame(v, w, h, 0, false, Random(seed), noise = 2.0)
   }

   // --------------------------------------------------------------------
   // Six 2x2 LEDs on a ring of radius 10 around (80, 60).
   // --------------------------------------------------------------------
   private fun ring(v: IntArray) {
      for (k in 0 until 6) {
         val a = k * Math.PI / 3
         val x = (80 + 10 * cos(a)).roundToInt()
         val y = (60 + 10 * sin(a)).roundToInt()
         Synth.rect(v, w, x, y, x + 2, y + 2, 120)
      }
   }

   @Test
   fun ringOfSixLedsIsOneGlow() {
      val glows = finder.find(dark(1, ::ring))
      assertEquals(1, glows.size)
      assertEquals(6, glows[0].ledCount)
      assertEquals(80.5f, glows[0].x, 1.5f)
      assertEquals(60.5f, glows[0].y, 1.5f)
      assertEquals(10f, glows[0].radiusPx, 2f)
   }

   @Test
   fun singleNoisePixelIsNotAGlow() {
      assertTrue(finder.find(dark(2) { it[20 * w + 20] = 200 }).isEmpty())
   }

   @Test
   fun twoFarApartDotsAreNotAGlow() {
      val glows = finder.find(
         dark(3) {
            Synth.rect(it, w, 10, 10, 12, 12, 150)
            Synth.rect(it, w, 120, 90, 122, 92, 150)
         },
      )
      assertTrue(glows.isEmpty())
   }

   @Test
   fun ringIsFoundBesideAStrayPixel() {
      val glows = finder.find(
         dark(4) {
            ring(it)
            it[100 * w + 10] = 220
         },
      )
      assertEquals(1, glows.size)
      assertEquals(6, glows[0].ledCount)
   }

   @Test
   fun plainDarkRoomGivesNothing() {
      assertTrue(finder.find(dark(5) { }).isEmpty())
   }

   @Test
   fun clustersLinkOnlyNearPoints() {
      val pts = listOf(Point2(0f, 0f), Point2(5f, 0f), Point2(50f, 50f))
      val groups = PointClusters.cluster(pts, 6f)
      assertEquals(listOf(2, 1), groups.map { it.size })
      assertTrue(PointClusters.cluster(emptyList(), 6f).isEmpty())
   }
}
// ===== end IrGlowFinderTest =====
