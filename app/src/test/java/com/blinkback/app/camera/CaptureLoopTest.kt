// =======================================================================
// CaptureLoopTest.kt
// The settle -> lock -> focus trigger -> idle sequence against a fake
// capture session: what is repeated while settling, when the lock
// happens, the trigger only for autofocus, bursts only after the lock,
// and live exposure changes.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureLoopTest {

   // --------------------------------------------------------------------
   // Records every call the loop makes on the session.
   // --------------------------------------------------------------------
   private class FakeTarget(var accept: Boolean = true) : CaptureTarget {
      val repeats = mutableListOf<RequestSpec>()
      val bursts = mutableListOf<List<RequestSpec>>()
      val singles = mutableListOf<RequestSpec>()
      var stops = 0

      override fun repeat(spec: RequestSpec): Boolean {
         repeats += spec
         return accept
      }

      override fun repeatBurst(specs: List<RequestSpec>): Boolean {
         bursts += specs
         return accept
      }

      override fun captureOnce(spec: RequestSpec): Boolean {
         singles += spec
         return accept
      }

      override fun stopRepeating() {
         stops++
      }
   }

   private val target = FakeTarget()
   private val locks = mutableListOf<Boolean>()

   private fun settings(
      manual: Boolean = false,
      focus: FocusMode = FocusMode.CONTINUOUS_THEN_LOCK,
      iso: Int = 200,
   ) = ExposureSettings(
      manual = manual, exposureNs = 10_000_000L, iso = iso,
      frameDurationNs = 33_333_333L, aeCompensationSteps = 0,
      focusMode = focus, focusDiopters = 0f,
   )

   private fun loop(s: ExposureSettings = settings()) =
      CaptureLoop(target, s) { locks += it }

   // --------------------------------------------------------------------
   // Side effect: feeds n identical results.
   // --------------------------------------------------------------------
   private fun feed(l: CaptureLoop, n: Int, ae: Boolean, awb: Boolean) {
      repeat(n) { l.onAutoState(ae, awb) }
   }

   // --------------------------------------------------------------------
   // Settling repeats an unlocked torch-off request.
   // --------------------------------------------------------------------
   @Test
   fun settlingRepeatsUnlockedTorchOff() {
      assertTrue(loop().startSettling())
      val spec = target.repeats.single()
      assertFalse(spec.locked)
      assertFalse(spec.torch)
   }

   // --------------------------------------------------------------------
   // After SETTLE_FRAMES settled results: AF trigger once, then the
   // locked idle request, and onLocked(false) once.
   // --------------------------------------------------------------------
   @Test
   fun locksAfterSettledRunWithFocusTrigger() {
      val l = loop()
      l.startSettling()
      feed(l, CameraConstants.SETTLE_FRAMES, ae = true, awb = true)
      val trigger = target.singles.single()
      assertTrue(trigger.triggerFocus && trigger.locked && !trigger.torch)
      assertTrue(target.repeats.last().locked)
      assertEquals(listOf(false), locks)
      feed(l, 3, ae = true, awb = true)
      assertEquals(1, locks.size)
   }

   // --------------------------------------------------------------------
   // Fixed-distance focus locks without a trigger.
   // --------------------------------------------------------------------
   @Test
   fun fixedFocusSkipsTrigger() {
      val l = loop(settings(focus = FocusMode.FIXED_DISTANCE))
      feed(l, CameraConstants.SETTLE_FRAMES, ae = true, awb = true)
      assertTrue(target.singles.isEmpty())
      assertEquals(listOf(false), locks)
   }

   // --------------------------------------------------------------------
   // AE never converging: auto waits for the timeout, manual ignores AE.
   // --------------------------------------------------------------------
   @Test
   fun aeStateMattersOnlyForAuto() {
      val auto = loop()
      feed(auto, CameraConstants.SETTLE_TIMEOUT_FRAMES - 1, false, true)
      assertTrue(locks.isEmpty())
      feed(auto, 1, ae = false, awb = true)
      assertEquals(listOf(true), locks)
      locks.clear()
      val manual = loop(settings(manual = true))
      feed(manual, CameraConstants.SETTLE_FRAMES, ae = false, awb = true)
      assertEquals(listOf(false), locks)
   }

   // --------------------------------------------------------------------
   // A burst is refused before the lock; after it, each entry becomes a
   // locked request with its torch flag.
   // --------------------------------------------------------------------
   @Test
   fun burstOnlyAfterLock() {
      val l = loop()
      assertFalse(l.repeatPattern(listOf(true, false)))
      feed(l, CameraConstants.SETTLE_FRAMES, ae = true, awb = true)
      assertFalse(l.repeatPattern(emptyList()))
      assertTrue(l.repeatPattern(listOf(true, false)))
      val burst = target.bursts.single()
      assertEquals(listOf(true, false), burst.map { it.torch })
      assertTrue(burst.all { it.locked })
   }

   // --------------------------------------------------------------------
   // New settings: re-sent at once when idle and locked, deferred while
   // strobing or settling; a refusing session reports false.
   // --------------------------------------------------------------------
   @Test
   fun applyNewSettings() {
      val l = loop()
      assertTrue(l.apply(settings(iso = 400), strobing = false))
      assertTrue(target.repeats.isEmpty())
      feed(l, CameraConstants.SETTLE_FRAMES, ae = true, awb = true)
      val before = target.repeats.size
      assertTrue(l.apply(settings(iso = 800), strobing = true))
      assertEquals(before, target.repeats.size)
      assertTrue(l.apply(settings(iso = 1600), strobing = false))
      assertEquals(1600, target.repeats.last().settings.iso)
      target.accept = false
      assertFalse(l.apply(settings(iso = 100), strobing = false))
   }

   // --------------------------------------------------------------------
   // stop() stops the session repeating.
   // --------------------------------------------------------------------
   @Test
   fun stopStopsRepeating() {
      loop().stop()
      assertEquals(1, target.stops)
   }
}
// ===== end CaptureLoopTest =====
