// =====================================================================
// EvidenceFiles.kt
// Finds the files of a saved evidence folder on disk, for the share
// sheet and the complaint viewer.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.evidence.StoreResult
import java.io.File

object EvidenceFiles {
   // -----------------------------------------------------------------
   // Every file in the saved folder (photos, readings, manifest,
   // signature, complaint drafts), sorted by name. Empty if not saved.
   fun of(filesDir: File, saved: StoreResult.Saved?): List<File> {
      val pack = saved?.pack ?: return emptyList()
      val root = File(filesDir, FlowConstants.EVIDENCE_DIR)
      val dir = File(root, pack.folderName)
      return dir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }
         ?: emptyList()
   }

   // -----------------------------------------------------------------
   // The English complaint draft among those files, if present.
   fun complaint(files: List<File>): File? =
      files.firstOrNull { it.name == FlowConstants.COMPLAINT_FILE }
}
// ===== end EvidenceFiles =====
