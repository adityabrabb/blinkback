// =======================================================================
// SoftwareSigner.kt
// A JVM-only Signer with an in-memory EC P-256 key, so signing and
// verifying can be tested without AndroidKeyStore. Test code only: a
// software key proves nothing about the phone, so it never ships.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.EC_CURVE
import com.blinkback.app.evidence.EvidenceConstants.KEY_HOME_SOFTWARE
import com.blinkback.app.evidence.EvidenceConstants.SIGNATURE_ALGORITHM
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

// -----------------------------------------------------------------------
// Same algorithm as KeystoreSigner; no certificate chain to export.
// -----------------------------------------------------------------------
class SoftwareSigner : Signer {
   private val keys: KeyPair = KeyPairGenerator.getInstance("EC").run {
      initialize(ECGenParameterSpec(EC_CURVE))
      generateKeyPair()
   }

   // --------------------------------------------------------------------
   // The public half, for tests to verify signatures with.
   // --------------------------------------------------------------------
   val publicKey: PublicKey get() = keys.public

   // --------------------------------------------------------------------
   // SHA256withECDSA over the data; the challenge has nothing to bind
   // to without attestation, so it is ignored.
   // --------------------------------------------------------------------
   override fun sign(data: ByteArray, challenge: ByteArray): SignOutcome {
      val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
      signature.initSign(keys.private)
      signature.update(data)
      val b64 = Base64.getEncoder().encodeToString(signature.sign())
      return SignOutcome.Signed(b64, "", KEY_HOME_SOFTWARE)
   }

   // --------------------------------------------------------------------
   // True when signatureB64 is this key's signature over data.
   // --------------------------------------------------------------------
   fun verify(data: ByteArray, signatureB64: String): Boolean {
      val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
      signature.initVerify(keys.public)
      signature.update(data)
      return signature.verify(Base64.getDecoder().decode(signatureB64))
   }
}
// ===== end SoftwareSigner =====
