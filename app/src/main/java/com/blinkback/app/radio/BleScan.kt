// =======================================================================
// BleScan.kt
// One short Bluetooth LE scan for camera-like device names. Android
// wrapper: scans for BLE_SCAN_MS, keeps each device's name and strongest
// signal, then matches names through CameraSignatures.
//
// Limit: most BLE addresses are random and most cheap cameras never
// advertise over Bluetooth at all. A miss here means nothing; a hit only
// upgrades a light-based lock.
// =======================================================================
package com.blinkback.app.radio

import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import com.blinkback.app.radio.RadioConstants.BLE_SCAN_MS
import com.blinkback.app.radio.RadioConstants.MILLIS_PER_SECOND
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay

// -----------------------------------------------------------------------
// One device heard during the scan: its advertised name (may be empty)
// and the strongest signal seen.
// -----------------------------------------------------------------------
private data class BleSeen(val name: String, val rssiDbm: Int)

// -----------------------------------------------------------------------
// Takes BLE snapshots. Holds the application context only.
// -----------------------------------------------------------------------
class BleScan(
   context: Context,
   private val signatures: CameraSignatures,
) {
   private val app = context.applicationContext

   // --------------------------------------------------------------------
   // Side effect: runs one BLE scan for BLE_SCAN_MS. Never throws for
   // permission or radio state: those come back as a SKIPPED or
   // UNAVAILABLE part.
   // --------------------------------------------------------------------
   suspend fun take(): RadioPart =
      when (val ready = RadioReadiness.bluetooth(app)) {
         is Readiness.Blocked -> ready.part
         is Readiness.Ready -> scan(ready.radio)
      }

   // --------------------------------------------------------------------
   // Side effect: starts the scan, waits, and always stops it again.
   // --------------------------------------------------------------------
   private suspend fun scan(adapter: BluetoothAdapter): RadioPart {
      val scanner = adapter.bluetoothLeScanner
         ?: return RadioPart.unavailable("Bluetooth scanner not ready")
      val seen = ConcurrentHashMap<String, BleSeen>()
      val failure = AtomicInteger(0)
      val callback = Collector(seen, failure)
      try {
         scanner.startScan(null, settings(), callback)
         delay(BLE_SCAN_MS)
      } catch (e: SecurityException) {
         return RadioPart.unavailable("blocked by Android")
      } finally {
         stopQuietly { scanner.stopScan(callback) }
      }
      if (failure.get() != 0 && seen.isEmpty()) {
         return RadioPart.unavailable("scan failed (code ${failure.get()})")
      }
      val hits = seen.mapNotNull { (address, dev) ->
         signatures.bluetoothHit(dev.name, address, dev.rssiDbm)
      }
      val seconds = BLE_SCAN_MS / MILLIS_PER_SECOND
      return RadioPart.ran(hits, "${seen.size} devices in $seconds s")
   }

   // --------------------------------------------------------------------
   // Low-latency settings: the scan is short, so speed beats battery.
   // --------------------------------------------------------------------
   private fun settings(): ScanSettings = ScanSettings.Builder()
      .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
      .build()

   // --------------------------------------------------------------------
   // Side effect: runs a stop call, ignoring errors from a radio that
   // was switched off mid-scan.
   // --------------------------------------------------------------------
   private fun stopQuietly(stop: () -> Unit) {
      try {
         stop()
      } catch (e: SecurityException) {
         // ----- permission revoked mid-scan: the scan is already dead
      } catch (e: IllegalStateException) {
         // ----- Bluetooth turned off mid-scan: same
      }
   }

   // --------------------------------------------------------------------
   // Receives scan results on a binder thread and records each device.
   // Keeps the first non-empty name and the strongest signal.
   // --------------------------------------------------------------------
   private class Collector(
      private val seen: ConcurrentHashMap<String, BleSeen>,
      private val failure: AtomicInteger,
   ) : ScanCallback() {
      override fun onScanResult(callbackType: Int, result: ScanResult) {
         record(result)
      }

      override fun onBatchScanResults(results: MutableList<ScanResult>) {
         results.forEach { record(it) }
      }

      override fun onScanFailed(errorCode: Int) {
         failure.set(errorCode)
      }

      // Keeps one entry per device address, its name and strongest RSSI.
      private fun record(result: ScanResult) {
         val address = result.device?.address ?: return
         val name = result.scanRecord?.deviceName.orEmpty()
         seen.merge(address, BleSeen(name, result.rssi)) { old, new ->
            BleSeen(
               old.name.ifEmpty { new.name },
               maxOf(old.rssiDbm, new.rssiDbm),
            )
         }
      }
   }
}
// ===== end BleScan =====
