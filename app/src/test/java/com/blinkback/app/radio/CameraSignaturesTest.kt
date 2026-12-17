// =======================================================================
// CameraSignaturesTest.kt
// Fixtures for name and vendor matching: real setup-hotspot names that
// must hit, near-misses that must not, vendor prefixes that only add
// weight, and empty or missing names.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.core.RadioSource
import com.blinkback.app.radio.RadioConstants.CAMERA_MAKER_OUI_POINTS
import com.blinkback.app.radio.RadioConstants.MEDIUM_NAME_POINTS
import com.blinkback.app.radio.RadioConstants.STRONG_NAME_POINTS
import com.blinkback.app.radio.RadioConstants.WEAK_NAME_POINTS
import com.blinkback.app.radio.RadioConstants.WIFI_MODULE_OUI_POINTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraSignaturesTest {

   // ----- A tiny table: one chip maker, one camera maker
   private val table = OuiTable.parse(
      sequenceOf(
         "240AC4|WIFI_MODULE|Espressif",
         "C056E3|CAMERA_MAKER|Hikvision",
      ),
   )
   private val sigs = CameraSignatures(ouis = table)

   // ----- Addresses: Espressif, Hikvision, unlisted, randomised
   private val espressif = "24:0a:c4:11:22:33"
   private val hikvision = "C0:56:E3:11:22:33"
   private val unlisted = "00:11:22:33:44:55"
   private val randomised = "26:0A:C4:11:22:33"

   // --------------------------------------------------------------------
   // Setup-hotspot names from the cited manuals hit on the name alone.
   // --------------------------------------------------------------------
   @Test
   fun knownSetupHotspotsHitOnNameAlone() {
      val names = listOf(
         "MV28604495", "GW_AP_2661480", "GW_IPC_1234", "IPC_A1B2",
         "EZVIZ_D12345678", "Tapo_Cam_1A2B",
         "chuangmi-camera-ipc019_miap1a2b", "HDWiFiCamPro_ABCD",
         "BATC-503023-XLUXU", "BATA825001CKETR", "DGOF-123456-LSWJN",
         "V380 Pro", "V380Pro_Home", "yoosee-cam", "LookCam_01",
      )
      for (name in names) {
         val hit = sigs.wifiHit(name, unlisted, -40)
         assertNotNull("expected a hit for $name", hit)
         assertEquals(RadioSource.WIFI_HOTSPOT, hit!!.source)
         assertTrue(hit.reason.isNotBlank())
      }
   }

   // --------------------------------------------------------------------
   // Look-alike everyday names score nothing at all.
   // --------------------------------------------------------------------
   @Test
   fun everydayNearMissesScoreNothing() {
      val names = listOf(
         "MV123", "MV28604495X", "zhimi-airpurifier-m1_miapddd8",
         "Campus_WiFi", "WiFiCampus", "Tapo_C200", "JioFiber-5G",
         "Airtel_Rahul", "EZVIZ", "Cameras4Less", "GWALIOR_HOME",
         "QuboPlug", "Qubotic_Lab",
      )
      for (name in names) {
         val score = sigs.scoreWifi(name, unlisted)
         assertNull("no score expected for $name", score)
      }
   }

   // --------------------------------------------------------------------
   // Medium and weak names alone stay below the hit line.
   // --------------------------------------------------------------------
   @Test
   fun mediumAndWeakNamesAloneAreNotHits() {
      val camera = sigs.scoreWifi("Home Camera", unlisted)!!
      assertEquals(MEDIUM_NAME_POINTS, camera.points)
      assertFalse(camera.isHit)
      val tuya = sigs.scoreWifi("SmartLife-1A2B", unlisted)!!
      assertEquals(WEAK_NAME_POINTS, tuya.points)
      assertFalse(tuya.isHit)
      assertFalse(sigs.scoreWifi("CP12345678", unlisted)!!.isHit)
      val qubo = sigs.scoreWifi("Qubo_Cam_1234", unlisted)!!
      assertEquals(MEDIUM_NAME_POINTS, qubo.points)
      assertTrue(qubo.reason.contains("Qubo"))
      assertFalse(qubo.isHit)
   }

   // --------------------------------------------------------------------
   // A generic chip prefix adds weak weight and never hits by itself.
   // --------------------------------------------------------------------
   @Test
   fun genericChipPrefixIsWeakWeightOnly() {
      val match = sigs.scoreWifi("", espressif)!!
      assertEquals(WIFI_MODULE_OUI_POINTS, match.points)
      assertFalse(match.isHit)
      assertTrue(match.reason.contains("Espressif"))
      assertNull(sigs.wifiHit("MyHome", espressif, -50))
      assertFalse(sigs.scoreWifi("SmartLife-1A2B", espressif)!!.isHit)
   }

   // --------------------------------------------------------------------
   // A camera maker's prefix alone is not a hit either.
   // --------------------------------------------------------------------
   @Test
   fun cameraMakerPrefixAloneIsNotAHit() {
      val match = sigs.scoreWifi(null, hikvision)!!
      assertEquals(CAMERA_MAKER_OUI_POINTS, match.points)
      assertFalse(match.isHit)
   }

   // --------------------------------------------------------------------
   // A loose name plus a vendor prefix crosses the line, with both
   // reasons given.
   // --------------------------------------------------------------------
   @Test
   fun looseNamePlusPrefixHits() {
      val hit = sigs.wifiHit("Home Camera", espressif, -55)!!
      assertTrue(hit.reason.contains("camera word"))
      assertTrue(hit.reason.contains("Espressif"))
      assertTrue(sigs.scoreWifi("SmartLife-1A2B", hikvision)!!.isHit)
      assertTrue(sigs.scoreWifi("CP12345678", hikvision)!!.isHit)
   }

   // --------------------------------------------------------------------
   // Randomised or malformed addresses add no vendor weight.
   // --------------------------------------------------------------------
   @Test
   fun randomisedOrMalformedAddressesAreIgnored() {
      assertNull(sigs.scoreWifi("", randomised))
      assertNull(sigs.scoreWifi("", "not-a-mac"))
      assertNull(sigs.scoreWifi("", "24:0a:c4"))
      assertNull(sigs.scoreWifi("", null))
   }

   // --------------------------------------------------------------------
   // Name rules take the best one, they do not add up.
   // --------------------------------------------------------------------
   @Test
   fun nameRulesTakeTheBestNotTheSum() {
      val match = sigs.scoreWifi("V380 Camera", unlisted)!!
      assertEquals(STRONG_NAME_POINTS, match.points)
   }

   // --------------------------------------------------------------------
   // Empty, blank and missing names never match or crash.
   // --------------------------------------------------------------------
   @Test
   fun emptyNamesNeverMatch() {
      assertNull(sigs.wifiHit("", unlisted, -40))
      assertNull(sigs.wifiHit(null, null, -40))
      assertNull(sigs.scoreBluetooth(""))
      assertNull(sigs.scoreBluetooth("   "))
      assertNull(sigs.bluetoothHit(null, "AA:BB:CC:DD:EE:FF", -60))
   }

   // --------------------------------------------------------------------
   // Bluetooth names use the same rules and report the right source.
   // --------------------------------------------------------------------
   @Test
   fun bluetoothNamesMatchWithoutVendorWeight() {
      val hit = sigs.bluetoothHit("V380-1234", "24:0A:C4:00:00:01", -70)!!
      assertEquals(RadioSource.BLUETOOTH, hit.source)
      assertEquals("V380-1234", hit.name)
      assertNull(sigs.bluetoothHit("Galaxy Buds2", espressif, -60))
      assertFalse(sigs.scoreBluetooth("Camera")!!.isHit)
   }
}
// ===== end CameraSignaturesTest =====
