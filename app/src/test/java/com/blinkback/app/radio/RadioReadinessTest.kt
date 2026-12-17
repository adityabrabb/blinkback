// =======================================================================
// RadioReadinessTest.kt
// The pre-scan checks on a simulated phone (Robolectric), per Android
// version: which permission is asked for, when the location switch
// matters, and that each blocked radio comes back with the right reason.
// =======================================================================
package com.blinkback.app.radio

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import com.blinkback.app.core.CheckStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 33])
class RadioReadinessTest {

   private val app: Application = RuntimeEnvironment.getApplication()
   private val location = app.getSystemService(LocationManager::class.java)

   // --------------------------------------------------------------------
   // Default phone: BLE hardware, every radio and the location switch
   // on, no permission granted yet.
   // --------------------------------------------------------------------
   @Before
   fun readyPhone() {
      shadowOf(app.packageManager)
         .setSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE, true)
      shadowOf(location).setLocationEnabled(true)
      setWifi(true)
      shadowOf(adapter()).setEnabled(true)
   }

   // --------------------------------------------------------------------
   // Side effect: flips the simulated Wi-Fi switch. Apps may no longer
   // call this on a real phone; Robolectric's shadow honours it.
   // --------------------------------------------------------------------
   @Suppress("DEPRECATION")
   private fun setWifi(on: Boolean) {
      app.getSystemService(WifiManager::class.java).isWifiEnabled = on
   }

   // --------------------------------------------------------------------
   // This phone's Bluetooth adapter.
   // --------------------------------------------------------------------
   private fun adapter(): BluetoothAdapter =
      app.getSystemService(BluetoothManager::class.java).adapter

   // --------------------------------------------------------------------
   // The permission a BLE scan needs on this Android version.
   // --------------------------------------------------------------------
   private fun blePermission(): String =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
         Manifest.permission.BLUETOOTH_SCAN
      } else {
         Manifest.permission.ACCESS_FINE_LOCATION
      }

   // --------------------------------------------------------------------
   // The reason a blocked readiness carries; fails if it was ready.
   // --------------------------------------------------------------------
   private fun blocked(readiness: Readiness<*>): RadioPart {
      assertTrue("expected Blocked", readiness is Readiness.Blocked)
      return (readiness as Readiness.Blocked).part
   }

   // --------------------------------------------------------------------
   // Android 13: Wi-Fi needs NEARBY_WIFI_DEVICES, not location, and
   // works with the location switch off.
   // --------------------------------------------------------------------
   @Test
   @Config(sdk = [33])
   fun wifiOnAndroid13NeedsNearbyDevicesOnly() {
      shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
      val denied = blocked(RadioReadiness.wifi(app))
      assertEquals("skipped, permission denied", denied.detail)
      shadowOf(app).grantPermissions(Manifest.permission.NEARBY_WIFI_DEVICES)
      shadowOf(location).setLocationEnabled(false)
      assertTrue(RadioReadiness.wifi(app) is Readiness.Ready)
   }

   // --------------------------------------------------------------------
   // Android 11: fine location granted but the switch off is SKIPPED.
   // --------------------------------------------------------------------
   @Test
   @Config(sdk = [30])
   fun wifiOnAndroid11NeedsTheLocationSwitch() {
      shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
      shadowOf(location).setLocationEnabled(false)
      val part = blocked(RadioReadiness.wifi(app))
      assertEquals(CheckStatus.SKIPPED, part.status)
      assertEquals("skipped, location is off", part.detail)
   }

   // --------------------------------------------------------------------
   // "Approximate" location only: the reason asks for precise location.
   // --------------------------------------------------------------------
   @Test
   @Config(sdk = [30])
   fun coarseOnlyAsksForPreciseLocation() {
      shadowOf(app)
         .grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
      val part = blocked(RadioReadiness.wifi(app))
      assertEquals(CheckStatus.SKIPPED, part.status)
      assertEquals("skipped, precise location needed", part.detail)
   }

   // --------------------------------------------------------------------
   // No BLE hardware: UNAVAILABLE, not something the user can fix.
   // --------------------------------------------------------------------
   @Test
   fun noBluetoothLeIsUnavailable() {
      shadowOf(app.packageManager)
         .setSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE, false)
      val part = blocked(RadioReadiness.bluetooth(app))
      assertEquals(CheckStatus.UNAVAILABLE, part.status)
   }

   // --------------------------------------------------------------------
   // BLE permission missing, then Bluetooth off, then ready.
   // --------------------------------------------------------------------
   @Test
   fun bluetoothReportsPermissionThenSwitch() {
      val denied = blocked(RadioReadiness.bluetooth(app))
      assertEquals("skipped, permission denied", denied.detail)
      shadowOf(app).grantPermissions(blePermission())
      shadowOf(adapter()).setEnabled(false)
      val off = blocked(RadioReadiness.bluetooth(app))
      assertEquals(CheckStatus.SKIPPED, off.status)
      assertEquals("skipped, Bluetooth off", off.detail)
      shadowOf(adapter()).setEnabled(true)
      assertTrue(RadioReadiness.bluetooth(app) is Readiness.Ready)
   }
}
// ===== end RadioReadinessTest =====
