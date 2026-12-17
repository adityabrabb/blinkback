// =======================================================================
// RadioConstants.kt
// Every tuning number the radio check uses, in one place, with why.
// =======================================================================
package com.blinkback.app.radio

// -----------------------------------------------------------------------
// Scores are whole points so sums never suffer float rounding. A signal
// is a hit only when its points reach HIT_POINTS. No vendor prefix alone
// can reach it, so a plain smart plug is never called a camera.
// -----------------------------------------------------------------------
object RadioConstants {
   // ----- Name pattern strengths
   const val STRONG_NAME_POINTS = 10   // a camera brand's setup hotspot
   const val MEDIUM_NAME_POINTS = 6    // camera word, or a loose pattern
   const val WEAK_NAME_POINTS = 4      // setup hotspot shared by gadgets

   // ----- Vendor prefix (OUI) strengths, never a hit on their own
   const val CAMERA_MAKER_OUI_POINTS = 5
   const val WIFI_MODULE_OUI_POINTS = 3

   // ----- Score needed to report a hit
   const val HIT_POINTS = 9

   // ----- A MAC address is six bytes; the OUI is the first three
   const val MAC_BYTES = 6
   const val OUI_BYTES = 3
   const val HEX_RADIX = 16

   // ----- Bit 1 of the first byte marks a locally administered
   // ----- (randomised) address, whose prefix names no vendor
   const val LOCAL_ADMIN_BIT = 0x02

   // ----- Wi-Fi: how long to wait for a fresh scan to finish. Android
   // ----- scans take 2-4 s; past this we fall back to cached results.
   const val WIFI_SCAN_TIMEOUT_MS = 8_000L

   // ----- Cached Wi-Fi results older than this may be from another
   // ----- room, so they are dropped
   const val WIFI_MAX_RESULT_AGE_MS = 120_000L
   const val MICROS_PER_MILLI = 1_000L

   // ----- Bluetooth LE: one short scan. Cheap cameras advertise every
   // ----- 100-1000 ms, so 6 s catches several adverts each.
   const val BLE_SCAN_MS = 6_000L
   const val MILLIS_PER_SECOND = 1_000L

   // ----- Bundled vendor prefix table, beside this package's classes
   const val OUI_RESOURCE = "camera_ouis.txt"
   const val OUI_FIELD_SEPARATOR = '|'
   const val OUI_FIELD_COUNT = 3
   const val OUI_COMMENT = '#'

   // ----- A hit this strong or stronger is roughly in the same room;
   // ----- through a wall or two a phone hears setup hotspots and BLE
   // ----- adverts at about -75 to -90 dBm. Only near hits back a lock.
   const val NEARBY_RSSI_DBM = -70

   // ----- Leads the reason when Wi-Fi could not scan but Bluetooth did
   const val BLUETOOTH_ONLY_NOTE = "Bluetooth only. "

   // ----- Shown on every radio result so no one reads it as "safe"
   const val LIMIT_NOTE =
      "Radio can't see a camera already on the hotel Wi-Fi or a 4G " +
         "camera; it only backs up a light-based lock."
}
// ===== end RadioConstants =====
