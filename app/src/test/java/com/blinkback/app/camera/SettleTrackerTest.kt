// =======================================================================
// SettleTrackerTest.kt
// Converge-then-lock: settled runs, broken runs, timeout, and reset.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettleTrackerTest {

   // --------------------------------------------------------------------
   // Locks once after enough settled frames in a row.
   // --------------------------------------------------------------------
   @Test
   fun locksAfterRunOfSettled() {
      val t = SettleTracker(neededInRow = 3, timeout = 10)
      assertEquals(SettleStep.WAITING, t.onResult(true))
      assertEquals(SettleStep.WAITING, t.onResult(true))
      assertEquals(SettleStep.LOCK_NOW, t.onResult(true))
      assertFalse(t.timedOut)
      assertEquals(SettleStep.LOCKED, t.onResult(true))
   }

   // --------------------------------------------------------------------
   // An unsettled frame restarts the count.
   // --------------------------------------------------------------------
   @Test
   fun unsettledFrameRestartsRun() {
      val t = SettleTracker(neededInRow = 2, timeout = 10)
      t.onResult(true)
      t.onResult(false)
      assertEquals(SettleStep.WAITING, t.onResult(true))
      assertEquals(SettleStep.LOCK_NOW, t.onResult(true))
   }

   // --------------------------------------------------------------------
   // Never settling still locks at the timeout, flagged.
   // --------------------------------------------------------------------
   @Test
   fun timeoutLocksAnyway() {
      val t = SettleTracker(neededInRow = 3, timeout = 4)
      repeat(3) { assertEquals(SettleStep.WAITING, t.onResult(false)) }
      assertEquals(SettleStep.LOCK_NOW, t.onResult(false))
      assertTrue(t.timedOut)
   }

   // --------------------------------------------------------------------
   // Zero or negative limits are raised to sane values.
   // --------------------------------------------------------------------
   @Test
   fun badArgumentsAreCoerced() {
      val t = SettleTracker(neededInRow = 0, timeout = -1)
      assertEquals(SettleStep.LOCK_NOW, t.onResult(true))
   }

   // --------------------------------------------------------------------
   // reset() allows a fresh lock.
   // --------------------------------------------------------------------
   @Test
   fun resetStartsOver() {
      val t = SettleTracker(neededInRow = 1, timeout = 5)
      t.onResult(true)
      t.reset()
      assertEquals(SettleStep.LOCK_NOW, t.onResult(true))
   }
}
// ===== end SettleTrackerTest =====
