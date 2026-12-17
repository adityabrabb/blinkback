// =======================================================================
// FrameRateMeterTest.kt
// Rolling fps from sensor timestamps, including the window limit and
// timestamps that jump backwards.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class FrameRateMeterTest {

   // --------------------------------------------------------------------
   // No rate until two frames are in.
   // --------------------------------------------------------------------
   @Test
   fun needsTwoFrames() {
      val m = FrameRateMeter()
      assertEquals(0.0, m.fps(), 0.0)
      m.record(0L)
      assertEquals(0.0, m.fps(), 0.0)
   }

   // --------------------------------------------------------------------
   // Frames 1/30 s apart read as 30 fps.
   // --------------------------------------------------------------------
   @Test
   fun steadyThirtyFps() {
      val m = FrameRateMeter()
      for (i in 0 until 60) m.record(i * CameraConstants.FRAME_DURATION_NS)
      assertEquals(30.0, m.fps(), 0.01)
   }

   // --------------------------------------------------------------------
   // Only the last window frames count, so a drop shows.
   // --------------------------------------------------------------------
   @Test
   fun windowFollowsRateChange() {
      val m = FrameRateMeter(window = 5)
      var t = 0L
      repeat(10) { t += 33_333_333L; m.record(t) }
      repeat(5) { t += 100_000_000L; m.record(t) }
      assertEquals(10.0, m.fps(), 0.01)
   }

   // --------------------------------------------------------------------
   // A timestamp going backwards restarts the window.
   // --------------------------------------------------------------------
   @Test
   fun backwardsTimestampRestarts() {
      val m = FrameRateMeter()
      m.record(1_000_000_000L)
      m.record(1_100_000_000L)
      m.record(50L)                              // clock reset
      assertEquals(0.0, m.fps(), 0.0)
      m.record(50L + 50_000_000L)
      assertEquals(20.0, m.fps(), 0.01)
   }
}
// ===== end FrameRateMeterTest =====
