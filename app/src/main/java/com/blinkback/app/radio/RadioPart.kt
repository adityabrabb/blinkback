// =======================================================================
// RadioPart.kt
// The result of one half of the radio check: Wi-Fi or Bluetooth.
// Pure Kotlin: runs in plain JVM tests.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.RadioHit

// -----------------------------------------------------------------------
// One half's outcome.
//   hits     camera-like signals found (empty if it did not run)
//   status   RAN, SKIPPED (user can fix: permission, switched off) or
//            UNAVAILABLE (this phone cannot: no hardware, scan error)
//   detail   plain words, e.g. "used cached results: scan throttled"
// -----------------------------------------------------------------------
data class RadioPart(
   val hits: List<RadioHit>,
   val status: CheckStatus,
   val detail: String,
) {
   companion object {
      // -----------------------------------------------------------------
      // A half that ran, with what it found.
      // -----------------------------------------------------------------
      fun ran(hits: List<RadioHit>, detail: String) =
         RadioPart(hits, CheckStatus.RAN, detail)

      // -----------------------------------------------------------------
      // A half the user could enable (permission denied, radio off).
      // -----------------------------------------------------------------
      fun skipped(detail: String) =
         RadioPart(emptyList(), CheckStatus.SKIPPED, detail)

      // -----------------------------------------------------------------
      // A half this phone cannot run, or that failed.
      // -----------------------------------------------------------------
      fun unavailable(detail: String) =
         RadioPart(emptyList(), CheckStatus.UNAVAILABLE, detail)
   }
}
// ===== end RadioPart =====
