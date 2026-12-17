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
import com.blinkback.app.radio.RadioConstants.LIMIT_NOTE

// -----------------------------------------------------------------------
// Merges the Wi-Fi and Bluetooth halves into one RadioSnapshot.
// -----------------------------------------------------------------------
object RadioMerge {

   // --------------------------------------------------------------------
   // Hits from both halves, strongest signal first, one per address.
   // The report RAN if either half ran; the reason always names both
   // halves and the radio's blind spots, so a quiet radio is never
   // read as "room safe".
   // --------------------------------------------------------------------
   fun merge(wifi: RadioPart, bluetooth: RadioPart): RadioSnapshot {
      val hits = (wifi.hits + bluetooth.hits)
         .sortedByDescending { it.rssiDbm }
         .distinctBy { it.source to it.address.ifEmpty { it.name } }
      val reason = "Wi-Fi: ${wifi.detail}. Bluetooth: ${bluetooth.detail}. " +
         LIMIT_NOTE
      val report = CheckReport(
         Check.RADIO, overallStatus(wifi.status, bluetooth.status), reason,
      )
      return RadioSnapshot(hits, report)
   }

   // --------------------------------------------------------------------
   // RAN beats SKIPPED beats UNAVAILABLE: the check counts as run if
   // any half ran, and as fixable by the user if any half was skipped.
   // --------------------------------------------------------------------
   fun overallStatus(a: CheckStatus, b: CheckStatus): CheckStatus = when {
      a == CheckStatus.RAN || b == CheckStatus.RAN -> CheckStatus.RAN
      a == CheckStatus.SKIPPED || b == CheckStatus.SKIPPED ->
         CheckStatus.SKIPPED
      else -> CheckStatus.UNAVAILABLE
   }
}
// ===== end RadioMerge =====
