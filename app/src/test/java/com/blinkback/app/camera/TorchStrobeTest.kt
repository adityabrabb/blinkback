// =======================================================================
// TorchStrobeTest.kt
// Burst control with a fake camera, a fake timer and a fake clock:
// auto stop, early stop, cooldown, camera refusal, and onDone running
// outside the strobe's lock.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TorchStrobeTest {

   // --------------------------------------------------------------------
   // Records what the strobe asked the camera to repeat.
   // --------------------------------------------------------------------
   private class FakeTarget(var accept: Boolean = true) : StrobeTarget {
      val patterns = mutableListOf<List<Boolean>>()
      var idleCalls = 0

      override fun repeatPattern(pattern: List<Boolean>): Boolean {
         patterns += pattern
         return accept
      }

      override fun repeatIdle(): Boolean {
         idleCalls++
         return true
      }
   }

   // --------------------------------------------------------------------
   // Holds the pending timer task so the test fires it by hand.
   // --------------------------------------------------------------------
   private class FakeDelayer : Delayer {
      var task: (() -> Unit)? = null
      var delay = 0L
      var cancelled = false

      override fun runAfter(delayMs: Long, task: () -> Unit): () -> Unit {
         this.task = task
         delay = delayMs
         return { cancelled = true }
      }

      fun fire() {
         task?.invoke()
      }
   }

   private val target = FakeTarget()
   private val delayer = FakeDelayer()
   private var now = 1_000L
   private val strobe = TorchStrobe(target, delayer, { now }, 2_000L, 1_000L)

   // --------------------------------------------------------------------
   // A burst plays the mode's pattern and arms the stop timer.
   // --------------------------------------------------------------------
   @Test
   fun startPlaysPatternAndArmsTimer() {
      assertEquals(StrobeStart.STARTED, strobe.start(StrobeMode.FAST, 30))
      assertEquals(listOf(listOf(true, false)), target.patterns)
      assertEquals(2_000L, delayer.delay)
      assertTrue(strobe.isRunning)
   }

   // --------------------------------------------------------------------
   // The timer ends the burst: torch idle, onDone once, not running.
   // --------------------------------------------------------------------
   @Test
   fun timerStopsBurst() {
      var done = 0
      strobe.start(StrobeMode.SLOW, 30) { done++ }
      delayer.fire()
      assertFalse(strobe.isRunning)
      assertEquals(1, target.idleCalls)
      assertEquals(1, done)
      assertFalse(delayer.cancelled)
   }

   // --------------------------------------------------------------------
   // stop() ends early and cancels the timer; a second stop is a no-op.
   // --------------------------------------------------------------------
   @Test
   fun stopEndsEarly() {
      var done = 0
      strobe.start(StrobeMode.FAST, 30) { done++ }
      assertTrue(strobe.stop())
      assertTrue(delayer.cancelled)
      assertFalse(strobe.stop())
      assertEquals(1, done)
   }

   // --------------------------------------------------------------------
   // A second start while running is refused.
   // --------------------------------------------------------------------
   @Test
   fun refusesWhileRunning() {
      strobe.start(StrobeMode.FAST, 30)
      val again = strobe.start(StrobeMode.FAST, 30)
      assertEquals(StrobeStart.ALREADY_RUNNING, again)
   }

   // --------------------------------------------------------------------
   // After a burst, starts are refused until the cooldown passes.
   // --------------------------------------------------------------------
   @Test
   fun cooldownBetweenBursts() {
      strobe.start(StrobeMode.FAST, 30)
      delayer.fire()
      now += 400L
      assertEquals(600L, strobe.cooldownLeftMs())
      assertEquals(StrobeStart.COOLING_DOWN, strobe.start(StrobeMode.FAST, 30))
      now += 600L
      assertEquals(0L, strobe.cooldownLeftMs())
      assertEquals(StrobeStart.STARTED, strobe.start(StrobeMode.FAST, 30))
   }

   // --------------------------------------------------------------------
   // A camera that refuses the burst leaves the torch idle, no timer.
   // --------------------------------------------------------------------
   @Test
   fun cameraRefusalFallsBackToIdle() {
      target.accept = false
      val result = strobe.start(StrobeMode.FAST, 30)
      assertEquals(StrobeStart.CAMERA_REFUSED, result)
      assertEquals(1, target.idleCalls)
      assertFalse(strobe.isRunning)
      assertEquals(null, delayer.task)
   }

   // --------------------------------------------------------------------
   // onDone runs with the strobe's lock let go: another thread can use
   // the strobe from inside it. If the lock were held, the helper thread
   // would block and still be alive after the join timeout.
   // --------------------------------------------------------------------
   @Test
   fun onDoneRunsOutsideLock() {
      var helperFinished = false
      strobe.start(StrobeMode.FAST, 30) {
         val helper = Thread { strobe.cooldownLeftMs() }
         helper.start()
         helper.join(JOIN_TIMEOUT_MS)
         helperFinished = !helper.isAlive
      }
      strobe.stop()
      assertTrue(helperFinished)
   }

   private companion object {
      const val JOIN_TIMEOUT_MS = 2_000L
   }
}
// ===== end TorchStrobeTest =====
