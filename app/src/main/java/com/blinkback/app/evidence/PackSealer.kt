// =======================================================================
// PackSealer.kt
// Signs a written manifest and saves the signature and certificate
// chain beside it. A signing failure keeps the pack (the hashes alone
// still show later edits) and says plainly that it is unsigned.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.EvidenceItem
import com.blinkback.app.core.EvidencePack
import com.blinkback.app.evidence.EvidenceConstants.ATTESTATION_FILE
import com.blinkback.app.evidence.EvidenceConstants.SIGNATURE_FILE

// -----------------------------------------------------------------------
// Finishes one pack with the given signer.
// -----------------------------------------------------------------------
class PackSealer(private val signer: Signer) {

   // --------------------------------------------------------------------
   // Side effect: writes manifest.sig and attestation.pem when signing
   // works. The challenge is the manifest's SHA-256 hex in ASCII, so the
   // attestation certificate itself names this exact manifest.
   //   folderName      pack folder
   //   items           every listed file, manifest included
   //   manifestBytes   the exact manifest bytes on disk
   //   manifestHash    their SHA-256 hex
   // --------------------------------------------------------------------
   fun seal(
      out: FolderWriter,
      folderName: String,
      items: List<EvidenceItem>,
      manifestBytes: ByteArray,
      manifestHash: String,
   ): StoreResult.Saved {
      val challenge = manifestHash.toByteArray(Charsets.US_ASCII)
      return when (val outcome = signer.sign(manifestBytes, challenge)) {
         is SignOutcome.Signed -> signed(out, folderName, items, outcome)
         is SignOutcome.Failed -> StoreResult.Saved(
            EvidencePack(folderName, items, "", ""),
            signed = false,
            note = "Saved with hashes but not signed: ${outcome.reason}",
         )
      }
   }

   // --------------------------------------------------------------------
   // Writes the signature (and chain, when there is one) and builds the
   // finished pack.
   // --------------------------------------------------------------------
   private fun signed(
      out: FolderWriter,
      folderName: String,
      items: List<EvidenceItem>,
      outcome: SignOutcome.Signed,
   ): StoreResult.Saved {
      out.raw(SIGNATURE_FILE, (outcome.signatureB64 + "\n").toByteArray())
      if (outcome.chainPem.isNotEmpty()) {
         out.raw(ATTESTATION_FILE, outcome.chainPem.toByteArray())
      }
      val attested = if (outcome.chainPem.isEmpty()) ", no attestation"
      else ""
      return StoreResult.Saved(
         EvidencePack(
            folderName, items, outcome.signatureB64, outcome.chainPem,
         ),
         signed = true,
         note = "Signed with a key in the ${outcome.keyHome}$attested",
      )
   }
}
// ===== end PackSealer =====
