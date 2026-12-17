// =======================================================================
// KeystoreSigner.kt
// Signs the manifest with a fresh keystore key and exports its
// certificates, so a verifier can check offline that nothing has
// changed and, when the phone can attest, where the key lived.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.KEYSTORE_PROVIDER
import com.blinkback.app.evidence.EvidenceConstants.KEY_ALIAS
import com.blinkback.app.evidence.EvidenceConstants.SIGNATURE_ALGORITHM
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.PrivateKey
import java.security.ProviderException
import java.security.Signature
import java.util.Base64

// -----------------------------------------------------------------------
// Signer backed by AndroidKeyStore. Never throws: every failure becomes
// SignOutcome.Failed with a reason the result screen can show.
// -----------------------------------------------------------------------
class KeystoreSigner : Signer {

   // --------------------------------------------------------------------
   // Side effect: makes a fresh key bound to the challenge, then signs.
   // Make, read, sign and export all run under one process-wide lock:
   // every pack reuses KEY_ALIAS, so two overlapping saves would
   // otherwise sign one manifest with the other pack's key. Slow
   // (StrongBox key generation can take a second or more), so call it
   // off the main thread.
   // --------------------------------------------------------------------
   override fun sign(data: ByteArray, challenge: ByteArray): SignOutcome =
      synchronized(KEY_LOCK) { signLocked(data, challenge) }

   // --------------------------------------------------------------------
   // The signing steps; caller holds KEY_LOCK.
   // --------------------------------------------------------------------
   private fun signLocked(data: ByteArray, challenge: ByteArray): SignOutcome {
      val fresh = KeystoreKeyMaker.makeFreshKey(challenge)
         ?: return SignOutcome.Failed("this phone could not make a key")
      return try {
         val store = loadStore()
         val key = store.getKey(KEY_ALIAS, null) as? PrivateKey
            ?: return SignOutcome.Failed("the new key could not be read")
         val pem = chainPem(store)
         SignOutcome.Signed(
            signatureB64 = signB64(key, data),
            chainPem = if (fresh.attested) pem else "",
            keyHome = KeystoreKeyHome.of(key),
            keyCertPem = if (fresh.attested) "" else pem,
         )
      } catch (e: GeneralSecurityException) {
         SignOutcome.Failed("signing failed: ${e.javaClass.simpleName}")
      } catch (e: ProviderException) {
         SignOutcome.Failed("signing failed: ${e.javaClass.simpleName}")
      } catch (e: IOException) {
         SignOutcome.Failed("keystore unreadable: ${e.javaClass.simpleName}")
      }
   }

   // --------------------------------------------------------------------
   // Opens the Android keystore (no password; access is per app).
   // --------------------------------------------------------------------
   private fun loadStore(): KeyStore =
      KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }

   // --------------------------------------------------------------------
   // SHA256withECDSA signature of the data, base64.
   // --------------------------------------------------------------------
   private fun signB64(key: PrivateKey, data: ByteArray): String {
      val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
      signature.initSign(key)
      signature.update(data)
      return Base64.getEncoder().encodeToString(signature.sign())
   }

   // --------------------------------------------------------------------
   // The key's certificate chain as PEM, leaf first; empty when the
   // keystore gives none. Without attestation this is one self-signed
   // certificate that only carries the public key.
   // --------------------------------------------------------------------
   private fun chainPem(store: KeyStore): String {
      val chain = store.getCertificateChain(KEY_ALIAS) ?: return ""
      return PemText.certificates(chain.map { it.encoded })
   }

   // --------------------------------------------------------------------
   // One lock for the whole process: the factory makes a new signer per
   // store, so an instance lock would not stop two saves overlapping.
   // --------------------------------------------------------------------
   private companion object {
      val KEY_LOCK = Any()
   }
}
// ===== end KeystoreSigner =====
