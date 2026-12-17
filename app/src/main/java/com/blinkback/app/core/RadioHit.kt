// =======================================================================
// RadioHit.kt
// A nearby radio signal that looks like a camera. Radio never locks a
// spot on its own: it only upgrades a light-based lock to CONFIRMED.
// Android only shows nearby hotspots and Bluetooth broadcasts; a camera
// already joined to the hotel Wi-Fi, or using a 4G SIM, is invisible.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
// Where the signal came from.
// -----------------------------------------------------------------------
enum class RadioSource { WIFI_HOTSPOT, BLUETOOTH }

// -----------------------------------------------------------------------
//   name      SSID or Bluetooth name as broadcast (may be empty)
//   address   BSSID or Bluetooth address
//   rssiDbm   signal strength, dBm (closer is nearer 0)
//   reason    why it matched, e.g. "setup hotspot name pattern IPC-*"
// -----------------------------------------------------------------------
data class RadioHit(
   val source: RadioSource,
   val name: String,
   val address: String,
   val rssiDbm: Int,
   val reason: String,
)
// ===== end RadioHit =====
