// =======================================================================
// KeystoreKeyMaker.kt
// Makes the EC P-256 evidence key inside AndroidKeyStore: StrongBox
// first, then the default keystore, then the default keystore without
// attestation. A fresh key is made for every pack so its attestation
// certificate can carry that pack's manifest hash as the challenge
// (Android key attestation:
// developer.android.com/privacy-and-security/security-key-attestation).
// Where the key really ended up is read back by KeystoreKeyHome, not
// guessed from which attempt worked.
// =======================================================================
package com.blinkback.app.evidence

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.blinkback.app.evidence.EvidenceConstants.EC_CURVE
import com.blinkback.app.evidence.EvidenceConstants.KEYSTORE_PROVIDER
import com.blinkback.app.evidence.EvidenceConstants.KEY_ALIAS
import java.security.GeneralSecurityException
import java.security.KeyPairGenerator
import java.security.ProviderException
import java.security.spec.ECGenParameterSpec

// -----------------------------------------------------------------------
// One way to try making the key.
//   strongBox   ask for the separate secure chip
//   challenge   attestation challenge, or null to skip attestation
// -----------------------------------------------------------------------
private class KeyAttempt(
   val strongBox: Boolean,
   val challenge: ByteArray?,
)

// -----------------------------------------------------------------------
// The key that was made.
//   attested   true when the keystore was asked to attest it, so its
//              certificate chain is an attestation chain; false when
//              the chain is only a self-signed certificate
// -----------------------------------------------------------------------
internal class FreshKey(val attested: Boolean)

// -----------------------------------------------------------------------
// Thin Android wrapper: all keystore calls for key creation live here.
// Callers must hold KeystoreSigner's lock, because every attempt
// replaces the one shared alias.
// -----------------------------------------------------------------------
internal object KeystoreKeyMaker {

   // --------------------------------------------------------------------
   // Side effect: replaces the key under KEY_ALIAS with a new one.
   // Returns how it was made, or null if every attempt failed.
   // Older packs stay verifiable because each one keeps its own
   // certificate, which holds the public key.
   // --------------------------------------------------------------------
   fun makeFreshKey(challenge: ByteArray): FreshKey? {
      val attempts = listOf(
         KeyAttempt(true, challenge),
         KeyAttempt(false, challenge),
         KeyAttempt(false, null),
      )
      val made = attempts.firstOrNull { tryMake(it) } ?: return null
      return FreshKey(attested = made.challenge != null)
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
