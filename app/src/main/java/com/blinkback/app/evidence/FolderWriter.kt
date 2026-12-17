// =======================================================================
// FolderWriter.kt
// Writes files into one pack folder and hashes each one as it lies on
// disk, so the recorded hash is of what was really stored.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.EvidenceItem
import com.blinkback.app.core.EvidenceKind
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

// -----------------------------------------------------------------------
// Writes into one existing folder. Every method has the side effect of
// writing a file and throws IOException on failure; EvidenceStore
// catches it and rolls the whole folder back.
// -----------------------------------------------------------------------
class FolderWriter(private val dir: File, private val clock: () -> Long) {

   // --------------------------------------------------------------------
   // Writes bytes, flushes them to the disk, re-reads them to hash, and
   // returns the item for the manifest.
   // --------------------------------------------------------------------
   fun put(name: String, kind: EvidenceKind, bytes: ByteArray): EvidenceItem {
      val file = raw(name, bytes)
      val hash = FileInputStream(file).use { Hasher.hexOf(it) }
      if (!Hasher.isSha256Hex(hash)) throw IOException("bad hash: $name")
      return EvidenceItem(name, kind, hash, clock())
   }

   // --------------------------------------------------------------------
   // UTF-8 text file, listed in the manifest like any other.
   // --------------------------------------------------------------------
   fun putText(name: String, kind: EvidenceKind, text: String): EvidenceItem =
      put(name, kind, text.toByteArray(Charsets.UTF_8))

   // --------------------------------------------------------------------
   // Writes a file that is not listed (the signature and certificate
   // files, which cannot be in the manifest they sign). Returns it.
   // --------------------------------------------------------------------
   fun raw(name: String, bytes: ByteArray): File {
      if (!isSafeName(name)) throw IOException("unsafe file name: $name")
      val file = File(dir, name)
      FileOutputStream(file).use {
         it.write(bytes)
         it.fd.sync()
      }
      return file
   }

   // --------------------------------------------------------------------
   // A plain name inside the folder: no path parts, not hidden.
   // --------------------------------------------------------------------
   private fun isSafeName(name: String): Boolean =
      name.isNotBlank() && !name.startsWith(".") &&
         name.none { it == '/' || it == '\\' }
}
// ===== end FolderWriter =====
