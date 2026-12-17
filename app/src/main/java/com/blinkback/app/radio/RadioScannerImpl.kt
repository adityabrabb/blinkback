// =======================================================================
// RadioScannerImpl.kt
// The RadioScanner the sweep controller calls: runs the Wi-Fi and
// Bluetooth halves side by side and merges them into one RadioSnapshot.
// Pure Kotlin: the halves are passed in, so tests use fakes.
//
// Limit, stated on every result: Android cannot see a camera already
// joined to the hotel Wi-Fi or one on 4G. Radio only upgrades a
// light-based lock; it never locks a spot by itself.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.RadioScanner
import com.blinkback.app.core.RadioSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

// -----------------------------------------------------------------------
//   wifi        produces the Wi-Fi half (see WifiSnapshot)
//   bluetooth   produces the Bluetooth half (see BleScan)
//   dispatcher  where the halves run; IO by default, since both wait
// -----------------------------------------------------------------------
class RadioScannerImpl(
   private val wifi: suspend () -> RadioPart,
   private val bluetooth: suspend () -> RadioPart,
   private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : RadioScanner {

   // --------------------------------------------------------------------
   // Side effect: runs both scans at once, so the whole check takes as
   // long as the slower half. One half failing never sinks the other.
   // --------------------------------------------------------------------
   override suspend fun snapshot(): RadioSnapshot =
      withContext(dispatcher) {
         coroutineScope {
            val wifiPart = async { guarded(wifi) }
            val blePart = async { guarded(bluetooth) }
            RadioMerge.merge(wifiPart.await(), blePart.await())
         }
      }

   // --------------------------------------------------------------------
   // Runs one half and turns an unexpected error into an UNAVAILABLE
   // part. Cancellation is passed on so a stopped sweep stops the scan.
   // --------------------------------------------------------------------
   private suspend fun guarded(half: suspend () -> RadioPart): RadioPart =
      try {
         half()
      } catch (e: CancellationException) {
         throw e
      } catch (e: RuntimeException) {
         RadioPart.unavailable("scan error (${e.javaClass.simpleName})")
      }
}
// ===== end RadioScannerImpl =====
