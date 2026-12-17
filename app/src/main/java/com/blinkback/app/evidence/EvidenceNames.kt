// =======================================================================
// EvidenceNames.kt
// File and folder names inside the evidence area, in one place so the
// store, the manifest and the tests agree.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.BLINK_PREFIX
import com.blinkback.app.evidence.EvidenceConstants.FOLDER_PREFIX
import com.blinkback.app.evidence.EvidenceConstants.INDEX_DIGITS
import com.blinkback.app.evidence.EvidenceConstants.JPEG_EXTENSION
import com.blinkback.app.evidence.EvidenceConstants.PHOTO_PREFIX
import java.time.ZoneId

// -----------------------------------------------------------------------
// File and folder names. Pure; names use only [a-z0-9.-].
// -----------------------------------------------------------------------
object EvidenceNames {

   // --------------------------------------------------------------------
   // One folder per find: phone-clock stamp plus the candidate id.
   // --------------------------------------------------------------------
   fun folder(ms: Long, zone: ZoneId, candidateId: Int): String =
      "$FOLDER_PREFIX${PhoneTime.folderStamp(ms, zone)}-c$candidateId"

   // --------------------------------------------------------------------
   // photo-001.jpg and up, 1-based, padded so names sort in order.
   // --------------------------------------------------------------------
   fun photo(index: Int): String = numbered(PHOTO_PREFIX, index)

   // --------------------------------------------------------------------
   // blink-001.jpg and up, one per frame of the on/off burst.
   // --------------------------------------------------------------------
   fun blink(index: Int): String = numbered(BLINK_PREFIX, index)

   // --------------------------------------------------------------------
   // prefix + zero-padded number + .jpg
   // --------------------------------------------------------------------
   private fun numbered(prefix: String, index: Int): String =
      prefix + index.toString().padStart(INDEX_DIGITS, '0') +
         JPEG_EXTENSION
}
// ===== end EvidenceNames =====
