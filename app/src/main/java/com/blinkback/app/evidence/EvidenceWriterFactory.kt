// =======================================================================
// EvidenceWriterFactory.kt
// Thin Android wrapper: builds the phone's EvidenceStore from a Context
// (folder, hardware signer, app version, phone clock and time zone).
// =======================================================================
package com.blinkback.app.evidence

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.blinkback.app.evidence.EvidenceConstants.EVIDENCE_DIR
import com.blinkback.app.evidence.EvidenceConstants.NO_PACKAGE_FLAGS
import com.blinkback.app.evidence.EvidenceConstants.UNKNOWN_VERSION
import java.io.File
import java.time.ZoneId

// -----------------------------------------------------------------------
// The one place that touches Context for evidence.
// -----------------------------------------------------------------------
object EvidenceWriterFactory {

   // --------------------------------------------------------------------
   // The store the sweep controller uses. Files go under
   // filesDir/evidence, the only folder res/xml/file_paths.xml shares.
   // --------------------------------------------------------------------
   fun create(context: Context): EvidenceStore = EvidenceStore(
      root = File(context.filesDir, EVIDENCE_DIR),
      signer = KeystoreSigner(),
      appVersion = appVersion(context),
      clock = System::currentTimeMillis,
      zone = ZoneId.systemDefault(),
   )

   // --------------------------------------------------------------------
   // versionName from the package, or "unknown" if it cannot be read;
   // a missing version must not stop evidence being saved.
   // --------------------------------------------------------------------
   private fun appVersion(context: Context): String =
      try {
         val pm = context.packageManager
         val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
         val info = if (modern) {
            val flags = PackageManager.PackageInfoFlags.of(
               NO_PACKAGE_FLAGS.toLong(),
            )
            pm.getPackageInfo(context.packageName, flags)
         } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, NO_PACKAGE_FLAGS)
         }
         info.versionName ?: UNKNOWN_VERSION
      } catch (e: PackageManager.NameNotFoundException) {
         UNKNOWN_VERSION
      }
}
// ===== end EvidenceWriterFactory =====
