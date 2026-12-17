// =======================================================================
// KeystoreKeyHome.kt
// Asks AndroidKeyStore where a key really lives (StrongBox, TEE, or
// software) so the result note never claims more than the phone
// reports.
// =======================================================================
package com.blinkback.app.evidence

import android.os.Build
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import com.blinkback.app.evidence.EvidenceConstants.KEYSTORE_PROVIDER
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_SECURE
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_SOFTWARE_STORE
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_STRONGBOX
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_TEE
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_UNKNOWN
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.ProviderException

// -----------------------------------------------------------------------
// Thin Android wrapper over KeyInfo.
// -----------------------------------------------------------------------
internal object KeystoreKeyHome {

   // --------------------------------------------------------------------
   // Plain words for where the key is kept, as the keystore reports it;
   // KEY_HOME_UNKNOWN when the keystore will not say.
   // --------------------------------------------------------------------
   fun of(key: PrivateKey): String {
      val info = keyInfo(key) ?: return KEY_HOME_UNKNOWN
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
         bySecurityLevel(info.securityLevel)
      } else {
         byOldFlag(info)
      }
   }

   // --------------------------------------------------------------------
   // KeyInfo for a keystore key, or null if it cannot be read.
   // --------------------------------------------------------------------
   private fun keyInfo(key: PrivateKey): KeyInfo? =
      try {
         KeyFactory.getInstance(key.algorithm, KEYSTORE_PROVIDER)
            .getKeySpec(key, KeyInfo::class.java)
      } catch (e: GeneralSecurityException) {
         null
      } catch (e: ProviderException) {
         null
      }

   // --------------------------------------------------------------------
   // API 31+: the exact security level.
   // --------------------------------------------------------------------
   private fun bySecurityLevel(level: Int): String = when (level) {
      KeyProperties.SECURITY_LEVEL_STRONGBOX -> KEY_HOME_STRONGBOX
      KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> KEY_HOME_TEE
      KeyProperties.SECURITY_LEVEL_UNKNOWN_SECURE -> KEY_HOME_SECURE
      KeyProperties.SECURITY_LEVEL_SOFTWARE -> KEY_HOME_SOFTWARE_STORE
      else -> KEY_HOME_UNKNOWN
   }

   // --------------------------------------------------------------------
   // API 29-30: only "inside secure hardware or not" is reported, so
   // StrongBox and TEE cannot be told apart.
   // --------------------------------------------------------------------
   @Suppress("DEPRECATION")
   private fun byOldFlag(info: KeyInfo): String =
      if (info.isInsideSecureHardware) KEY_HOME_SECURE
      else KEY_HOME_SOFTWARE_STORE
}
// ===== end KeystoreKeyHome =====
