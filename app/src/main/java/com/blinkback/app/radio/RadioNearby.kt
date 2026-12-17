// =======================================================================
// RadioNearby.kt
// Turns a RadioSnapshot into the radioNearby answer the lock judge
// takes. Pure Kotlin: runs in plain JVM tests.
//
// Radio cannot point at a spot. Only a strong signal, roughly in the
// same room, is allowed to back a light-based lock; far hits stay in
// the snapshot for the verdict list but never upgrade a lock.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.RadioSnapshot
import com.blinkback.app.radio.RadioConstants.NEARBY_RSSI_DBM

// -----------------------------------------------------------------------
// The near-hit rule, kept apart from merging so the threshold is
// applied in one place.
// -----------------------------------------------------------------------
object RadioNearby {

   // --------------------------------------------------------------------
   // true   a camera-like signal at NEARBY_RSSI_DBM or stronger
   // false  the check ran and heard nothing that close
   // null   the check did not run and heard nothing close, so the
   //        judge must treat radio as unknown, not as "no camera"
   // --------------------------------------------------------------------
   fun nearby(snapshot: RadioSnapshot): Boolean? = when {
      snapshot.hits.any { it.rssiDbm >= NEARBY_RSSI_DBM } -> true
      snapshot.report.status == CheckStatus.RAN -> false
      else -> null
   }
}
// ===== end RadioNearby =====
