// =======================================================================
// LevelWords.kt
// The words for each lock level. Colour is never the only signal: every
// ring and tag carries one of these labels, and TalkBack reads the
// longer meaning.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.LockLevel

// -----------------------------------------------------------------------
// Short tag text and spoken meaning for each level.
// -----------------------------------------------------------------------
object LevelWords {

   // --------------------------------------------------------------------
   // The tag printed beside a ring or a find. Empty for NONE, which is
   // never drawn.
   // --------------------------------------------------------------------
   fun tag(level: LockLevel): String = when (level) {
      LockLevel.CONFIRMED -> "Camera confirmed"
      LockLevel.LOCKED -> "Camera lens"
      LockLevel.LENS_LIKE -> "Check by hand"
      LockLevel.NONE -> ""
   }

   // --------------------------------------------------------------------
   // What the level means, for screen readers and find cards.
   // --------------------------------------------------------------------
   fun meaning(level: LockLevel): String = when (level) {
      LockLevel.CONFIRMED ->
         "Camera lens, confirmed by infrared glow or a camera radio"
      LockLevel.LOCKED ->
         "Camera lens: blinks with the torch, point-sized, stays pinned"
      LockLevel.LENS_LIKE ->
         "Lens-like glint: passed some checks, check it by hand"
      LockLevel.NONE -> "Not a lens"
   }

   // --------------------------------------------------------------------
   // True for levels that count as a camera found (not just lens-like).
   // --------------------------------------------------------------------
   fun isCamera(level: LockLevel): Boolean =
      level == LockLevel.LOCKED || level == LockLevel.CONFIRMED
}
// ===== end LevelWords =====
