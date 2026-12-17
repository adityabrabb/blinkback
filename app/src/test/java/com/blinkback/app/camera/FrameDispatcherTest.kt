// =======================================================================
// FrameDispatcherTest.kt
// Drop-if-busy delivery, sink failures and a shut executor, using a
// hand-run executor so timing is exact.
// =======================================================================
package com.blinkback.app.camera

import com.blinkback.app.core.FrameSink
import com.blinkback.app.core.LumaFrame
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameDispatcherTest {

   // --------------------------------------------------------------------
   // Queues tasks until runAll(), like a busy background thread.
   // --------------------------------------------------------------------
   private class ManualExecutor : Executor {
      val queue = ArrayDeque<Runnable>()
      override fun execute(command: Runnable) {
         queue.addLast(command)
      }

      fun runAll() {
         while (queue.isNotEmpty()) queue.removeFirst().run()
      }
   }

   private fun frame(ts: Long) = LumaFrame(1, 1, ByteArray(1), ts, false)

   // --------------------------------------------------------------------
   // With no sink, frames are dropped without counting as busy.
   // --------------------------------------------------------------------
   @Test
   fun noSinkDropsQuietly() {
      val d = FrameDispatcher(ManualExecutor())
      assertFalse(d.offer(frame(1)))
      assertEquals(DispatchStats(0, 0, 0), d.stats())
   }

   // --------------------------------------------------------------------
   // A frame arriving while the sink is busy is dropped.
   // --------------------------------------------------------------------
   @Test
   fun busySinkDropsNewFrames() {
      val ex = ManualExecutor()
      val got = mutableListOf<Long>()
      val d = FrameDispatcher(ex)
      d.sink = FrameSink { got += it.timestampNs }
      assertTrue(d.offer(frame(1)))
      assertFalse(d.offer(frame(2)))             // first still queued
      ex.runAll()
      assertTrue(d.offer(frame(3)))
      ex.runAll()
      assertEquals(listOf(1L, 3L), got)
      assertEquals(DispatchStats(2, 1, 0), d.stats())
   }

   // --------------------------------------------------------------------
   // A throwing sink is counted and the next frame flows.
   // --------------------------------------------------------------------
   @Test
   fun throwingSinkIsCountedAndFlowContinues() {
      val ex = ManualExecutor()
      var calls = 0
      val d = FrameDispatcher(ex).apply {
         sink = FrameSink {
            calls++
            if (calls == 1) throw IllegalStateException("vision bug")
         }
      }
      d.offer(frame(1))
      ex.runAll()
      assertTrue(d.offer(frame(2)))
      ex.runAll()
      assertEquals(DispatchStats(1, 0, 1), d.stats())
   }

   // --------------------------------------------------------------------
   // A shut executor drops frames without sticking busy.
   // --------------------------------------------------------------------
   @Test
   fun shutExecutorDropsAndRecovers() {
      val d = FrameDispatcher { throw RejectedExecutionException() }
      d.sink = FrameSink { }
      assertFalse(d.offer(frame(1)))
      assertFalse(d.offer(frame(2)))             // not stuck busy
      assertEquals(DispatchStats(0, 2, 0), d.stats())
   }
}
// ===== end FrameDispatcherTest =====
