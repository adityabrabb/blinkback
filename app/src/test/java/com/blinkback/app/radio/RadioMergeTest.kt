// =======================================================================
// RadioMergeTest.kt
// Merging the Wi-Fi and Bluetooth halves: overall status, the reason
// text, hit order and duplicates; and stale Wi-Fi results.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.RadioHit
import com.blinkback.app.core.RadioSource
import com.blinkback.app.radio.RadioConstants.LIMIT_NOTE
import com.blinkback.app.radio.RadioConstants.WIFI_MAX_RESULT_AGE_MS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioMergeTest {

   private val ran = CheckStatus.RAN
   private val skipped = CheckStatus.SKIPPED
   private val none = CheckStatus.UNAVAILABLE

   // --------------------------------------------------------------------
   // A hit with just the fields these tests care about.
   // --------------------------------------------------------------------
   private fun hit(source: RadioSource, address: String, rssi: Int) =
      RadioHit(source, "MV12345678", address, rssi, "test")

   // --------------------------------------------------------------------
   // RAN beats SKIPPED beats UNAVAILABLE, in either order.
   // --------------------------------------------------------------------
   @Test
   fun overallStatusPrefersRanThenSkipped() {
      assertEquals(ran, RadioMerge.overallStatus(ran, none))
      assertEquals(ran, RadioMerge.overallStatus(skipped, ran))
      assertEquals(skipped, RadioMerge.overallStatus(none, skipped))
      assertEquals(none, RadioMerge.overallStatus(none, none))
   }

   // --------------------------------------------------------------------
   // The report is the RADIO check, names both halves, and always
   // carries the blind-spot note, even with nothing found.
   // --------------------------------------------------------------------
   @Test
   fun reportNamesBothHalvesAndTheLimit() {
      val snap = RadioMerge.merge(
         RadioPart.ran(emptyList(), "fresh scan, 12 networks heard"),
         RadioPart.skipped("skipped, permission denied"),
      )
      assertEquals(Check.RADIO, snap.report.check)
      assertEquals(ran, snap.report.status)
      assertTrue(snap.report.reason.contains("fresh scan"))
      assertTrue(snap.report.reason.contains("permission denied"))
      assertTrue(snap.report.reason.endsWith(LIMIT_NOTE))
      assertTrue(snap.hits.isEmpty())
   }

   // --------------------------------------------------------------------
   // Hits come strongest first, one per source and address.
   // --------------------------------------------------------------------
   @Test
   fun hitsSortedStrongestFirstAndDeduplicated() {
      val wifi = RadioPart.ran(
         listOf(
            hit(RadioSource.WIFI_HOTSPOT, "A", -70),
            hit(RadioSource.WIFI_HOTSPOT, "A", -40),
         ),
         "fresh scan",
      )
      val ble = RadioPart.ran(
         listOf(hit(RadioSource.BLUETOOTH, "A", -55)), "1 device",
      )
      val hits = RadioMerge.merge(wifi, ble).hits
      assertEquals(listOf(-40, -55), hits.map { it.rssiDbm })
   }

   // --------------------------------------------------------------------
   // Wi-Fi results older than the limit are dropped; fresh ones and odd
   // negative ages count.
   // --------------------------------------------------------------------
   @Test
   fun staleHotspotsAreDropped() {
      val sigs = CameraSignatures(ouis = OuiTable(emptyMap()))
      val seen = listOf(
         HotspotSeen("MV11111111", "", -50, 0L),
         HotspotSeen("MV22222222", "", -50, -5L),
         HotspotSeen("MV33333333", "", -50, WIFI_MAX_RESULT_AGE_MS + 1),
      )
      assertEquals(2, HotspotMatch.hits(seen, sigs).size)
      assertEquals(2, HotspotMatch.freshCount(seen))
   }
}
// ===== end RadioMergeTest =====
