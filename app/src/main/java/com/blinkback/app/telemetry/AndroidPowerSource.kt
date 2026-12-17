// =======================================================================
// AndroidPowerSource.kt
// Android wrapper that reads battery and heat. Battery percent and
// temperature come from the sticky ACTION_BATTERY_CHANGED broadcast
// (no receiver is kept registered, so nothing runs between reads);
// thermal status comes from PowerManager. Parsing is in PowerParsing.
// =======================================================================
package com.blinkback.app.telemetry

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.blinkback.app.telemetry.TelemetryConstants.MISSING

// -----------------------------------------------------------------------
// The real phone's power readings. Holds the application context only.
// -----------------------------------------------------------------------
class AndroidPowerSource(context: Context) : PowerSource {
   private val app = context.applicationContext

   // --------------------------------------------------------------------
   // One reading. Never throws: anything the phone refuses comes back
   // as null or UNKNOWN.
   // --------------------------------------------------------------------
   override fun read(): PowerReading {
      val battery = batteryIntent()
      return PowerReading(
         batteryPct = battery?.let {
            PowerParsing.batteryPercent(
               it.getIntExtra(BatteryManager.EXTRA_LEVEL, MISSING),
               it.getIntExtra(BatteryManager.EXTRA_SCALE, MISSING),
            )
         },
         tempC = battery?.let {
            PowerParsing.temperatureC(
               it.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, MISSING),
            )
         },
         thermal = thermal(),
      )
   }

   // --------------------------------------------------------------------
   // The last battery broadcast. A null receiver only returns the
   // sticky intent and registers nothing.
   // --------------------------------------------------------------------
   private fun batteryIntent(): Intent? = try {
      app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
   } catch (e: RuntimeException) {
      null
   }

   // --------------------------------------------------------------------
   // The system thermal status (API 29+, which is minSdk).
   // --------------------------------------------------------------------
   private fun thermal(): ThermalLevel = try {
      val pm = app.getSystemService(PowerManager::class.java)
      if (pm == null) ThermalLevel.UNKNOWN
      else ThermalLevel.fromCode(pm.currentThermalStatus)
   } catch (e: RuntimeException) {
      ThermalLevel.UNKNOWN
   }
}
// ===== end AndroidPowerSource =====
