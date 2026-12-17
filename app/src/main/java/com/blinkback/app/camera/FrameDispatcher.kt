// =======================================================================
// FrameDispatcher.kt
// Hands frames to the vision sink on its own thread, one at a time.
// If the sink is still busy with the last frame, the new one is
// dropped: a late frame is worth less than a camera that keeps up, and
// queueing would grow memory without bound.
// =======================================================================
package com.blinkback.app.camera

import com.blinkback.app.core.FrameSink
import com.blinkback.app.core.LumaFrame
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

// -----------------------------------------------------------------------
// Drop-if-busy delivery.
//   executor   runs deliveries; a single background thread in the app
// -----------------------------------------------------------------------
class FrameDispatcher(private val executor: Executor) {
   private val busy = AtomicBoolean(false)
   private val delivered = AtomicLong(0)
   private val dropped = AtomicLong(0)
   private val failed = AtomicLong(0)

   // Where frames go; null drops them (nothing is listening yet).
   @Volatile
   var sink: FrameSink? = null

   // --------------------------------------------------------------------
   // Side effect: queues frame for the sink. Returns false if it was
   // dropped because the sink is busy, missing, or the executor is shut.
   // --------------------------------------------------------------------
   fun offer(frame: LumaFrame): Boolean {
      val target = sink ?: return false
      if (!busy.compareAndSet(false, true)) {
         dropped.incrementAndGet()
         return false
      }
      return try {
         executor.execute { deliver(target, frame) }
         true
      } catch (e: RejectedExecutionException) {
         busy.set(false)
         dropped.incrementAndGet()
         false
      }
   }

   // --------------------------------------------------------------------
   // Counts so far: delivered, dropped as busy, and sink failures.
   // --------------------------------------------------------------------
   fun stats(): DispatchStats =
      DispatchStats(delivered.get(), dropped.get(), failed.get())

   // --------------------------------------------------------------------
   // Side effect: runs the sink. A sink that throws is counted and the
   // next frame still flows, so one vision bug cannot stop the camera.
   // --------------------------------------------------------------------
   private fun deliver(target: FrameSink, frame: LumaFrame) {
      try {
         target.onFrame(frame)
         delivered.incrementAndGet()
      } catch (e: RuntimeException) {
         failed.incrementAndGet()
      } finally {
         busy.set(false)
      }
   }
}

// -----------------------------------------------------------------------
// Delivery counters.
// -----------------------------------------------------------------------
data class DispatchStats(
   val delivered: Long,
   val dropped: Long,
   val failed: Long,
)
// ===== end FrameDispatcher =====
