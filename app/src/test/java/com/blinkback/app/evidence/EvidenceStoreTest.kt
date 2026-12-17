// =======================================================================
// EvidenceStoreTest.kt
// Whole-pack saves into a temp folder: files, hashes on disk, signature
// over the manifest, folder clashes, bad frames, I/O failure and
// rollback.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.EvidenceKind
import com.blinkback.app.core.Spot
import com.blinkback.app.evidence.EvidenceConstants.MANIFEST_FILE
import com.blinkback.app.evidence.EvidenceConstants.MAX_FILE_BYTES
import com.blinkback.app.evidence.EvidenceConstants.SIGNATURE_FILE
import com.blinkback.app.evidence.EvidenceFixtures.FOUND_AT_MS
import com.blinkback.app.evidence.EvidenceFixtures.IST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class EvidenceStoreTest {

   @get:Rule
   val temp = TemporaryFolder()

   private val signer = SoftwareSigner()
   private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 2, 3)

   // --------------------------------------------------------------------
   // A store over the given root with a frozen phone clock.
   // --------------------------------------------------------------------
   private fun store(root: File, sign: Signer = signer) =
      EvidenceStore(root, sign, "0.1.0", { FOUND_AT_MS }, IST)

   // --------------------------------------------------------------------
   // Saves the fixture find and returns the Saved result.
   // --------------------------------------------------------------------
   private fun saveOk(root: File): StoreResult.Saved {
      val result = store(root).save(
         EvidenceFixtures.find(), listOf(jpeg, jpeg), listOf(jpeg),
         EvidenceFixtures.verdict(), "Room 304",
      )
      assertTrue(result.toString(), result is StoreResult.Saved)
      return result as StoreResult.Saved
   }

   // --------------------------------------------------------------------
   // Every expected file exists and every listed hash matches the disk.
   // --------------------------------------------------------------------
   @Test
   fun writesAllFilesWithMatchingHashes() {
      val root = temp.newFolder("evidence")
      val pack = saveOk(root).pack
      val dir = File(root, pack.folderName)
      val names = pack.items.map { it.fileName }.toSet()
      val expected = setOf(
         "photo-001.jpg", "photo-002.jpg", "blink-001.jpg",
         "readings.json", "complaint-en.txt", "complaint-hi.txt",
         MANIFEST_FILE,
      )
      assertEquals(expected, names)
      for (item in pack.items) {
         val onDisk = File(dir, item.fileName).inputStream()
            .use { Hasher.hexOf(it) }
         assertEquals(item.fileName, item.sha256Hex, onDisk)
      }
      assertEquals("find-20261217-150320-c7", pack.folderName)
   }

   // --------------------------------------------------------------------
   // The signature verifies over the manifest bytes on disk, and the
   // manifest lists every other file's hash.
   // --------------------------------------------------------------------
   @Test
   fun signatureCoversManifest() {
      val root = temp.newFolder("evidence")
      val saved = saveOk(root)
      val dir = File(root, saved.pack.folderName)
      val manifest = File(dir, MANIFEST_FILE).readBytes()
      assertTrue(saved.signed)
      assertTrue(signer.verify(manifest, saved.pack.signatureB64))
      assertEquals(
         saved.pack.signatureB64,
         File(dir, SIGNATURE_FILE).readText().trim(),
      )
      val text = String(manifest, Charsets.UTF_8)
      saved.pack.items.filter { it.kind != EvidenceKind.MANIFEST }
         .forEach { assertTrue(text.contains(it.sha256Hex)) }
   }

   // --------------------------------------------------------------------
   // The saved complaints carry the place the user typed.
   // --------------------------------------------------------------------
   @Test
   fun complaintsCarryPlace() {
      val root = temp.newFolder("evidence")
      val dir = File(root, saveOk(root).pack.folderName)
      assertTrue(File(dir, "complaint-en.txt").readText().contains("Room 304"))
      assertTrue(File(dir, "complaint-hi.txt").readText().contains("Room 304"))
   }

   // --------------------------------------------------------------------
   // Two finds in the same second get separate folders.
   // --------------------------------------------------------------------
   @Test
   fun sameSecondGetsNewFolder() {
      val root = temp.newFolder("evidence")
      val first = saveOk(root).pack.folderName
      val second = saveOk(root).pack.folderName
      assertEquals("$first-2", second)
   }

   // --------------------------------------------------------------------
   // Empty and oversized frames are skipped; numbering stays gap-free.
   // --------------------------------------------------------------------
   @Test
   fun badFramesSkipped() {
      val root = temp.newFolder("evidence")
      val huge = ByteArray(MAX_FILE_BYTES + 1)
      val result = store(root).save(
         EvidenceFixtures.find(), listOf(ByteArray(0), huge, jpeg),
         emptyList(), EvidenceFixtures.verdict(),
      ) as StoreResult.Saved
      val photos = result.pack.items.filter { it.kind == EvidenceKind.PHOTO }
      assertEquals(listOf("photo-001.jpg"), photos.map { it.fileName })
   }

   // --------------------------------------------------------------------
   // Root path taken by a plain file: Failed with a reason, no crash,
   // and the contract call returns an empty pack.
   // --------------------------------------------------------------------
   @Test
   fun unwritableRootFailsCleanly() {
      val root = temp.newFile("not-a-folder")
      val s = store(root)
      val result = s.save(
         EvidenceFixtures.find(), listOf(jpeg), emptyList(),
         EvidenceFixtures.verdict(),
      )
      assertTrue(result is StoreResult.Failed)
      val pack = s.write(
         EvidenceFixtures.find(), listOf(jpeg), emptyList(),
         EvidenceFixtures.verdict(),
      )
      assertTrue(pack.items.isEmpty())
      assertEquals("", pack.folderName)
   }

   // --------------------------------------------------------------------
   // An I/O error part-way through (manifest.sig blocked by a folder
   // while signing) removes the partial pack and returns Failed.
   // --------------------------------------------------------------------
   @Test
   fun midSaveIoErrorRollsBack() {
      val root = temp.newFolder("evidence")
      val blocking = Signer { data, challenge ->
         val packDir = root.listFiles()?.single()
         assertTrue(File(packDir, SIGNATURE_FILE).mkdir())
         signer.sign(data, challenge)
      }
      val result = store(root, blocking).save(
         EvidenceFixtures.find(), listOf(jpeg), listOf(jpeg),
         EvidenceFixtures.verdict(),
      )
      assertTrue(result.toString(), result is StoreResult.Failed)
      assertTrue((result as StoreResult.Failed).reason.isNotBlank())
      assertEquals(0, root.listFiles()?.size)
   }

   // --------------------------------------------------------------------
   // A spot passed by the sweep controller reaches both complaints.
   // --------------------------------------------------------------------
   @Test
   fun callerSpotReachesComplaint() {
      val root = temp.newFolder("evidence")
      val result = store(root).save(
         EvidenceFixtures.find(), listOf(jpeg), emptyList(),
         EvidenceFixtures.verdict(), "Room 304", Spot.SMOKE_DETECTOR,
      ) as StoreResult.Saved
      val dir = File(root, result.pack.folderName)
      val en = File(dir, "complaint-en.txt").readText()
      assertTrue(en.contains("smoke"))
      assertFalse(en.contains("sockets"))
   }

   // --------------------------------------------------------------------
   // A signer that fails still leaves a complete, hashed pack.
   // --------------------------------------------------------------------
   @Test
   fun failedSignerStillSaves() {
      val root = temp.newFolder("evidence")
      val failing = Signer { _, _ -> SignOutcome.Failed("no key") }
      val result = store(root, failing).save(
         EvidenceFixtures.find(), listOf(jpeg), emptyList(),
         EvidenceFixtures.verdict(),
      ) as StoreResult.Saved
      assertFalse(result.signed)
      assertTrue(result.pack.items.any { it.fileName == MANIFEST_FILE })
      val dir = File(root, result.pack.folderName)
      assertFalse(File(dir, SIGNATURE_FILE).exists())
   }
}
// ===== end EvidenceStoreTest =====
