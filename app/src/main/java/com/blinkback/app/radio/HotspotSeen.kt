// =======================================================================
// HotspotSeen.kt
// Turns the hotspots one Wi-Fi scan saw into camera hits, dropping any
// result too old to trust. Pure Kotlin: runs in plain JVM tests.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.RadioHit
import com.blinkback.app.radio.RadioConstants.WIFI_MAX_RESULT_AGE_MS

// -----------------------------------------------------------------------
// One hotspot from a scan, already pulled out of Android's ScanResult.
//   ssid      network name ("" for a hidden network)
//   bssid     the hotspot's address
//   rssiDbm   signal strength, dBm
//   ageMs     how long ago the phone last heard it
// -----------------------------------------------------------------------
data class HotspotSeen(
   val ssid: String,
   val bssid: String,
   val rssiDbm: Int,
   val ageMs: Long,
)

// -----------------------------------------------------------------------
// Filtering and matching of scan results.
// -----------------------------------------------------------------------
object HotspotMatch {

   // --------------------------------------------------------------------
   // Camera hits among the hotspots heard recently. A cached result from
   // minutes ago may have been heard in another room, so it is dropped;
   // a negative age (clock oddity) is treated as fresh.
   // --------------------------------------------------------------------
   fun hits(
      seen: List<HotspotSeen>,
      signatures: CameraSignatures,
   ): List<RadioHit> = seen
      .filter { it.ageMs <= WIFI_MAX_RESULT_AGE_MS }
      .mapNotNull { signatures.wifiHit(it.ssid, it.bssid, it.rssiDbm) }

   // --------------------------------------------------------------------
   // How many of the hotspots are recent enough to count.
   // --------------------------------------------------------------------
   fun freshCount(seen: List<HotspotSeen>): Int =
      seen.count { it.ageMs <= WIFI_MAX_RESULT_AGE_MS }
}
// ===== end HotspotSeen =====
