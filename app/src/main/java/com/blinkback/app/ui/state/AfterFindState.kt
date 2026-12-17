// =======================================================================
// AfterFindState.kt
// What the after-find screen shows: the find, the steps to follow in
// order, and whether the signed evidence is saved.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.LockLevel

// -----------------------------------------------------------------------
// One numbered step, in English with an optional Hindi line.
// -----------------------------------------------------------------------
data class AfterFindStep(
   val number: Int,
   val english: String,
   val hindi: String = "",
)

// -----------------------------------------------------------------------
//   level           strongest find level
//   where           the spot of the find, e.g. "Sockets and switch boards"
//   steps           what to do, in the safe order (staff last)
//   evidenceSaved   the signed pack is on the phone
//   evidenceNote    e.g. "6 files, SHA-256 hashed, signed on this phone"
// -----------------------------------------------------------------------
data class AfterFindState(
   val level: LockLevel,
   val where: String,
   val steps: List<AfterFindStep>,
   val evidenceSaved: Boolean,
   val evidenceNote: String,
)
// ===== end AfterFindState =====
