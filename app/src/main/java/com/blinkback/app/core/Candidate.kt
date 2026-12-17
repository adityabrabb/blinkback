// =======================================================================
// Candidate.kt
// A spot in the frame that lit up with the torch and might be a lens.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
// One candidate glint, tracked across frames.
//   id            stable across frames while the tracker follows it
//   x, y          centre in frame pixels
//   radiusPx      rough radius of the bright point
//   blinkScore    0..1, how consistently it brightens with the torch
//   blinkPairs    how many on/off frame pairs it has been seen in
//   pointLike     passes the size and roundness test
// -----------------------------------------------------------------------
data class Candidate(
   val id: Int,
   val x: Float,
   val y: Float,
   val radiusPx: Float,
   val blinkScore: Float,
   val blinkPairs: Int,
   val pointLike: Boolean,
)
// ===== end Candidate =====
