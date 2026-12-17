// =======================================================================
// FramePairerTest.kt
// Each torch-on frame pairs once with the nearest usable torch-off one.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

// -----------------------------------------------------------------------
// Pairing order, freshness and size rules.
// -----------------------------------------------------------------------
class FramePairerTest {
   // --------------------------------------------------------------------
   // Blank frame at a time in nanoseconds.
   // --------------------------------------------------------------------
   private fun frame(ns: Long, w: Int = 4): LumaFrame =
      LumaFrame(w, 4, ByteArray(w * 4), ns, false)

   @Test
   fun onAfterOffPairsWithTheLatestOff() {
      val pairer = FramePairer()
      val off1 = frame(0)
      val off2 = frame(Synth.FRAME_NS)
      val on = frame(2 * Synth.FRAME_NS)
      pairer.offer(off1, FrameLabel.OFF)
      pairer.offer(off2, FrameLabel.OFF)
      val pair = pairer.offer(on, FrameLabel.ON)!!
      assertSame(on, pair.on)
      assertSame(off2, pair.off)
   }

   @Test
   fun onFirstWaitsForTheNextOffAndPairsOnce() {
      val pairer = FramePairer()
      val on = frame(0)
      assertNull(pairer.offer(on, FrameLabel.ON))
      val pair = pairer.offer(frame(Synth.FRAME_NS), FrameLabel.OFF)
      assertSame(on, pair!!.on)
      assertNull(pairer.offer(frame(2 * Synth.FRAME_NS), FrameLabel.OFF))
   }

   @Test
   fun staleOrMismatchedFramesNeverPair() {
      val pairer = FramePairer()
      pairer.offer(frame(0), FrameLabel.OFF)
      val late = VisionConstants.PAIR_MAX_GAP_NS + 1
      assertNull(pairer.offer(frame(late), FrameLabel.ON))
      val other = FramePairer()
      other.offer(frame(0, w = 4), FrameLabel.OFF)
      assertNull(other.offer(frame(1, w = 8), FrameLabel.ON))
   }

   @Test
   fun ambiguousAndUnknownFramesAreSkipped() {
      val pairer = FramePairer()
      pairer.offer(frame(0), FrameLabel.OFF)
      assertNull(pairer.offer(frame(1), FrameLabel.AMBIGUOUS))
      assertNull(pairer.offer(frame(2), FrameLabel.UNKNOWN))
      assertNull(pairer.latestOn())
      assertNotNull(pairer.offer(frame(3), FrameLabel.ON))
   }

   @Test
   fun resetForgetsFrames() {
      val pairer = FramePairer()
      pairer.offer(frame(0), FrameLabel.OFF)
      pairer.reset()
      assertNull(pairer.offer(frame(1), FrameLabel.ON))
   }
}
// ===== end FramePairerTest =====
