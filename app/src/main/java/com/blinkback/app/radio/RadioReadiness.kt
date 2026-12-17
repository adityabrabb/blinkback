// =======================================================================
// RadioReadiness.kt
// Checks, before any scan, that the permission and switches each radio
// scan needs are in place. A blocked scan becomes a SKIPPED or
// UNAVAILABLE RadioPart with the reason, never a crash. Android wrapper.
// =======================================================================
package com.blinkback.app.radio

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat

// -----------------------------------------------------------------------
// Either the radio to scan with, or the part to report instead.
// -----------------------------------------------------------------------
sealed interface Readiness<out T> {
   data class Ready<T>(val radio: T) : Readiness<T>
   data class Blocked(val part: RadioPart) : Readiness<Nothing>
}

// -----------------------------------------------------------------------
// Read-only checks; nothing here asks for a permission or turns a radio
// on. Asking is the screen's job, after it explains why.
// -----------------------------------------------------------------------
object RadioReadiness {

   // --------------------------------------------------------------------
   // The Wi-Fi manager, or a part saying why Wi-Fi scanning can't run.
   // Android 13+ needs NEARBY_WIFI_DEVICES; Android 12 and lower need
   // fine location and the location switch on to return scan results.
   // --------------------------------------------------------------------
   fun wifi(context: Context): Readiness<WifiManager> {
      val wifi = context.getSystemService(WifiManager::class.java)
         ?: return Readiness.Blocked(
            RadioPart.unavailable("no Wi-Fi on this phone"),
         )
      val permission =
         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.NEARBY_WIFI_DEVICES
         } else {
            Manifest.permission.ACCESS_FINE_LOCATION
         }
      val stop = when {
         !granted(context, permission) -> wifiDenied(context)
         needsLocationSwitch() && !locationOn(context) ->
            RadioPart.skipped("skipped, location is off")
         !wifi.isWifiEnabled -> RadioPart.skipped("skipped, Wi-Fi off")
         else -> null
      }
      return stop?.let { Readiness.Blocked(it) } ?: Readiness.Ready(wifi)
   }

   // --------------------------------------------------------------------
   // The Bluetooth adapter, or a part saying why a BLE scan can't run.
   // Android 12+ needs BLUETOOTH_SCAN; Android 10-11 need fine location
   // and the location switch on.
   // --------------------------------------------------------------------
   fun bluetooth(context: Context): Readiness<BluetoothAdapter> {
      val hasLe = context.packageManager
         .hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
      val adapter = context.getSystemService(BluetoothManager::class.java)
         ?.adapter
      if (!hasLe || adapter == null) {
         return Readiness.Blocked(
            RadioPart.unavailable("no Bluetooth LE on this phone"),
         )
      }
      val legacy = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
      val permission =
         if (legacy) Manifest.permission.ACCESS_FINE_LOCATION
         else Manifest.permission.BLUETOOTH_SCAN
      val stop = when {
         !granted(context, permission) ->
            RadioPart.skipped("skipped, permission denied")
         legacy && !locationOn(context) ->
            RadioPart.skipped("skipped, location is off")
         !adapter.isEnabled -> RadioPart.skipped("skipped, Bluetooth off")
         else -> null
      }
      return stop?.let { Readiness.Blocked(it) }
         ?: Readiness.Ready(adapter)
   }

   // --------------------------------------------------------------------
   // Why Wi-Fi was refused. On Android 12 the dialog offers
   // "Approximate", which grants only coarse location; scan results
   // need precise, so the reason names the setting that fixes it.
   // --------------------------------------------------------------------
   private fun wifiDenied(context: Context): RadioPart {
      val coarseOnly = needsLocationSwitch() &&
         granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
      return if (coarseOnly) {
         RadioPart.skipped("skipped, precise location needed")
      } else {
         RadioPart.skipped("skipped, permission denied")
      }
   }

   // --------------------------------------------------------------------
   // True when this runtime permission has been granted.
   // --------------------------------------------------------------------
   private fun granted(context: Context, permission: String): Boolean =
      ContextCompat.checkSelfPermission(context, permission) ==
         PackageManager.PERMISSION_GRANTED

   // --------------------------------------------------------------------
   // Android 12 and lower hide Wi-Fi scan results when location is off.
   // --------------------------------------------------------------------
   private fun needsLocationSwitch(): Boolean =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU

   // --------------------------------------------------------------------
   // True when the phone's location switch is on (false if unknown).
   // --------------------------------------------------------------------
   private fun locationOn(context: Context): Boolean =
      context.getSystemService(LocationManager::class.java)
         ?.isLocationEnabled ?: false
}
// ===== end RadioReadiness =====
