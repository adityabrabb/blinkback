// =======================================================================
// Track.kt
// One glint followed across successive on/off pairs, with the tally
// that becomes its blink score.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate

// -----------------------------------------------------------------------
// A glint seen in one pair, already in full-frame pixel coordinates.
// -----------------------------------------------------------------------
data class PlacedGlint(
   val x: Float,
   val y: Float,
   val radiusPx: Float,
   val pointLike: Boolean,
)

// -----------------------------------------------------------------------
// Mutable track state, owned by TrackTable.
//   pairs    on/off pairs since the track began
//   hits     pairs in which it was bright in ON and dim in OFF
//   misses   pairs in a row it was not seen
// -----------------------------------------------------------------------
class Track(val id: Int, first: PlacedGlint) {
   var x = first.x
      private set
   var y = first.y
      private set
   private var radiusPx = first.radiusPx
   var hits = 1
      private set
   var pairs = 1
      private set
   var misses = 0
      private set
   private var pointVotes = if (first.pointLike) 1 else 0

   // --------------------------------------------------------------------
   // Share of pairs in which it blinked: steady with the torch is 1.
   // --------------------------------------------------------------------
   fun blinkScore(): Float = hits.toFloat() / pairs

   // --------------------------------------------------------------------
   // Point-like when most sightings were lens-shaped, so one blurred
   // frame does not flip the verdict.
   // --------------------------------------------------------------------
   fun pointLike(): Boolean = pointVotes * 2 >= hits

   // --------------------------------------------------------------------
   // Side effect: counts a sighting and eases the position toward it.
   // --------------------------------------------------------------------
   fun recordHit(glint: PlacedGlint) {
      val k = VisionConstants.TRACK_POS_SMOOTHING
      x += k * (glint.x - x)
      y += k * (glint.y - y)
      radiusPx += k * (glint.radiusPx - radiusPx)
      hits++
      pairs++
      misses = 0
      if (glint.pointLike) pointVotes++
   }

   // --------------------------------------------------------------------
   // Side effect: moves the track with the scene (the phone turned), so
   // it is looked for where its object now is.
   // --------------------------------------------------------------------
   fun moveBy(shift: Shift) {
      if (!shift.dx.isFinite() || !shift.dy.isFinite()) return
      x += shift.dx
      y += shift.dy
   }

   // --------------------------------------------------------------------
   // Side effect: counts a pair in which it did not blink.
   // --------------------------------------------------------------------
   fun recordMiss() {
      pairs++
      misses++
   }

   // --------------------------------------------------------------------
   // Snapshot in the shared Candidate shape.
   // --------------------------------------------------------------------
   fun toCandidate(): Candidate = Candidate(
      id = id,
      x = x,
      y = y,
      radiusPx = radiusPx,
      blinkScore = blinkScore(),
      blinkPairs = hits,
      pointLike = pointLike(),
   )
}
// ===== end Track =====
