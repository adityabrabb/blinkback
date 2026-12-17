// =======================================================================
// SignerTest.kt
// Sign and verify with the software signer, tampering, and how the
// sealer handles signed and failed outcomes.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.ATTESTATION_FILE
import com.blinkback.app.evidence.EvidenceConstants.KEY_CERT_FILE
import com.blinkback.app.evidence.EvidenceConstants.SIGNATURE_FILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SignerTest {

   @get:Rule
   val temp = TemporaryFolder()

   private val data = "manifest bytes".toByteArray()

   // --------------------------------------------------------------------
   // A signature verifies against the bytes that were signed.
   // --------------------------------------------------------------------
   @Test
   fun signThenVerify() {
      val signer = SoftwareSigner()
      val out = signer.sign(data, ByteArray(0)) as SignOutcome.Signed
      assertTrue(signer.verify(data, out.signatureB64))
      assertEquals("", out.chainPem)
   }

   // --------------------------------------------------------------------
   // One changed byte, or another key, fails verification.
   // --------------------------------------------------------------------
   @Test
   fun tamperOrOtherKeyFails() {
      val signer = SoftwareSigner()
      val out = signer.sign(data, ByteArray(0)) as SignOutcome.Signed
      val tampered = data.copyOf().also { it[0] = (it[0] + 1).toByte() }
      assertFalse(signer.verify(tampered, out.signatureB64))
      assertFalse(SoftwareSigner().verify(data, out.signatureB64))
   }

   // --------------------------------------------------------------------
   // Sealing with a working signer writes the signature file, and no
   // certificate file when there is no chain.
   // --------------------------------------------------------------------
   @Test
   fun sealerWritesSignature() {
      val signer = SoftwareSigner()
      val dir = temp.newFolder("pack")
      val result = PackSealer(signer).seal(
         FolderWriter(dir) { 1L }, "pack", emptyList(), data, "ab",
      )
      assertTrue(result.signed)
      val sig = File(dir, SIGNATURE_FILE).readText().trim()
      assertEquals(result.pack.signatureB64, sig)
      assertTrue(signer.verify(data, sig))
      assertFalse(File(dir, ATTESTATION_FILE).exists())
   }

   // --------------------------------------------------------------------
   // A chain is written as attestation.pem and the challenge is the
   // manifest hash in ASCII.
   // --------------------------------------------------------------------
   @Test
   fun sealerWritesChainAndPassesChallenge() {
      var seen = ""
      val signer = Signer { _, challenge ->
         seen = String(challenge, Charsets.US_ASCII)
         SignOutcome.Signed("c2ln", "PEM\n", "test")
      }
      val dir = temp.newFolder("chain")
      val result = PackSealer(signer).seal(
         FolderWriter(dir) { 1L }, "chain", emptyList(), data, "beef",
      )
      assertEquals("beef", seen)
      assertEquals("PEM\n", File(dir, ATTESTATION_FILE).readText())
      assertEquals("PEM\n", result.pack.attestationPem)
   }

   // --------------------------------------------------------------------
   // Without attestation the bare certificate goes to key.pem, and
   // attestation.pem and the pack's attestationPem stay empty.
   // --------------------------------------------------------------------
   @Test
   fun sealerKeepsBareCertOutOfAttestation() {
      val signer = Signer { _, _ ->
         SignOutcome.Signed("c2ln", "", "test", keyCertPem = "CERT\n")
      }
      val dir = temp.newFolder("bare")
      val result = PackSealer(signer).seal(
         FolderWriter(dir) { 1L }, "bare", emptyList(), data, "ab",
      )
      assertEquals("CERT\n", File(dir, KEY_CERT_FILE).readText())
      assertFalse(File(dir, ATTESTATION_FILE).exists())
      assertEquals("", result.pack.attestationPem)
      assertTrue(result.note.contains("no attestation"))
   }

   // --------------------------------------------------------------------
   // A failed signer still keeps the pack, unsigned, with the reason.
   // --------------------------------------------------------------------
   @Test
   fun failedSignerKeepsPackUnsigned() {
      val signer = Signer { _, _ -> SignOutcome.Failed("no keystore") }
      val dir = temp.newFolder("unsigned")
      val result = PackSealer(signer).seal(
         FolderWriter(dir) { 1L }, "unsigned", emptyList(), data, "ab",
      )
      assertFalse(result.signed)
      assertEquals("", result.pack.signatureB64)
      assertTrue(result.note.contains("no keystore"))
      assertFalse(File(dir, SIGNATURE_FILE).exists())
   }
}
// ===== end SignerTest =====
