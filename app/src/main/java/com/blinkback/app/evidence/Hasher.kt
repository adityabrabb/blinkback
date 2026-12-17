// =======================================================================
// Hasher.kt
// Streaming SHA-256 to lowercase hex. Pure JVM, so it can be checked
// against published test vectors without a phone.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.DIGEST_ALGORITHM
import com.blinkback.app.evidence.EvidenceConstants.HASH_BUFFER_BYTES
import com.blinkback.app.evidence.EvidenceConstants.HEX_DIGITS
import com.blinkback.app.evidence.EvidenceConstants.NIBBLE_BITS
import com.blinkback.app.evidence.EvidenceConstants.NIBBLE_MASK
import com.blinkback.app.evidence.EvidenceConstants.SHA256_HEX_LENGTH
import java.io.InputStream
import java.security.MessageDigest

// -----------------------------------------------------------------------
// One running SHA-256. Feed it chunks so a large file never has to sit
// in memory whole; call finishHex once at the end.
// -----------------------------------------------------------------------
class Sha256Stream {
   private val digest = MessageDigest.getInstance(DIGEST_ALGORITHM)

   // --------------------------------------------------------------------
   // Adds bytes[offset until offset+length] to the hash. A bad range is
   // a caller bug that would silently give a wrong hash, so it throws.
   // --------------------------------------------------------------------
   fun update(bytes: ByteArray, offset: Int, length: Int): Sha256Stream {
      require(offset >= 0 && length >= 0) { "negative range" }
      require(offset <= bytes.size - length) { "range past end" }
      digest.update(bytes, offset, length)
      return this
   }

   // --------------------------------------------------------------------
   // Ends the hash and returns it as 64 lowercase hex digits. The stream
   // starts over afterwards, as MessageDigest does.
   // --------------------------------------------------------------------
   fun finishHex(): String = Hasher.toHex(digest.digest())
}

// -----------------------------------------------------------------------
// One-call helpers over Sha256Stream.
// -----------------------------------------------------------------------
object Hasher {

   // --------------------------------------------------------------------
   // Hash of a byte array already in memory.
   // --------------------------------------------------------------------
   fun hexOf(bytes: ByteArray): String =
      Sha256Stream().update(bytes, 0, bytes.size).finishHex()

   // --------------------------------------------------------------------
   // Hash of a stream read to its end in fixed-size chunks. Reads the
   // stream (a side effect) but does not close it; the caller owns it.
   // I/O errors propagate so the caller can report the file as bad.
   // --------------------------------------------------------------------
   fun hexOf(input: InputStream): String {
      val hash = Sha256Stream()
      val buffer = ByteArray(HASH_BUFFER_BYTES)
      var read = input.read(buffer)
      while (read >= 0) {
         hash.update(buffer, 0, read)
         read = input.read(buffer)
      }
      return hash.finishHex()
   }

   // --------------------------------------------------------------------
   // Lowercase hex of any bytes, two digits per byte, high nibble first.
   // --------------------------------------------------------------------
   fun toHex(bytes: ByteArray): String {
      val out = StringBuilder(bytes.size * 2)
      for (b in bytes) {
         val v = b.toInt()
         out.append(HEX_DIGITS[(v shr NIBBLE_BITS) and NIBBLE_MASK])
         out.append(HEX_DIGITS[v and NIBBLE_MASK])
      }
      return out.toString()
   }

   // --------------------------------------------------------------------
   // True when text has the exact shape of a SHA-256 hex digest, so a
   // corrupt or empty hash is never written into a manifest unnoticed.
   // --------------------------------------------------------------------
   fun isSha256Hex(text: String): Boolean =
      text.length == SHA256_HEX_LENGTH && text.all { it in HEX_DIGITS }
}
// ===== end Hasher =====
