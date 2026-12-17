// =======================================================================
// WifiSnapshot.kt
// One Wi-Fi scan for camera setup hotspots. Android wrapper: asks for a
// fresh scan once, waits for it with a timeout, and falls back to the
// phone's cached results (saying so) when Android throttles the scan.
//
// Limit: this sees only hotspots a camera broadcasts itself, usually
// while waiting to be set up. A camera already on the hotel Wi-Fi, or
// on 4G, does not show up. Radio only upgrades a light-based lock.
// =======================================================================
package com.blinkback.app.radio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.blinkback.app.radio.RadioConstants.MICROS_PER_MILLI
import com.blinkback.app.radio.RadioConstants.WIFI_SCAN_TIMEOUT_MS
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

// -----------------------------------------------------------------------
// How the scan request went, and the words the report uses for it.
// -----------------------------------------------------------------------
private enum class ScanFreshness(val detail: String) {
   FRESH("fresh scan"),
   THROTTLED("cached results, Android allows 4 scans per 2 minutes"),
   NOT_UPDATED("cached results, the new scan did not finish"),
   TIMED_OUT("cached results, the scan timed out"),
}

// -----------------------------------------------------------------------
// Takes Wi-Fi snapshots. Holds the application context only.
// -----------------------------------------------------------------------
class WifiSnapshot(
   context: Context,
   private val signatures: CameraSignatures,
) {
   private val app = context.applicationContext

   // --------------------------------------------------------------------
   // Side effect: starts one Wi-Fi scan (if allowed). Suspends up to
   // WIFI_SCAN_TIMEOUT_MS. Never throws for permission or radio state:
   // those come back as a SKIPPED or UNAVAILABLE part.
   // --------------------------------------------------------------------
   suspend fun take(): RadioPart =
      when (val ready = RadioReadiness.wifi(app)) {
         is Readiness.Blocked -> ready.part
         is Readiness.Ready -> scan(ready.radio)
      }

   // --------------------------------------------------------------------
   // Runs the scan and matches what it saw.
   // --------------------------------------------------------------------
   private suspend fun scan(wifi: WifiManager): RadioPart = try {
      val freshness = requestScan(wifi)
      val seen = wifi.scanResults.orEmpty().map { toSeen(it) }
      val hits = HotspotMatch.hits(seen, signatures)
      val count = HotspotMatch.freshCount(seen)
      RadioPart.ran(hits, "${freshness.detail}, $count networks heard")
   } catch (e: SecurityException) {
      RadioPart.unavailable("blocked by Android (${e.javaClass.simpleName})")
   }

   // --------------------------------------------------------------------
   // Side effect: asks for one fresh scan and waits for Android's "scan
   // finished" broadcast. The receiver is always unregistered.
   // --------------------------------------------------------------------
   @Suppress("DEPRECATION") // startScan is deprecated but still the API
   private suspend fun requestScan(wifi: WifiManager): ScanFreshness {
      val done = CompletableDeferred<Boolean>()
      val receiver = object : BroadcastReceiver() {
         override fun onReceive(context: Context?, intent: Intent?) {
            done.complete(
               intent?.getBooleanExtra(
                  WifiManager.EXTRA_RESULTS_UPDATED, false,
               ) ?: false,
            )
         }
      }
      ContextCompat.registerReceiver(
         app, receiver,
         IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION),
         ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      try {
         if (!wifi.startScan()) return ScanFreshness.THROTTLED
         val updated = withTimeoutOrNull(WIFI_SCAN_TIMEOUT_MS) {
            done.await()
         } ?: return ScanFreshness.TIMED_OUT
         return if (updated) ScanFreshness.FRESH else ScanFreshness.NOT_UPDATED
      } finally {
         unregister(receiver)
      }
   }

   // --------------------------------------------------------------------
   // Side effect: unregisters the receiver; ignores "not registered".
   // --------------------------------------------------------------------
   private fun unregister(receiver: BroadcastReceiver) {
      try {
         app.unregisterReceiver(receiver)
      } catch (e: IllegalArgumentException) {
         // ----- already gone: nothing to clean up
      }
   }

   // --------------------------------------------------------------------
   // Pulls the fields we use out of Android's ScanResult. The SSID
   // field is deprecated on Android 13 but still filled in.
   // --------------------------------------------------------------------
   @Suppress("DEPRECATION")
   private fun toSeen(result: ScanResult): HotspotSeen {
      val nowMicros = SystemClock.elapsedRealtime() * MICROS_PER_MILLI
      val ageMs = (nowMicros - result.timestamp) / MICROS_PER_MILLI
      return HotspotSeen(
         ssid = result.SSID.orEmpty(),
         bssid = result.BSSID.orEmpty(),
         rssiDbm = result.level,
         ageMs = ageMs,
      )
   }
}
// ===== end WifiSnapshot =====
