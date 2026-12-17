// =======================================================================
// HasherTest.kt
// SHA-256 against the FIPS 180-2 / NIST published vectors, streaming
// against one-shot, and the hex and shape helpers.
// =======================================================================
package com.blinkback.app.evidence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class HasherTest {

   // --------------------------------------------------------------------
   // Empty input, "abc" and the 448-bit two-block message.
   // --------------------------------------------------------------------
   @Test
   fun knownVectors() {
      val cases = mapOf(
         "" to "e3b0c44298fc1c149afbf4c8996fb92427" +
            "ae41e4649b934ca495991b7852b855",
         "abc" to "ba7816bf8f01cfea414140de5dae2223" +
            "b00361a396177a9cb410ff61f20015ad",
         "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq" to
            "248d6a61d20638b8e5c026930c3e6039" +
            "a33ce45964ff2167f6ecedd419db06c1",
      )
      for ((text, hex) in cases) {
         assertEquals(text, hex, Hasher.hexOf(text.toByteArray()))
      }
   }

   // --------------------------------------------------------------------
   // One million 'a', streamed in buffer-sized chunks.
   // --------------------------------------------------------------------
   @Test
   fun millionAStreamed() {
      val bytes = ByteArray(1_000_000) { 'a'.code.toByte() }
      val hex = Hasher.hexOf(ByteArrayInputStream(bytes))
      assertEquals(
         "cdc76e5c9914fb9281a1c7e284d73e67" +
            "f1809a48a497200e046d39ccc7112cd0",
         hex,
      )
   }

   // --------------------------------------------------------------------
   // Odd-sized chunks give the same digest as one call.
   // --------------------------------------------------------------------
   @Test
   fun chunkedEqualsOneShot() {
      val bytes = ByteArray(10_007) { (it * 31).toByte() }
      val stream = Sha256Stream()
      var offset = 0
      while (offset < bytes.size) {
         val len = minOf(333, bytes.size - offset)
         stream.update(bytes, offset, len)
         offset += len
      }
      assertEquals(Hasher.hexOf(bytes), stream.finishHex())
   }

   // --------------------------------------------------------------------
   // A range outside the array is refused, not hashed partly.
   // --------------------------------------------------------------------
   @Test(expected = IllegalArgumentException::class)
   fun rangePastEndThrows() {
      Sha256Stream().update(ByteArray(4), 2, 3)
   }

   // --------------------------------------------------------------------
   // Negative offsets are refused too.
   // --------------------------------------------------------------------
   @Test(expected = IllegalArgumentException::class)
   fun negativeOffsetThrows() {
      Sha256Stream().update(ByteArray(4), -1, 1)
   }

   // --------------------------------------------------------------------
   // Hex is lowercase, two digits per byte, sign bits ignored.
   // --------------------------------------------------------------------
   @Test
   fun hexOfEdgeBytes() {
      val bytes = byteArrayOf(0x00, 0x0f, 0xff.toByte(), 0x80.toByte())
      assertEquals("000fff80", Hasher.toHex(bytes))
      assertEquals("", Hasher.toHex(ByteArray(0)))
   }

   // --------------------------------------------------------------------
   // Shape check accepts real digests only.
   // --------------------------------------------------------------------
   @Test
   fun shapeCheck() {
      assertTrue(Hasher.isSha256Hex(Hasher.hexOf(ByteArray(1))))
      assertFalse(Hasher.isSha256Hex(""))
      assertFalse(Hasher.isSha256Hex("ab"))
      assertFalse(Hasher.isSha256Hex(EvidenceFixtures.HASH_A.uppercase()))
   }
}
// ===== end HasherTest =====
