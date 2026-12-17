// =======================================================================
// RunFrameRateTest.kt
// The run-long mean frame rate: a mid-run drop shows in the mean,
// camera pauses and restarts are left out, and an unmeasured run reads
// null rather than 0.
// =======================================================================
package com.blinkback.app.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RunFrameRateTest {
   private val ns30 = 1_000_000_000L / 30
   private val ns15 = 1_000_000_000L / 15

   // --------------------------------------------------------------------
   // Feeds n frames spaced stepNs apart from startNs; returns the last
   // timestamp.
   // --------------------------------------------------------------------
   private fun feed(r: RunFrameRate, startNs: Long, stepNs: Long, n: Int) =
      (0 until n).fold(startNs) { _, i ->
         (startNs + i * stepNs).also { r.record(it) }
      }

   // --------------------------------------------------------------------
   // No frames, or a single frame, give no mean at all.
   // --------------------------------------------------------------------
   @Test
   fun unmeasuredIsNull() {
      val r = RunFrameRate()
      assertNull(r.mean())
      r.record(5L)
      assertNull(r.mean())
   }

   // --------------------------------------------------------------------
   // 30 intervals at 30 fps then 30 at 15 fps: 60 frames over 3 s is a
   // mean of 20 fps, though the last window would read 15.
   // --------------------------------------------------------------------
   @Test
   fun meanSpansTheWholeRun() {
      val r = RunFrameRate()
      val end = feed(r, 0L, ns30, 31)
      feed(r, end + ns15, ns15, 30)
      assertEquals(20.0, r.mean()!!, 0.01)
   }

   // --------------------------------------------------------------------
   // A long pause and a backwards clock jump are not counted as frames.
   // --------------------------------------------------------------------
   @Test
   fun pausesAndRestartsSkipped() {
      val r = RunFrameRate()
      val end = feed(r, 0L, ns30, 11)
      val resumed = end + TelemetryConstants.MAX_FRAME_GAP_NS * 5
      feed(r, resumed, ns30, 11)
      feed(r, 0L, ns30, 11)
      assertEquals(30.0, r.mean()!!, 0.01)
   }

   // --------------------------------------------------------------------
   // Reset forgets the run.
   // --------------------------------------------------------------------
   @Test
   fun resetForgets() {
      val r = RunFrameRate()
      feed(r, 0L, ns30, 5)
      r.reset()
      assertNull(r.mean())
   }
}
// ===== end RunFrameRateTest =====
