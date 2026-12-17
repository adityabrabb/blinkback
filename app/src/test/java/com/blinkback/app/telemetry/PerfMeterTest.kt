// =======================================================================
// PerfMeterTest.kt
// The performance meter on the JVM with a fake power source: fps from
// frame timestamps (fed directly and as camera frames), snapshot
// contents, the run-long mean, and reset.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PerfMeterTest {
   private val frameNs = 33_333_333L   // 30 fps
   private val reading = PowerReading(77, 36.5f, ThermalLevel.LIGHT)

   // --------------------------------------------------------------------
   // Steady 30 fps timestamps read as 30 fps; none read as 0.
   // --------------------------------------------------------------------
   @Test
   fun fpsFromTimestamps() {
      val m = PerfMeter(power = { reading })
      assertEquals(0.0, m.fps(), 0.0)
      for (i in 0 until 40) m.record(i * frameNs)
      assertEquals(30.0, m.fps(), 0.01)
   }

   // --------------------------------------------------------------------
   // As a FrameSink it uses each frame's sensor timestamp.
   // --------------------------------------------------------------------
   @Test
   fun countsCameraFrames() {
      val m = PerfMeter(power = { reading })
      for (i in 0 until 10) {
         m.onFrame(LumaFrame(1, 1, ByteArray(1), i * 100_000_000L, false))
      }
      assertEquals(10.0, m.fps(), 0.01)
   }

   // --------------------------------------------------------------------
   // A snapshot carries the clock time, fps and the power reading.
   // --------------------------------------------------------------------
   @Test
   fun snapshotContents() {
      val m = PerfMeter(power = { reading }, clockMs = { 1234L })
      for (i in 0 until 5) m.record(i * frameNs)
      val s = m.snapshot()
      assertEquals(1234L, s.atMs)
      assertEquals(30.0, s.fps, 0.01)
      assertEquals(reading, s.power)
   }

   // --------------------------------------------------------------------
   // Reset forgets the window (e.g. after a camera restart) but keeps
   // the run mean; startRun clears both.
   // --------------------------------------------------------------------
   @Test
   fun resetClearsFpsStartRunClearsMean() {
      val m = PerfMeter(power = { reading })
      for (i in 0 until 5) m.record(i * frameNs)
      m.reset()
      assertEquals(0.0, m.fps(), 0.0)
      assertEquals(30.0, m.meanFps()!!, 0.01)
      m.startRun()
      assertNull(m.meanFps())
   }

   // --------------------------------------------------------------------
   // 30 fps then 15 fps: the window shows only the late 15, the run
   // mean shows the whole run.
   // --------------------------------------------------------------------
   @Test
   fun meanFpsCoversTheRun() {
      val m = PerfMeter(power = { reading })
      for (i in 0..30) m.record(i * frameNs)
      val slowNs = 2 * frameNs
      for (i in 1..30) m.record(30 * frameNs + i * slowNs)
      assertEquals(15.0, m.fps(), 0.01)
      assertEquals(20.0, m.meanFps()!!, 0.01)
   }
}
// ===== end PerfMeterTest =====
