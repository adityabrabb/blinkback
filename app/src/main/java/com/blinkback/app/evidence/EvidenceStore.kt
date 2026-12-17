// =======================================================================
// EvidenceStore.kt
// Writes one evidence pack into <filesDir>/evidence/<folder>/: photos,
// blink frames, readings, the two complaint drafts, the manifest, and
// the signature. Pure JVM (java.io only), so it is tested with a temp
// folder and a software signer. Slow work (disk, key generation):
// call it off the main thread.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.EvidenceItem
import com.blinkback.app.core.EvidenceKind
import com.blinkback.app.core.EvidencePack
import com.blinkback.app.core.EvidenceWriter
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.Spot
import com.blinkback.app.core.Verdict
import com.blinkback.app.evidence.EvidenceConstants.COMPLAINT_EN_FILE
import com.blinkback.app.evidence.EvidenceConstants.COMPLAINT_HI_FILE
import com.blinkback.app.evidence.EvidenceConstants.FOLDER_CLASH_TRIES
import com.blinkback.app.evidence.EvidenceConstants.MANIFEST_FILE
import com.blinkback.app.evidence.EvidenceConstants.MAX_BLINK_FRAMES
import com.blinkback.app.evidence.EvidenceConstants.MAX_FILE_BYTES
import com.blinkback.app.evidence.EvidenceConstants.MAX_PHOTOS
import com.blinkback.app.evidence.EvidenceConstants.READINGS_FILE
import java.io.File
import java.io.IOException
import java.time.ZoneId

// -----------------------------------------------------------------------
//   root         the evidence directory (filesDir/evidence on a phone)
//   signer       hardware signer on a phone, software signer in tests
//   appVersion   versionName recorded in the manifest
//   clock        phone clock in ms; injected so tests are repeatable
//   zone         zone for folder names and the complaint's time
// -----------------------------------------------------------------------
class EvidenceStore(
   private val root: File,
   private val signer: Signer,
   private val appVersion: String,
   private val clock: () -> Long,
   private val zone: ZoneId,
) : EvidenceWriter {

   // --------------------------------------------------------------------
   // The contract entry point. EvidencePack has no error field, so a
   // failed save comes back as a pack with no folder and no items;
   // callers that need the reason use save().
   // --------------------------------------------------------------------
   override fun write(
      find: LockResult,
      photos: List<ByteArray>,
      blink: List<ByteArray>,
      verdict: Verdict,
   ): EvidencePack = when (val r = save(find, photos, blink, verdict)) {
      is StoreResult.Saved -> r.pack
      is StoreResult.Failed -> EvidencePack("", emptyList(), "", "")
   }

   // --------------------------------------------------------------------
   // Side effect: creates the pack folder and its files. Any I/O error
   // removes the partial folder and returns Failed with the reason, so
   // a half-written pack is never left behind looking complete.
   //   place   what the user typed for the complaint; may be blank
   //   spot    sweep spot of this find, from the sweep controller; null
   //           lets the complaint infer it only when unambiguous
   // --------------------------------------------------------------------
   fun save(
      find: LockResult,
      photos: List<ByteArray>,
      blink: List<ByteArray>,
      verdict: Verdict,
      place: String = "",
      spot: Spot? = null,
   ): StoreResult {
      val now = clock()
      val dir = makeFolder(EvidenceNames.folder(now, zone, find.candidate.id))
         ?: return StoreResult.Failed("could not create the evidence folder")
      return try {
         fill(dir, PackInput(find, photos, blink, verdict, place, spot, now))
      } catch (e: IOException) {
         dir.deleteRecursively()
         StoreResult.Failed("could not save the evidence: ${e.message}")
      } catch (e: SecurityException) {
         dir.deleteRecursively()
         StoreResult.Failed("not allowed to save the evidence")
      }
   }

   // --------------------------------------------------------------------
   // The arguments of one save, bundled to keep helper signatures short.
   // --------------------------------------------------------------------
   private class PackInput(
      val find: LockResult,
      val photos: List<ByteArray>,
      val blink: List<ByteArray>,
      val verdict: Verdict,
      val place: String,
      val spot: Spot?,
      val now: Long,
   )

   // --------------------------------------------------------------------
   // Writes every file in order: media, readings, complaints (which list
   // the media hashes), then the manifest over all of them, then seals.
   // --------------------------------------------------------------------
   private fun fill(dir: File, input: PackInput): StoreResult.Saved {
      val out = FolderWriter(dir, clock)
      val items = mutableListOf<EvidenceItem>()
      items += media(out, input.photos, MAX_PHOTOS, EvidenceKind.PHOTO)
      items += media(
         out, input.blink, MAX_BLINK_FRAMES, EvidenceKind.BLINK_FRAMES,
      )
      items += out.putText(
         READINGS_FILE, EvidenceKind.READINGS,
         ReadingsBuilder.build(input.find, input.verdict),
      )
      items += complaints(out, input, items.toList())
      val manifestBytes = ManifestBuilder.build(
         ManifestInput(
            dir.name, items, input.find, input.verdict.checks,
            appVersion, clock(),
         ),
      ).toByteArray(Charsets.UTF_8)
      val manifest = out.put(MANIFEST_FILE, EvidenceKind.MANIFEST,
         manifestBytes)
      return PackSealer(signer).seal(
         out, dir.name, items + manifest, manifestBytes, manifest.sha256Hex,
      )
   }

   // --------------------------------------------------------------------
   // Writes up to `max` JPEGs, skipping empty or oversized ones so one
   // bad frame never sinks the pack. Names are numbered from 1 over the
   // frames actually kept.
   // --------------------------------------------------------------------
   private fun media(
      out: FolderWriter,
      frames: List<ByteArray>,
      max: Int,
      kind: EvidenceKind,
   ): List<EvidenceItem> =
      frames.filter { it.isNotEmpty() && it.size <= MAX_FILE_BYTES }
         .take(max)
         .mapIndexed { i, bytes ->
            val number = i + 1
            val name = if (kind == EvidenceKind.PHOTO) {
               EvidenceNames.photo(number)
            } else {
               EvidenceNames.blink(number)
            }
            out.put(name, kind, bytes)
         }

   // --------------------------------------------------------------------
   // The English and Hindi drafts, filled from the files written so far.
   // --------------------------------------------------------------------
   private fun complaints(
      out: FolderWriter,
      input: PackInput,
      written: List<EvidenceItem>,
   ): List<EvidenceItem> {
      val facts = ComplaintFacts.from(
         input.find, input.verdict, written, input.place, input.now, zone,
         input.spot,
      )
      return listOf(
         out.putText(COMPLAINT_EN_FILE, EvidenceKind.COMPLAINT,
            ComplaintDraft.draft(facts, Language.ENGLISH)),
         out.putText(COMPLAINT_HI_FILE, EvidenceKind.COMPLAINT,
            ComplaintDraft.draft(facts, Language.HINDI)),
      )
   }

   // --------------------------------------------------------------------
   // Side effect: creates a new, empty folder under root. Two finds in
   // the same second get "-2", "-3" ... so no pack is ever overwritten.
   // Returns null when the disk refuses.
   // --------------------------------------------------------------------
   private fun makeFolder(base: String): File? {
      if (!root.isDirectory && !root.mkdirs()) return null
      for (attempt in 1..FOLDER_CLASH_TRIES) {
         val name = if (attempt == 1) base else "$base-$attempt"
         val dir = File(root, name)
         if (!dir.exists() && dir.mkdir()) return dir
      }
      return null
   }
}
// ===== end EvidenceStore =====
