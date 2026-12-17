// =======================================================================
// PerfMeter.kt
// Collects the sweep's performance numbers: frames per second from the
// camera's own frame timestamps, plus battery and heat from a
// PowerSource. Pure Kotlin, so it runs in JVM tests with a fake source.
// The rolling fps maths is the camera module's FrameRateMeter, reused;
// the run-long mean for the test table comes from RunFrameRate.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.camera.FrameRateMeter
import com.blinkback.app.core.FrameSink
import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
// Performance meter. Plug it into the frame dispatcher as a FrameSink.
//   power     battery and heat readings
//   clockMs   phone clock for snapshot times; injectable for tests
// -----------------------------------------------------------------------
class PerfMeter(
   private val power: PowerSource,
   private val clockMs: () -> Long = System::currentTimeMillis,
   private val frames: FrameRateMeter = FrameRateMeter(),
) : FrameSink {
   private val run = RunFrameRate()

   // --------------------------------------------------------------------
   // Side effect: records the frame's sensor timestamp. Cheap, so it is
   // safe on the camera thread.
   // --------------------------------------------------------------------
   override fun onFrame(frame: LumaFrame) = record(frame.timestampNs)

   // --------------------------------------------------------------------
   // Side effect: records one frame timestamp in nanoseconds, in both
   // the rolling window and the run mean.
   // --------------------------------------------------------------------
   fun record(timestampNs: Long) {
      frames.record(timestampNs)
      run.record(timestampNs)
   }

   // --------------------------------------------------------------------
   // Frames per second over the recent window; 0 before two frames.
   // --------------------------------------------------------------------
   fun fps(): Double = frames.fps()

   // --------------------------------------------------------------------
   // Mean fps since startRun(), for RunRecord.fps; null when no frame
   // interval was timed.
   // --------------------------------------------------------------------
   fun meanFps(): Double? = run.mean()

   // --------------------------------------------------------------------
   // A full reading now: fps, battery and heat. Reads the power source,
   // which on a phone means one sticky-intent and one PowerManager call.
   // --------------------------------------------------------------------
   fun snapshot(): PerfSnapshot =
      PerfSnapshot(atMs = clockMs(), fps = frames.fps(), power = power.read())

   // --------------------------------------------------------------------
   // Side effect: forgets the rolling window, e.g. when the camera
   // restarts and its clock may jump. The run mean is kept: it skips
   // such jumps on its own.
   // --------------------------------------------------------------------
   fun reset() = frames.reset()

   // --------------------------------------------------------------------
   // Side effect: forgets the window and the run mean, at the start of
   // a new test run.
   // --------------------------------------------------------------------
   fun startRun() {
      frames.reset()
      run.reset()
   }
}
// ===== end PerfMeter =====
