// =======================================================================
// RadioScannerFactory.kt
// Builds the real RadioScanner for the phone. Android wrapper.
// =======================================================================
package com.blinkback.app.radio

import android.content.Context
import com.blinkback.app.core.RadioScanner

// -----------------------------------------------------------------------
// Wires WifiSnapshot and BleScan into a RadioScannerImpl. The signature
// table (about 700 vendor prefixes) loads on the first snapshot, on the
// IO thread, not while the screen is starting.
// -----------------------------------------------------------------------
object RadioScannerFactory {

   // --------------------------------------------------------------------
   // A scanner that reads this phone's Wi-Fi and Bluetooth radios.
   // Keeps only the application context.
   // --------------------------------------------------------------------
   fun create(context: Context): RadioScanner {
      val app = context.applicationContext
      val signatures = lazy { CameraSignatures() }
      return RadioScannerImpl(
         wifi = { WifiSnapshot(app, signatures.value).take() },
         bluetooth = { BleScan(app, signatures.value).take() },
      )
   }
}
// ===== end RadioScannerFactory =====
