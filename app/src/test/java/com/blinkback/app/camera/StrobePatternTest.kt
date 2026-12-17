// =======================================================================
// StrobePatternTest.kt
// The torch patterns: shape, bad input, and the photosensitivity limit
// of the slow mode.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrobePatternTest {

   // --------------------------------------------------------------------
   // Fast mode is one frame on, one off.
   // --------------------------------------------------------------------
   @Test
   fun fastIsOnOff() {
      val fast = StrobePattern.forMode(StrobeMode.FAST, 30)
      assertEquals(listOf(true, false), fast)
   }

   // --------------------------------------------------------------------
   // build() puts the on run first, then the off run.
   // --------------------------------------------------------------------
   @Test
   fun buildOrdersRuns() {
      assertEquals(
         listOf(true, true, true, false, false, false),
         StrobePattern.build(3, 3),
      )
      assertEquals(listOf(true, false, false), StrobePattern.build(1, 2))
   }

   // --------------------------------------------------------------------
   // Zero, negative and oversize runs give an empty pattern.
   // --------------------------------------------------------------------
   @Test
   fun buildRejectsBadRuns() {
      assertTrue(StrobePattern.build(0, 1).isEmpty())
      assertTrue(StrobePattern.build(1, -1).isEmpty())
      val tooLong = CameraConstants.MAX_RUN_FRAMES + 1
      assertTrue(StrobePattern.build(tooLong, 1).isEmpty())
   }

   // --------------------------------------------------------------------
   // Slow mode stays at or under SAFE_FLASH_HZ for common frame rates.
   // --------------------------------------------------------------------
   @Test
   fun slowStaysUnderSafeRate() {
      for (fps in listOf(10, 15, 24, 30, 60)) {
         val p = StrobePattern.forMode(StrobeMode.SLOW, fps)
         val hz = StrobePattern.flashHz(p, fps)
         val safe = hz <= CameraConstants.SAFE_FLASH_HZ
         assertTrue("fps $fps gave $hz Hz", safe)
         assertTrue(hz > 0.0)
      }
   }

   // --------------------------------------------------------------------
   // At 30 fps the slow run is 6 frames (2.5 Hz).
   // --------------------------------------------------------------------
   @Test
   fun slowRunAtThirty() {
      assertEquals(6, StrobePattern.slowRunFrames(30))
   }

   // --------------------------------------------------------------------
   // Unknown fps falls back to the target rate, never a 1-frame run.
   // --------------------------------------------------------------------
   @Test
   fun slowRunUnknownFps() {
      val expected = StrobePattern.slowRunFrames(CameraConstants.TARGET_FPS)
      assertEquals(expected, StrobePattern.slowRunFrames(0))
      assertEquals(expected, StrobePattern.slowRunFrames(-5))
   }

   // --------------------------------------------------------------------
   // flashHz counts rising edges, wrapping around the pattern.
   // --------------------------------------------------------------------
   @Test
   fun flashHzCountsEdges() {
      assertEquals(15.0, StrobePattern.flashHz(listOf(true, false), 30), 1e-9)
      assertEquals(0.0, StrobePattern.flashHz(listOf(true, true), 30), 1e-9)
      assertEquals(0.0, StrobePattern.flashHz(emptyList(), 30), 1e-9)
      assertEquals(0.0, StrobePattern.flashHz(listOf(true, false), 0), 1e-9)
   }
}
// ===== end StrobePatternTest =====
