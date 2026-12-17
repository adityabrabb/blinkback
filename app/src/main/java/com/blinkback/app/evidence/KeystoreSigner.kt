// =======================================================================
// KeystoreSigner.kt
// Signs the manifest with the hardware-backed evidence key and exports
// its attestation chain, so a verifier can check offline that the key
// lived in this phone's secure hardware and that nothing has changed.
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
   // Slow (StrongBox key generation can take a second or more), so call
   // it off the main thread.
   // --------------------------------------------------------------------
   override fun sign(data: ByteArray, challenge: ByteArray): SignOutcome {
      val keyHome = KeystoreKeyMaker.makeFreshKey(challenge)
         ?: return SignOutcome.Failed("this phone could not make a key")
      return try {
         val store = loadStore()
         val key = store.getKey(KEY_ALIAS, null) as? PrivateKey
            ?: return SignOutcome.Failed("the new key could not be read")
         SignOutcome.Signed(signB64(key, data), chainPem(store), keyHome)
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
   // keystore gives no chain (some phones cannot attest).
   // --------------------------------------------------------------------
   private fun chainPem(store: KeyStore): String {
      val chain = store.getCertificateChain(KEY_ALIAS) ?: return ""
      return PemText.certificates(chain.map { it.encoded })
   }
}
// ===== end KeystoreSigner =====
