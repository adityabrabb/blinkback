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
   // Side effect: folds one pair's glints into the tracks. Tracks first
   // move by the scene motion since the last pair; then the closest
   // track-glint pairs within TRACK_ASSOC_RADIUS_PX are matched.
   // Unmatched tracks count a miss, stale tracks are dropped and
   // unmatched glints start new tracks.
   // --------------------------------------------------------------------
   fun update(glints: List<PlacedGlint>, motion: Shift = Shift.NONE) {
      for (track in tracks) track.moveBy(motion)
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
      seed(glints, usedGlint)
   }

   // --------------------------------------------------------------------
   // Side effect: starts tracks for unmatched glints, lens-shaped ones
   // first. When the table is full the weakest unseen track makes room,
   // so a flood of motion-edge junk cannot lock a real lens out.
   // --------------------------------------------------------------------
   private fun seed(glints: List<PlacedGlint>, usedGlint: BooleanArray) {
      val order = glints.indices.sortedByDescending { glints[it].pointLike }
      for (g in order) {
         if (usedGlint[g]) continue
         if (tracks.size >= VisionConstants.TRACK_MAX_COUNT &&
            !evictWeakest()
         ) {
            return
         }
         tracks.add(Track(nextId++, glints[g]))
      }
   }

   // --------------------------------------------------------------------
   // Side effect: removes the track with the most misses (then fewest
   // hits) among those not seen in this pair. False when every track
   // was seen in this pair, so none is given up.
   // --------------------------------------------------------------------
   private fun evictWeakest(): Boolean {
      val victim = tracks.filter { it.misses > 0 }
         .maxWithOrNull(
            compareBy<Track> { it.misses }.thenByDescending { it.hits },
         ) ?: return false
      tracks.remove(victim)
      return true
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
