// =======================================================================
// RadioNearbyTest.kt
// The near-hit rule: only a strong signal backs a lock, a far one never
// does, and a check that did not run answers "unknown", not "no".
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.RadioHit
import com.blinkback.app.core.RadioSnapshot
import com.blinkback.app.core.RadioSource
import com.blinkback.app.radio.RadioConstants.NEARBY_RSSI_DBM
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RadioNearbyTest {

   // --------------------------------------------------------------------
   // A snapshot with one hit per signal strength given.
   // --------------------------------------------------------------------
   private fun snap(status: CheckStatus, vararg rssi: Int): RadioSnapshot {
      val hits = rssi.map {
         RadioHit(RadioSource.WIFI_HOTSPOT, "MV12345678", "A", it, "test")
      }
      return RadioSnapshot(hits, CheckReport(Check.RADIO, status, "test"))
   }

   // --------------------------------------------------------------------
   // A hit in the next room (-90 dBm) is kept but is not nearby.
   // --------------------------------------------------------------------
   @Test
   fun farHitIsNotNearby() {
      assertEquals(false, RadioNearby.nearby(snap(CheckStatus.RAN, -90)))
   }

   // --------------------------------------------------------------------
   // At the threshold or stronger counts; one dB weaker does not.
   // --------------------------------------------------------------------
   @Test
   fun thresholdIsInclusive() {
      val ran = CheckStatus.RAN
      assertEquals(true, RadioNearby.nearby(snap(ran, NEARBY_RSSI_DBM)))
      assertEquals(true, RadioNearby.nearby(snap(ran, -95, -40)))
      assertEquals(
         false, RadioNearby.nearby(snap(ran, NEARBY_RSSI_DBM - 1)),
      )
   }

   // --------------------------------------------------------------------
   // Nothing heard: "no" only if the check ran, else "unknown".
   // --------------------------------------------------------------------
   @Test
   fun quietCheckIsNoOnlyWhenItRan() {
      assertEquals(false, RadioNearby.nearby(snap(CheckStatus.RAN)))
      assertNull(RadioNearby.nearby(snap(CheckStatus.SKIPPED)))
      assertNull(RadioNearby.nearby(snap(CheckStatus.UNAVAILABLE, -85)))
   }

   // --------------------------------------------------------------------
   // A near Bluetooth hit still counts when Wi-Fi was skipped.
   // --------------------------------------------------------------------
   @Test
   fun nearHitCountsEvenWhenSkipped() {
      assertEquals(true, RadioNearby.nearby(snap(CheckStatus.SKIPPED, -50)))
   }
}
// ===== end RadioNearbyTest =====
