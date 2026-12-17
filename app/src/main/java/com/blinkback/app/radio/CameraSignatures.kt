// =======================================================================
// CameraSignatures.kt
// Decides whether one Wi-Fi hotspot or Bluetooth name looks like a
// hidden or IP camera waiting to be set up, and says why. Pure Kotlin.
//
// What this can and cannot see: Android shows an app only nearby
// hotspots and Bluetooth adverts. A camera already joined to the hotel
// Wi-Fi, or one using a 4G SIM, is invisible here. Radio never locks a
// spot by itself; it only upgrades a light-based lock.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.RadioHit
import com.blinkback.app.core.RadioSource
import com.blinkback.app.radio.RadioConstants.CAMERA_MAKER_OUI_POINTS
import com.blinkback.app.radio.RadioConstants.HIT_POINTS
import com.blinkback.app.radio.RadioConstants.WIFI_MODULE_OUI_POINTS

// -----------------------------------------------------------------------
// The score for one signal and the plain-words reasons behind it.
// -----------------------------------------------------------------------
data class SignatureMatch(val points: Int, val reasons: List<String>) {
   val isHit: Boolean get() = points >= HIT_POINTS
   val reason: String get() = reasons.joinToString(" + ")
}

// -----------------------------------------------------------------------
// The matcher. The OUI table is injected so tests can use a tiny one.
// -----------------------------------------------------------------------
class CameraSignatures(
   private val ouis: OuiTable = OuiTable.bundled(),
   private val patterns: List<NamePattern> = NamePatterns.ALL,
) {

   // --------------------------------------------------------------------
   // Scores a Wi-Fi hotspot: best name rule plus the vendor prefix.
   // Returns null when nothing at all matched.
   // --------------------------------------------------------------------
   fun scoreWifi(ssid: String?, bssid: String?): SignatureMatch? {
      val name = scoreName(ssid)
      val vendor = scoreVendor(bssid)
      val parts = listOfNotNull(name, vendor)
      if (parts.isEmpty()) return null
      return SignatureMatch(
         parts.sumOf { it.first },
         parts.map { it.second },
      )
   }

   // --------------------------------------------------------------------
   // Scores a Bluetooth name. Bluetooth LE addresses are mostly random,
   // so the vendor prefix is not used: it would only add noise.
   // --------------------------------------------------------------------
   fun scoreBluetooth(name: String?): SignatureMatch? {
      val match = scoreName(name) ?: return null
      return SignatureMatch(match.first, listOf(match.second))
   }

   // --------------------------------------------------------------------
   // A RadioHit for a hotspot that scores as a camera, else null.
   // --------------------------------------------------------------------
   fun wifiHit(ssid: String?, bssid: String?, rssiDbm: Int): RadioHit? {
      val match = scoreWifi(ssid, bssid) ?: return null
      if (!match.isHit) return null
      return RadioHit(
         RadioSource.WIFI_HOTSPOT, ssid.orEmpty(), bssid.orEmpty(),
         rssiDbm, match.reason,
      )
   }

   // --------------------------------------------------------------------
   // A RadioHit for a Bluetooth device that scores as a camera, else null.
   // --------------------------------------------------------------------
   fun bluetoothHit(name: String?, address: String?, rssiDbm: Int): RadioHit? {
      val match = scoreBluetooth(name) ?: return null
      if (!match.isHit) return null
      return RadioHit(
         RadioSource.BLUETOOTH, name.orEmpty(), address.orEmpty(),
         rssiDbm, match.reason,
      )
   }

   // --------------------------------------------------------------------
   // Strongest name rule that matches, as (points, label). Rules are not
   // added up: "V380" in an MV hotspot is one clue, not two.
   // --------------------------------------------------------------------
   private fun scoreName(raw: String?): Pair<Int, String>? {
      val name = raw?.trim().orEmpty()
      if (name.isEmpty()) return null
      val upper = name.uppercase()
      val best = patterns
         .filter {
            it.regex.containsMatchIn(if (it.upperCase) upper else name)
         }
         .maxByOrNull { it.points } ?: return null
      return best.points to best.label
   }

   // --------------------------------------------------------------------
   // Vendor prefix weight as (points, label), or null if not listed.
   // --------------------------------------------------------------------
   private fun scoreVendor(address: String?): Pair<Int, String>? {
      val entry = ouis.lookup(address ?: return null) ?: return null
      return when (entry.ouiClass) {
         OuiClass.CAMERA_MAKER ->
            CAMERA_MAKER_OUI_POINTS to "camera maker's radio (${entry.vendor})"
         OuiClass.WIFI_MODULE ->
            WIFI_MODULE_OUI_POINTS to
               "common gadget Wi-Fi chip (${entry.vendor})"
      }
   }
}
// ===== end CameraSignatures =====
