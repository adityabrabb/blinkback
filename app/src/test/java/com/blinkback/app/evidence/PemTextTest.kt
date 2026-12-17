// =======================================================================
// PemTextTest.kt
// PEM blocks: markers, 64-character lines, round trip, empty input.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.PEM_BEGIN_CERT
import com.blinkback.app.evidence.EvidenceConstants.PEM_END_CERT
import com.blinkback.app.evidence.EvidenceConstants.PEM_LINE_CHARS
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class PemTextTest {

   // --------------------------------------------------------------------
   // Two certificates give two blocks whose bodies decode back exactly.
   // --------------------------------------------------------------------
   @Test
   fun twoBlocksRoundTrip() {
      val first = ByteArray(200) { it.toByte() }
      val second = ByteArray(5) { 9 }
      val pem = PemText.certificates(listOf(first, second))
      val bodies = pem.split(PEM_END_CERT).filter { it.isNotBlank() }
         .map { it.substringAfter(PEM_BEGIN_CERT).replace("\n", "") }
      assertEquals(2, bodies.size)
      assertArrayEquals(first, Base64.getDecoder().decode(bodies[0]))
      assertArrayEquals(second, Base64.getDecoder().decode(bodies[1]))
   }

   // --------------------------------------------------------------------
   // No body line is longer than 64 characters.
   // --------------------------------------------------------------------
   @Test
   fun linesWrapAt64() {
      val pem = PemText.certificates(listOf(ByteArray(500) { 1 }))
      assertTrue(pem.lines().all { it.length <= PEM_LINE_CHARS })
      assertTrue(pem.startsWith(PEM_BEGIN_CERT))
   }

   // --------------------------------------------------------------------
   // No chain, or only empty certificates, gives empty text.
   // --------------------------------------------------------------------
   @Test
   fun emptyChainGivesEmptyText() {
      assertEquals("", PemText.certificates(emptyList()))
      assertEquals("", PemText.certificates(listOf(ByteArray(0))))
   }
}
// ===== end PemTextTest =====
