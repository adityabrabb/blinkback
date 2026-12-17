// =======================================================================
// ProfileShift.kt
// How far one brightness profile slid to become another: the shift
// with the best normalised correlation (NCC), so a small exposure
// change between the frames does not matter.
// =======================================================================
package com.blinkback.app.vision

import kotlin.math.sqrt

// -----------------------------------------------------------------------
// 1-D shift search. Pure.
// -----------------------------------------------------------------------
object ProfileShift {
   // --------------------------------------------------------------------
   // Shift s (in samples) with after[i] ~ before[i - s], searched over
   // +-maxShift but never so far that under MOTION_MIN_OVERLAP_SHARE of
   // the profile overlaps. Null when the sizes differ, either profile
   // is too flat to follow, or the best NCC is under MOTION_MIN_NCC.
   // --------------------------------------------------------------------
   fun best(before: FloatArray, after: FloatArray, maxShift: Int): Int? {
      if (before.size != after.size || before.isEmpty()) return null
      val minStd = VisionConstants.MOTION_MIN_PROFILE_STD
      if (std(before) < minStd || std(after) < minStd) return null
      val keep = 1f - VisionConstants.MOTION_MIN_OVERLAP_SHARE
      val limit = minOf(maxShift, (before.size * keep).toInt())
         .coerceAtLeast(0)
      var bestShift = 0
      var bestScore = -1.0
      for (s in -limit..limit) {
         val score = ncc(before, after, s)
         if (score > bestScore) {
            bestScore = score
            bestShift = s
         }
      }
      return if (bestScore >= VisionConstants.MOTION_MIN_NCC) bestShift
      else null
   }

   // --------------------------------------------------------------------
   // NCC of before[i - s] against after[i] over the overlap; 0 when
   // either side is flat there.
   // --------------------------------------------------------------------
   private fun ncc(before: FloatArray, after: FloatArray, s: Int): Double {
      val from = maxOf(0, s)
      val to = minOf(after.size, before.size + s)
      var n = 0
      var sa = 0.0
      var sb = 0.0
      var saa = 0.0
      var sbb = 0.0
      var sab = 0.0
      for (i in from until to) {
         val a = before[i - s].toDouble()
         val b = after[i].toDouble()
         n++
         sa += a
         sb += b
         saa += a * a
         sbb += b * b
         sab += a * b
      }
      val varA = n * saa - sa * sa
      val varB = n * sbb - sb * sb
      if (n == 0 || varA <= 0.0 || varB <= 0.0) return 0.0
      return (n * sab - sa * sb) / sqrt(varA * varB)
   }

   // --------------------------------------------------------------------
   // Standard deviation of a profile, in levels.
   // --------------------------------------------------------------------
   private fun std(values: FloatArray): Float {
      val mean = values.average()
      var sum = 0.0
      for (v in values) sum += (v - mean) * (v - mean)
      return sqrt(sum / values.size).toFloat()
   }
}
// ===== end ProfileShift =====
