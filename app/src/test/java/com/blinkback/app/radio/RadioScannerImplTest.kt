// =======================================================================
// RadioScannerImplTest.kt
// The combined scanner with fake halves: both run, one fails, both
// blocked, and a stopped sweep cancels the scan.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.RadioHit
import com.blinkback.app.core.RadioSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioScannerImplTest {

   private val bleHit = RadioHit(
      RadioSource.BLUETOOTH, "V380-1", "AA:BB:CC:DD:EE:FF", -60, "test",
   )

   // --------------------------------------------------------------------
   // A scanner whose halves are the given fakes, on the test scheduler.
   // --------------------------------------------------------------------
   private fun TestScope.scanner(
      wifi: suspend () -> RadioPart,
      ble: suspend () -> RadioPart,
   ) = RadioScannerImpl(wifi, ble, StandardTestDispatcher(testScheduler))

   // --------------------------------------------------------------------
   // Both halves ran: hits merged, check RAN.
   // --------------------------------------------------------------------
   @Test
   fun bothHalvesMerge() = runTest {
      val snap = scanner(
         { RadioPart.ran(emptyList(), "fresh scan") },
         { RadioPart.ran(listOf(bleHit), "3 devices") },
      ).snapshot()
      assertEquals(CheckStatus.RAN, snap.report.status)
      assertEquals(listOf(bleHit), snap.hits)
   }

   // --------------------------------------------------------------------
   // A half that throws becomes UNAVAILABLE; the other's hits are still
   // kept. Wi-Fi failing makes the whole check UNAVAILABLE.
   // --------------------------------------------------------------------
   @Test
   fun failingHalfDoesNotSinkTheOther() = runTest {
      val snap = scanner(
         { throw IllegalStateException("radio died") },
         { RadioPart.ran(listOf(bleHit), "3 devices") },
      ).snapshot()
      assertEquals(CheckStatus.UNAVAILABLE, snap.report.status)
      assertTrue(snap.report.reason.contains("IllegalStateException"))
      assertEquals(1, snap.hits.size)
   }

   // --------------------------------------------------------------------
   // Both blocked by the user: SKIPPED with both reasons.
   // --------------------------------------------------------------------
   @Test
   fun bothBlockedIsSkipped() = runTest {
      val snap = scanner(
         { RadioPart.skipped("skipped, Wi-Fi off") },
         { RadioPart.unavailable("no Bluetooth LE on this phone") },
      ).snapshot()
      assertEquals(CheckStatus.SKIPPED, snap.report.status)
      assertTrue(snap.report.reason.contains("Wi-Fi off"))
      assertTrue(snap.report.reason.contains("no Bluetooth LE"))
   }

   // --------------------------------------------------------------------
   // Cancelling the sweep cancels the scan instead of reporting an error.
   // --------------------------------------------------------------------
   @Test
   fun cancellationIsPassedOn() = runTest {
      var cancelled = false
      val job = launch {
         try {
            scanner({ awaitCancellation() }, { awaitCancellation() })
               .snapshot()
         } catch (e: CancellationException) {
            cancelled = true
            throw e
         }
      }
      testScheduler.advanceUntilIdle()
      job.cancel()
      job.join()
      assertTrue(cancelled)
   }
}
// ===== end RadioScannerImplTest =====
