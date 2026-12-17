// =======================================================================
// LockResult.kt
// How sure BlinkBack is about one candidate, and why.
//
// Lock rule (see LockRules in vision/):
//   LOCKED     blinks with the torch AND point-sized AND stays pinned
//              when the user steps a hand's width aside
//   CONFIRMED  LOCKED plus IR glow or a camera radio at the same spot
//   LENS_LIKE  passes some optical checks but not all: "check by hand"
//   NONE       not a lens
// A camera with no IR and no radio (SD-card only) can still be LOCKED.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
// Confidence ladder, lowest to highest.
// -----------------------------------------------------------------------
enum class LockLevel { NONE, LENS_LIKE, LOCKED, CONFIRMED }

// -----------------------------------------------------------------------
// The decision for one candidate.
//   passed    checks this candidate passed
//   failed    checks it failed
//   notRun    checks that could not be run for it (with no penalty)
//   summary   one plain sentence for the user
// -----------------------------------------------------------------------
data class LockResult(
   val candidate: Candidate,
   val level: LockLevel,
   val passed: Set<Check>,
   val failed: Set<Check>,
   val notRun: Set<Check>,
   val summary: String,
)
// ===== end LockResult =====
