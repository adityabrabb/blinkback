// =======================================================================
// FramePairerTest.kt
// Each on/off transition gives one pair from adjacent frames, and no
// frame is used twice: a single SLOW flash is never counted six times.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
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

   // --------------------------------------------------------------------
   // Pairs made by `count` frames of a strobe, labelled exactly as lit.
   // --------------------------------------------------------------------
   private fun pairsOf(strobe: Strobe, count: Int): List<FramePair> {
      val pairer = FramePairer()
      return (0 until count).mapNotNull { i ->
         val label = if (strobe.requested(i)) FrameLabel.ON
         else FrameLabel.OFF
         pairer.offer(frame(i * Synth.FRAME_NS), label)
      }
   }

   @Test
   fun slowStrobeGivesOnePairPerTransitionNotPerOnFrame() {
      // ----- Two full 6/6 cycles: frames 0..23.
      val pairs = pairsOf(Strobe(6, 6), 24)
      val ns = Synth.FRAME_NS
      assertEquals(3, pairs.size)
      // ----- End of run 1 with the next off, start of run 2 with the
      // ----- off before it, end of run 2 with the next off.
      assertEquals(listOf(5L, 12L, 17L), pairs.map { it.on.timestampNs / ns })
      assertEquals(listOf(6L, 11L, 18L), pairs.map { it.off.timestampNs / ns })
      val frames = pairs.flatMap { listOf(it.on, it.off) }
      assertEquals(frames.size, frames.toSet().size)
   }

   @Test
   fun fastStrobeGivesOnePairPerCycle() {
      val pairs = pairsOf(Strobe(1, 1), 20)
      assertEquals(10, pairs.size)
      for (p in pairs) {
         assertEquals(Synth.FRAME_NS, p.off.timestampNs - p.on.timestampNs)
      }
   }

   @Test
   fun onRunPairsWithTheOffBeforeItOnlyOnce() {
      val pairer = FramePairer()
      val off = frame(0)
      pairer.offer(off, FrameLabel.OFF)
      val first = pairer.offer(frame(Synth.FRAME_NS), FrameLabel.ON)
      assertSame(off, first!!.off)
      for (k in 2..5) {
         assertNull(pairer.offer(frame(k * Synth.FRAME_NS), FrameLabel.ON))
      }
      val last = pairer.offer(frame(6 * Synth.FRAME_NS), FrameLabel.OFF)
      assertEquals(5 * Synth.FRAME_NS, last!!.on.timestampNs)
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
