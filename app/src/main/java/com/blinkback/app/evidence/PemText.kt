// =======================================================================
// PemText.kt
// Turns DER certificates into PEM text, the form any verifier tool
// (openssl, a police forensic lab) reads directly.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.PEM_BEGIN_CERT
import com.blinkback.app.evidence.EvidenceConstants.PEM_END_CERT
import com.blinkback.app.evidence.EvidenceConstants.PEM_LINE_CHARS
import java.util.Base64

// -----------------------------------------------------------------------
// Pure PEM encoding of a certificate chain.
// -----------------------------------------------------------------------
object PemText {

   // --------------------------------------------------------------------
   // Each certificate as its own PEM block, leaf first, as the keystore
   // returns them. Empty certificates are skipped; no input, no text.
   // --------------------------------------------------------------------
   fun certificates(chain: List<ByteArray>): String =
      chain.filter { it.isNotEmpty() }.joinToString("") { block(it) }

   // --------------------------------------------------------------------
   // One BEGIN/END block with the base64 body wrapped at 64 characters.
   // --------------------------------------------------------------------
   private fun block(der: ByteArray): String {
      val body = Base64.getEncoder().encodeToString(der)
      val lines = body.chunked(PEM_LINE_CHARS).joinToString("\n")
      return "$PEM_BEGIN_CERT\n$lines\n$PEM_END_CERT\n"
   }
}
// ===== end PemText =====
