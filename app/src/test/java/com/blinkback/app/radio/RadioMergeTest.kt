// =======================================================================
// RadioMergeTest.kt
// Merging the Wi-Fi and Bluetooth halves: Wi-Fi-led status, the reason
// text, hit order and duplicates; and stale Wi-Fi results.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.RadioHit
import com.blinkback.app.core.RadioSource
import com.blinkback.app.radio.RadioConstants.BLUETOOTH_ONLY_NOTE
import com.blinkback.app.radio.RadioConstants.LIMIT_NOTE
import com.blinkback.app.radio.RadioConstants.WIFI_MAX_RESULT_AGE_MS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
   // The Wi-Fi half decides the status, whatever Bluetooth did.
   // --------------------------------------------------------------------
   @Test
   fun wifiHalfDecidesTheStatus() {
      val bleRan = RadioPart.ran(emptyList(), "3 devices heard")
      val cases = listOf(
         RadioPart.ran(emptyList(), "fresh scan") to ran,
         RadioPart.skipped("skipped, Wi-Fi off") to skipped,
         RadioPart.unavailable("no Wi-Fi on this phone") to none,
      )
      for ((wifi, expected) in cases) {
         assertEquals(expected, RadioMerge.merge(wifi, bleRan).report.status)
      }
   }

   // --------------------------------------------------------------------
   // Wi-Fi ran, Bluetooth skipped: RAN, both halves named, the blind-
   // spot note always carried, even with nothing found.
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
      assertFalse(snap.report.reason.startsWith(BLUETOOTH_ONLY_NOTE))
      assertTrue(snap.hits.isEmpty())
   }

   // --------------------------------------------------------------------
   // Bluetooth ran, Wi-Fi skipped: SKIPPED and says "Bluetooth only",
   // but the Bluetooth hit is still kept for the verdict list.
   // --------------------------------------------------------------------
   @Test
   fun bluetoothOnlyIsSkippedButKeepsItsHits() {
      val snap = RadioMerge.merge(
         RadioPart.skipped("skipped, permission denied"),
         RadioPart.ran(listOf(hit(RadioSource.BLUETOOTH, "B", -60)), "ok"),
      )
      assertEquals(skipped, snap.report.status)
      assertTrue(snap.report.reason.startsWith(BLUETOOTH_ONLY_NOTE))
      assertTrue(snap.report.reason.contains("permission denied"))
      assertEquals(1, snap.hits.size)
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
