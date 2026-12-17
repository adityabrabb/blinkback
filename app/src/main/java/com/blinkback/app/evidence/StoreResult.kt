// =======================================================================
// StoreResult.kt
// How saving an evidence pack went, with words the screen can show.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.EvidencePack

// -----------------------------------------------------------------------
//   Saved    pack     the files written, with hashes
//            signed   false when the phone could not sign; the files
//                     and hashes are still saved and still useful
//            note     plain words, e.g. where the key was kept
//   Failed   reason   why nothing was kept; any partial folder has
//                     already been removed
// -----------------------------------------------------------------------
sealed interface StoreResult {
   data class Saved(
      val pack: EvidencePack,
      val signed: Boolean,
      val note: String,
   ) : StoreResult

   data class Failed(val reason: String) : StoreResult
}
// ===== end StoreResult =====
