// =======================================================================
// RotationHistory.kt
// The phone's recent rotations by sensor time, so the step-aside test
// can look up how the phone was held when a given frame was taken.
// Written on the sensor thread, read by the sweep loop.
// =======================================================================
package com.blinkback.app.sweep

import kotlin.math.abs

class RotationHistory(
   private val capacity: Int = SweepConstants.ROTATION_HISTORY,
) {
   private class Entry(val timestampNs: Long, val matrix: FloatArray)

   private val entries = ArrayDeque<Entry>()

   // --------------------------------------------------------------------
   // Side effect: stores one rotation matrix, dropping the oldest when
   // full. The array is kept, so the caller must not reuse it.
   // --------------------------------------------------------------------
   @Synchronized
   fun add(timestampNs: Long, matrix: FloatArray) {
      if (matrix.any { !it.isFinite() }) return
      if (entries.size >= capacity) entries.removeFirst()
      entries.addLast(Entry(timestampNs, matrix))
   }

   // --------------------------------------------------------------------
   // The rotation nearest to a moment, or null when none was measured
   // close enough to it to be trusted.
   // --------------------------------------------------------------------
   @Synchronized
   fun at(timestampNs: Long): FloatArray? {
      val best = entries.minByOrNull { abs(it.timestampNs - timestampNs) }
         ?: return null
      val gap = abs(best.timestampNs - timestampNs)
      return best.matrix.takeIf { gap <= SweepConstants.ROTATION_MATCH_NS }
   }

   // Side effect: forgets everything (new sweep).
   @Synchronized
   fun clear() = entries.clear()
}
// ===== end RotationHistory =====
