// =======================================================================
// SceneMotion.kt
// How far glints should have moved since the last pair, because the
// user is turning the phone. At the bed or shower spot the user turns
// one slow circle, about 6 px per frame: without this, a lens moves
// past the tracker's association radius between pairs and is never
// followed. The slide is measured on torch-off frames (the torch's own
// hotspot moves with the phone, not the scene) and turned into a
// velocity, then applied over the time between the two ON frames.
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// A displacement in frame pixels.
// -----------------------------------------------------------------------
data class Shift(val dx: Float, val dy: Float) {
   companion object {
      // ----- No motion measured, or none known.
      val NONE = Shift(0f, 0f)
   }
}

// -----------------------------------------------------------------------
// Stateful estimator fed one pair at a time. Keeps the previous pair's
// off-frame profiles and times; buffers are reused while the frame
// size stays the same. Not thread-safe (one camera thread).
// -----------------------------------------------------------------------
class SceneMotion {
   private var cols = FloatArray(0)
   private var rows = FloatArray(0)
   private var prevCols = FloatArray(0)
   private var prevRows = FloatArray(0)
   private var prevOffNs = 0L
   private var prevOnNs = 0L
   private var hasPrev = false

   // --------------------------------------------------------------------
   // Side effect: remembers this pair. Returns the expected glint shift
   // from the previous pair's ON frame to this one's; NONE for the
   // first pair, after a long pause, or when the scene is too plain to
   // measure.
   // --------------------------------------------------------------------
   fun predict(pair: FramePair): Shift {
      ensureSize(pair.off.width, pair.off.height)
      if (!Profiles.fill(pair.off, cols, rows)) return Shift.NONE
      val shift = if (hasPrev) estimate(pair) else Shift.NONE
      remember(pair)
      return shift
   }

   // --------------------------------------------------------------------
   // Side effect: forgets the previous pair.
   // --------------------------------------------------------------------
   fun reset() {
      hasPrev = false
   }

   // --------------------------------------------------------------------
   // Off-to-off slide per axis, scaled by the ratio of the on-to-on
   // and off-to-off times (constant velocity over a fraction of a
   // second). An axis that cannot be measured counts as still.
   // --------------------------------------------------------------------
   private fun estimate(pair: FramePair): Shift {
      val offGap = pair.off.timestampNs - prevOffNs
      val onGap = pair.on.timestampNs - prevOnNs
      val maxGap = VisionConstants.MOTION_MAX_GAP_NS
      if (offGap !in 1..maxGap || onGap !in 1..maxGap) return Shift.NONE
      val search = VisionConstants.MOTION_SEARCH_PX
      val dx = ProfileShift.best(prevCols, cols, search) ?: 0
      val dy = ProfileShift.best(prevRows, rows, search) ?: 0
      val scale = onGap.toFloat() / offGap
      return Shift(dx * scale, dy * scale)
   }

   // --------------------------------------------------------------------
   // Side effect: swaps the current profiles into "previous".
   // --------------------------------------------------------------------
   private fun remember(pair: FramePair) {
      val c = prevCols
      prevCols = cols
      cols = c
      val r = prevRows
      prevRows = rows
      rows = r
      prevOffNs = pair.off.timestampNs
      prevOnNs = pair.on.timestampNs
      hasPrev = true
   }

   // --------------------------------------------------------------------
   // Side effect: reallocates the profiles when the frame size changes,
   // and then forgets the previous pair (it cannot be compared).
   // --------------------------------------------------------------------
   private fun ensureSize(width: Int, height: Int) {
      if (cols.size == width && rows.size == height) return
      cols = FloatArray(width)
      rows = FloatArray(height)
      prevCols = FloatArray(width)
      prevRows = FloatArray(height)
      hasPrev = false
   }
}
// ===== end SceneMotion =====
