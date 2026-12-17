// =======================================================================
// TorchLevels.kt
// Sorts self-test frames into torch-lit, dark, or half-lit by the light
// they actually caught. A frame where the torch switched mid-exposure
// (rolling shutter) lands in the middle and is marked HALF, so it is
// never mistaken for a clean on or off frame.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants as K
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// What a frame's brightness says the torch was doing.
// -----------------------------------------------------------------------
enum class LightState { ON, OFF, HALF }

// -----------------------------------------------------------------------
// The dark and lit brightness levels of one self-test.
//   low, high   typical torch-off and torch-on mean brightness
// -----------------------------------------------------------------------
data class TorchLevels(val low: Float, val high: Float) {
   val contrast: Float get() = high - low

   // --------------------------------------------------------------------
   // The state a mean brightness falls in. Values in the middle band, or
   // not valid brightness at all, are HALF.
   // --------------------------------------------------------------------
   fun stateOf(mean: Float): LightState {
      if (!isValidMean(mean)) return LightState.HALF
      val band = contrast * K.TORCH_HALF_BAND
      return when {
         mean <= low + band -> LightState.OFF
         mean >= high - band -> LightState.ON
         else -> LightState.HALF
      }
   }

   companion object {

      // -----------------------------------------------------------------
      // Levels from the low and high percentiles of the valid means,
      // which ignores a few odd frames at either end. Null when there
      // are no valid means.
      // -----------------------------------------------------------------
      fun of(means: List<Float>): TorchLevels? {
         val sorted = means.filter { isValidMean(it) }.sorted()
         if (sorted.isEmpty()) return null
         return TorchLevels(
            low = percentile(sorted, K.TORCH_LOW_PERCENTILE),
            high = percentile(sorted, K.TORCH_HIGH_PERCENTILE),
         )
      }

      // -----------------------------------------------------------------
      // True for a finite brightness inside 0..255.
      // -----------------------------------------------------------------
      fun isValidMean(mean: Float): Boolean =
         mean.isFinite() && mean >= 0f && mean <= K.LUMA_MAX

      // -----------------------------------------------------------------
      // Nearest-rank percentile of an ascending, non-empty list.
      // -----------------------------------------------------------------
      private fun percentile(sorted: List<Float>, p: Float): Float {
         val index = ((sorted.size - 1) * p).roundToInt()
         return sorted[index.coerceIn(0, sorted.size - 1)]
      }
   }
}
// ===== end TorchLevels =====
