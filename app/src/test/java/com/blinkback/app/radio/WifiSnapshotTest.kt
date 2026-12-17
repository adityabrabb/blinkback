// =======================================================================
// WifiSnapshotTest.kt
// The Wi-Fi half on a simulated phone (Robolectric), on Android 11 and
// 13: a missing permission or a switched-off radio is reported, never a
// crash; a throttled or slow scan falls back to cached results and says
// so; and the scan receiver is always unregistered.
// =======================================================================
package com.blinkback.app.radio

import android.Manifest
import android.app.Application
import android.content.Intent
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.radio.RadioConstants.MICROS_PER_MILLI
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, advanceUntilIdle
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 33])
class WifiSnapshotTest {

   private val app: Application = RuntimeEnvironment.getApplication()
   private val wifi = app.getSystemService(WifiManager::class.java)
   private val sigs = CameraSignatures(ouis = OuiTable(emptyMap()))

   // --------------------------------------------------------------------
   // Default phone: permission granted, location and Wi-Fi on. Below
   // Android 13 androidx registers a private receiver behind the app's
   // own signature permission, which a real phone grants at install.
   // --------------------------------------------------------------------
   @Before
   fun readyPhone() {
      shadowOf(app).grantPermissions(
         wifiPermission(),
         "${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
      )
      shadowOf(app.getSystemService(LocationManager::class.java))
         .setLocationEnabled(true)
      setWifi(true)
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
   // The permission this Android version needs for scan results.
   // --------------------------------------------------------------------
   private fun wifiPermission(): String =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
         Manifest.permission.NEARBY_WIFI_DEVICES
      } else {
         Manifest.permission.ACCESS_FINE_LOCATION
      }

   // --------------------------------------------------------------------
   // A just-heard V380 setup hotspot.
   // --------------------------------------------------------------------
   @Suppress("DEPRECATION") // SSID field deprecated on 33, still used
   private fun v380Hotspot(): ScanResult = ScanResult().apply {
      SSID = "MV28604495"
      BSSID = "00:11:22:33:44:55"
      level = -50
      timestamp = SystemClock.elapsedRealtime() * MICROS_PER_MILLI
   }

   // --------------------------------------------------------------------
   // True when no Wi-Fi scan receiver is left registered.
   // --------------------------------------------------------------------
   private fun noScanReceiverLeft(): Boolean =
      shadowOf(app).registeredReceivers.none {
         it.intentFilter.hasAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
      }

   // --------------------------------------------------------------------
   // Side effect: lets queued broadcasts and coroutines run to the end.
   // --------------------------------------------------------------------
   private fun TestScope.settle() {
      shadowOf(Looper.getMainLooper()).idle()
      advanceUntilIdle()
   }

   // --------------------------------------------------------------------
   // No scan permission: a SKIPPED part with the reason, no exception.
   // --------------------------------------------------------------------
   @Test
   fun missingPermissionIsSkippedNotACrash() = runTest {
      shadowOf(app).denyPermissions(wifiPermission())
      val part = WifiSnapshot(app, sigs).take()
      assertEquals(CheckStatus.SKIPPED, part.status)
      assertEquals("skipped, permission denied", part.detail)
   }

   // --------------------------------------------------------------------
   // Wi-Fi switched off: SKIPPED, telling the user what to turn on.
   // --------------------------------------------------------------------
   @Test
   fun wifiOffIsSkipped() = runTest {
      setWifi(false)
      val part = WifiSnapshot(app, sigs).take()
      assertEquals(CheckStatus.SKIPPED, part.status)
      assertEquals("skipped, Wi-Fi off", part.detail)
   }

   // --------------------------------------------------------------------
   // Android refuses the scan: cached results are used and labelled.
   // --------------------------------------------------------------------
   @Test
   fun throttledScanUsesCachedResults() = runTest {
      shadowOf(wifi).setStartScanSucceeds(false)
      shadowOf(wifi).setScanResults(listOf(v380Hotspot()))
      val part = WifiSnapshot(app, sigs).take()
      assertEquals(CheckStatus.RAN, part.status)
      assertTrue(part.detail, part.detail.startsWith("cached results"))
      assertEquals(1, part.hits.size)
      assertTrue(noScanReceiverLeft())
   }

   // --------------------------------------------------------------------
   // No "scan finished" broadcast: gives up after the timeout.
   // --------------------------------------------------------------------
   @Test
   fun scanThatNeverFinishesTimesOut() = runTest {
      shadowOf(wifi).setStartScanSucceeds(true)
      shadowOf(wifi).setScanResults(emptyList())
      val part = async { WifiSnapshot(app, sigs).take() }
      settle()
      assertEquals(CheckStatus.RAN, part.await().status)
      assertTrue(part.await().detail.contains("timed out"))
      assertTrue(noScanReceiverLeft())
   }

   // --------------------------------------------------------------------
   // The scan finishes with new results: reported as fresh, matched.
   // --------------------------------------------------------------------
   @Test
   fun freshScanIsReportedAndMatched() = runTest {
      shadowOf(wifi).setStartScanSucceeds(true)
      shadowOf(wifi).setScanResults(emptyList())
      val part = async { WifiSnapshot(app, sigs).take() }
      runCurrent()
      shadowOf(wifi).setScanResults(listOf(v380Hotspot()))
      app.sendBroadcast(
         Intent(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            .putExtra(WifiManager.EXTRA_RESULTS_UPDATED, true),
      )
      settle()
      assertTrue(part.await().detail.startsWith("fresh scan"))
      assertEquals("MV28604495", part.await().hits.single().name)
      assertTrue(noScanReceiverLeft())
   }
}
// ===== end WifiSnapshotTest =====
