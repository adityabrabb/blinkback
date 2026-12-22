// =====================================================================
// FrameHub.kt
// The one FrameSink the camera feeds. It runs on the camera thread:
// keeps the newest torch-on and torch-off frames, feeds the glint
// detector while a sweep runs, and lets setup checks tap raw frames.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.FrameSink
import com.blinkback.app.core.GlintDetector
import com.blinkback.app.core.LumaFrame

class FrameHub(
   private val detector: GlintDetector,
   private val perf: FrameSink,
) : FrameSink {
   @Volatile var candidates: List<Candidate> = emptyList()
      private set
   @Volatile var lastOn: LumaFrame? = null
      private set
   @Volatile var lastOff: LumaFrame? = null
      private set
   // Newest frame the torch measurably lit. A torch request can take a
   // few frames to act, so lastOn may still be dark; this one is not.
   @Volatile var lit: LumaFrame? = null
      private set
   @Volatile var detecting = false
   @Volatile var tap: ((LumaFrame) -> Unit)? = null
   @Volatile private var resetAsked = false

   // -----------------------------------------------------------------
   // Camera thread: every frame lands here. Each frame is a fresh copy
   // (LumaCopy), so keeping a reference to it is safe.
   override fun onFrame(frame: LumaFrame) {
      perf.onFrame(frame)
      tap?.invoke(frame)
      if (frame.torchRequested) lastOn = frame else lastOff = frame
      if (resetAsked) {
         detector.reset()
         candidates = emptyList()
         resetAsked = false
      }
      if (detecting) {
         candidates = detector.push(frame)
         lit = detector.latestOnFrame()
      }
   }

   // -----------------------------------------------------------------
   // Any thread: ask for a clean detector on the next frame (new spot).
   fun clear() {
      resetAsked = true
      candidates = emptyList()
      lastOn = null
      lastOff = null
      lit = null
   }
}
// ===== end FrameHub =====
