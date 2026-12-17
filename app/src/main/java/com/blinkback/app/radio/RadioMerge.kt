// =======================================================================
// RadioMerge.kt
// Merges the Wi-Fi and Bluetooth halves into the single RADIO check
// report the verdict screen shows. Pure Kotlin.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.RadioSnapshot
import com.blinkback.app.radio.RadioConstants.BLUETOOTH_ONLY_NOTE
import com.blinkback.app.radio.RadioConstants.LIMIT_NOTE

// -----------------------------------------------------------------------
// Merges the Wi-Fi and Bluetooth halves into one RadioSnapshot.
// -----------------------------------------------------------------------
object RadioMerge {

   // --------------------------------------------------------------------
   // Hits from both halves, strongest signal first, one per address.
   // Wi-Fi decides the status: setup hotspots are the main channel and
   // most cheap cameras never advertise over Bluetooth, so a Bluetooth-
   // only scan must not report the check as RAN. Bluetooth hits are
   // kept either way. The reason always names both halves and the
   // radio's blind spots, so a quiet radio is never read as "room safe".
   // --------------------------------------------------------------------
   fun merge(wifi: RadioPart, bluetooth: RadioPart): RadioSnapshot {
      val hits = (wifi.hits + bluetooth.hits)
         .sortedByDescending { it.rssiDbm }
         .distinctBy { it.source to it.address.ifEmpty { it.name } }
      val report = CheckReport(
         Check.RADIO, wifi.status, reason(wifi, bluetooth),
      )
      return RadioSnapshot(hits, report)
   }

   // --------------------------------------------------------------------
   // The words shown on the verdict screen. When only Bluetooth ran it
   // leads with "Bluetooth only" so the user sees the main half is off.
   // --------------------------------------------------------------------
   fun reason(wifi: RadioPart, bluetooth: RadioPart): String {
      val bluetoothOnly = wifi.status != CheckStatus.RAN &&
         bluetooth.status == CheckStatus.RAN
      val lead = if (bluetoothOnly) BLUETOOTH_ONLY_NOTE else ""
      return lead + "Wi-Fi: ${wifi.detail}. " +
         "Bluetooth: ${bluetooth.detail}. " + LIMIT_NOTE
   }
}
// ===== end RadioMerge =====
