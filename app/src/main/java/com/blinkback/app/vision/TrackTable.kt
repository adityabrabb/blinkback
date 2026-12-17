// =======================================================================
// TrackTable.kt
// Associates each pair's glints with existing tracks by nearest
// neighbour, so a lens that blinks pair after pair builds up a score
// and random noise or motion edges never do.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate
import kotlin.math.hypot

// -----------------------------------------------------------------------
// The set of live tracks. Stateful; not thread-safe (one camera thread).
// -----------------------------------------------------------------------
class TrackTable {
   private val tracks = ArrayList<Track>()
   private var nextId = 1

   // --------------------------------------------------------------------
   // Side effect: folds one pair's glints into the tracks. Closest
   // track-glint pairs within TRACK_ASSOC_RADIUS_PX are matched first;
   // unmatched tracks count a miss, unmatched glints start new tracks
   // while there is room, and stale tracks are dropped.
   // --------------------------------------------------------------------
   fun update(glints: List<PlacedGlint>) {
      val usedTrack = BooleanArray(tracks.size)
      val usedGlint = BooleanArray(glints.size)
      for (link in nearLinks(glints)) {
         if (usedTrack[link.track] || usedGlint[link.glint]) continue
         usedTrack[link.track] = true
         usedGlint[link.glint] = true
         tracks[link.track].recordHit(glints[link.glint])
      }
      for (t in tracks.indices) if (!usedTrack[t]) tracks[t].recordMiss()
      tracks.removeAll { it.misses > VisionConstants.TRACK_MAX_MISSES }
      for (g in glints.indices) {
         if (usedGlint[g]) continue
         if (tracks.size >= VisionConstants.TRACK_MAX_COUNT) break
         tracks.add(Track(nextId++, glints[g]))
      }
   }

   // --------------------------------------------------------------------
   // Tracks that have blinked often and steadily enough to show,
   // strongest first.
   // --------------------------------------------------------------------
   fun candidates(): List<Candidate> = tracks
      .filter {
         it.hits >= VisionConstants.CANDIDATE_MIN_PAIRS &&
            it.blinkScore() >= VisionConstants.CANDIDATE_MIN_SCORE
      }
      .sortedWith(
         compareByDescending<Track> { it.blinkScore() }
            .thenByDescending { it.hits },
      )
      .map { it.toCandidate() }

   // --------------------------------------------------------------------
   // Side effect: drops every track and restarts the ids.
   // --------------------------------------------------------------------
   fun reset() {
      tracks.clear()
      nextId = 1
   }

   // --------------------------------------------------------------------
   // Every (track, glint) index pair within the association radius,
   // closest first.
   // --------------------------------------------------------------------
   private fun nearLinks(glints: List<PlacedGlint>): List<Link> {
      val links = ArrayList<Link>()
      for (t in tracks.indices) {
         for (g in glints.indices) {
            val d = hypot(tracks[t].x - glints[g].x, tracks[t].y - glints[g].y)
            if (d <= VisionConstants.TRACK_ASSOC_RADIUS_PX) {
               links.add(Link(t, g, d))
            }
         }
      }
      links.sortBy { it.distance }
      return links
   }

   // --------------------------------------------------------------------
   // A possible match between track index and glint index.
   // --------------------------------------------------------------------
   private data class Link(val track: Int, val glint: Int, val distance: Float)
}
// ===== end TrackTable =====
