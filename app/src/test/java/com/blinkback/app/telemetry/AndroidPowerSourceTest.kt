// =======================================================================
// AndroidPowerSourceTest.kt
// The Android power wrapper on a simulated phone (Robolectric): reads
// the sticky battery broadcast when there is one, reports null when
// there is not, and never throws for thermal status.
// =======================================================================
package com.blinkback.app.telemetry

import android.content.Intent
import android.os.BatteryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 33])
class AndroidPowerSourceTest {

   // --------------------------------------------------------------------
   // Battery level, scale and temperature come from the sticky intent.
   // --------------------------------------------------------------------
   @Test
   @Suppress("DEPRECATION") // sendStickyBroadcast: only way to fake it
   fun readsStickyBattery() {
      val app = RuntimeEnvironment.getApplication()
      val battery = Intent(Intent.ACTION_BATTERY_CHANGED)
         .putExtra(BatteryManager.EXTRA_LEVEL, 42)
         .putExtra(BatteryManager.EXTRA_SCALE, 100)
         .putExtra(BatteryManager.EXTRA_TEMPERATURE, 368)
      app.sendStickyBroadcast(battery)
      val r = AndroidPowerSource(app).read()
      assertEquals(42, r.batteryPct)
      assertEquals(36.8f, r.tempC!!, 1e-4f)
      assertNotNull(r.thermal)
   }

   // --------------------------------------------------------------------
   // No battery broadcast yet: unknown values, not zeros.
   // --------------------------------------------------------------------
   @Test
   fun noBroadcastGivesNulls() {
      val r = AndroidPowerSource(RuntimeEnvironment.getApplication()).read()
      assertEquals(null, r.batteryPct)
      assertEquals(null, r.tempC)
   }
}
// ===== end AndroidPowerSourceTest =====
