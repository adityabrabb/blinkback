// =======================================================================
// Signer.kt
// The signing seam. The phone uses a keystore key; tests use a
// software key. Both answer with a SignOutcome instead of throwing, so
// a phone without a working keystore still saves the evidence, unsigned.
// =======================================================================
package com.blinkback.app.evidence

// -----------------------------------------------------------------------
// Result of one signing attempt.
//   Signed   signatureB64  ECDSA signature over the data, base64
//            chainPem      attestation chain proving where the key
//                          lives, PEM; empty if the phone gave none
//            keyHome       plain words for where the keystore says the
//                          key is kept
//            keyCertPem    self-signed certificate holding the public
//                          key, PEM, when there is no attestation chain;
//                          empty otherwise (the chain's leaf holds it)
//   Failed   reason        plain words for why nothing was signed
// -----------------------------------------------------------------------
sealed interface SignOutcome {
   data class Signed(
      val signatureB64: String,
      val chainPem: String,
      val keyHome: String,
      val keyCertPem: String = "",
   ) : SignOutcome

   data class Failed(val reason: String) : SignOutcome
}

// -----------------------------------------------------------------------
// Signs one blob of bytes (the manifest).
//   data        the exact bytes to sign
//   challenge   bytes to bind into the key's attestation certificate,
//               so the certificate itself names this pack; signers that
//               cannot attest ignore it
// -----------------------------------------------------------------------
fun interface Signer {
   fun sign(data: ByteArray, challenge: ByteArray): SignOutcome
}
// ===== end Signer =====
