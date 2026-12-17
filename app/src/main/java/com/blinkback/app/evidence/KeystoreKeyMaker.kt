// =======================================================================
// KeystoreKeyMaker.kt
// Makes the EC P-256 evidence key inside AndroidKeyStore: StrongBox
// first, then the TEE, then the TEE without attestation. A fresh key is
// made for every pack so its attestation certificate can carry that
// pack's manifest hash as the challenge (Android key attestation:
// developer.android.com/privacy-and-security/security-key-attestation).
// =======================================================================
package com.blinkback.app.evidence

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.blinkback.app.evidence.EvidenceConstants.EC_CURVE
import com.blinkback.app.evidence.EvidenceConstants.KEYSTORE_PROVIDER
import com.blinkback.app.evidence.EvidenceConstants.KEY_ALIAS
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_STRONGBOX
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_TEE
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_TEE_NO_ATTEST
import java.security.GeneralSecurityException
import java.security.KeyPairGenerator
import java.security.ProviderException
import java.security.spec.ECGenParameterSpec

// -----------------------------------------------------------------------
// One way to try making the key.
//   strongBox   ask for the separate secure chip
//   challenge   attestation challenge, or null to skip attestation
//   keyHome     plain words for where this attempt puts the key
// -----------------------------------------------------------------------
private class KeyAttempt(
   val strongBox: Boolean,
   val challenge: ByteArray?,
   val keyHome: String,
)

// -----------------------------------------------------------------------
// Thin Android wrapper: all keystore calls for key creation live here.
// -----------------------------------------------------------------------
internal object KeystoreKeyMaker {

   // --------------------------------------------------------------------
   // Side effect: replaces the key under KEY_ALIAS with a new one.
   // Returns where it was made, or null if every attempt failed.
   // Older packs stay verifiable because each one keeps its own
   // certificate chain, which holds the public key.
   // --------------------------------------------------------------------
   fun makeFreshKey(challenge: ByteArray): String? {
      val attempts = listOf(
         KeyAttempt(true, challenge, KEY_HOME_STRONGBOX),
         KeyAttempt(false, challenge, KEY_HOME_TEE),
         KeyAttempt(false, null, KEY_HOME_TEE_NO_ATTEST),
      )
      return attempts.firstOrNull { tryMake(it) }?.keyHome
   }

   // --------------------------------------------------------------------
   // One attempt. StrongBoxUnavailableException is a ProviderException,
   // and phones that cannot attest also throw ProviderException, so
   // both just move on to the next attempt.
   // --------------------------------------------------------------------
   private fun tryMake(attempt: KeyAttempt): Boolean =
      try {
         val generator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC, KEYSTORE_PROVIDER,
         )
         generator.initialize(spec(attempt))
         generator.generateKeyPair()
         true
      } catch (e: ProviderException) {
         false
      } catch (e: GeneralSecurityException) {
         false
      }

   // --------------------------------------------------------------------
   // Key rules: sign and verify only, SHA-256 digest, P-256 curve.
   // --------------------------------------------------------------------
   private fun spec(attempt: KeyAttempt): KeyGenParameterSpec {
      val purposes =
         KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
      val builder = KeyGenParameterSpec.Builder(KEY_ALIAS, purposes)
         .setAlgorithmParameterSpec(ECGenParameterSpec(EC_CURVE))
         .setDigests(KeyProperties.DIGEST_SHA256)
         .setIsStrongBoxBacked(attempt.strongBox)
      attempt.challenge?.let { builder.setAttestationChallenge(it) }
      return builder.build()
   }
}
// ===== end KeystoreKeyMaker =====
