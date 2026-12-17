// =======================================================================
// LightingAdvisor.kt
// Tells the user when the room is too bright for the torch glint.
// Subtracting torch-off frames removes room light but not its photon
// noise, so when the torch adds little to the room's light a distant
// glint is lost. The advice uses the torch's share of the light,
// (on - off) / off, which locked auto exposure cannot hide the way it
// hides a room's absolute brightness.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants as K

// -----------------------------------------------------------------------
// Lighting advice, with the line shown to the user.
// -----------------------------------------------------------------------
enum class LightingAdvice(val message: String) {
   FINE(K.LIGHT_FINE),
   TOO_BRIGHT(K.LIGHT_TOO_BRIGHT),
   UNKNOWN(K.LIGHT_UNKNOWN),
}

object LightingAdvisor {

   // --------------------------------------------------------------------
   // Advice from the mean brightness (0..255) of torch-off and torch-on
   // frames at the same locked exposure, such as a self-test's
   // roomLevel and roomLevel + contrast. Once TOO_BRIGHT, the torch's
   // share must rise RATIO_HYSTERESIS above the line before it reads
   // FINE again, so the message does not flicker. Values that are not a
   // brightness give UNKNOWN.
   //   previous   the advice last shown, FINE at the start
   // --------------------------------------------------------------------
   fun advise(
      offMean: Float,
      onMean: Float,
      previous: LightingAdvice = LightingAdvice.FINE,
   ): LightingAdvice {
      val valid = TorchLevels.isValidMean(offMean) &&
         TorchLevels.isValidMean(onMean)
      if (!valid) return LightingAdvice.UNKNOWN
      val line =
         if (previous == LightingAdvice.TOO_BRIGHT) {
            K.MIN_TORCH_TO_ROOM_RATIO + K.RATIO_HYSTERESIS
         } else {
            K.MIN_TORCH_TO_ROOM_RATIO
         }
      return if (torchShare(offMean, onMean) < line) LightingAdvice.TOO_BRIGHT
      else LightingAdvice.FINE
   }

   // --------------------------------------------------------------------
   // Light the torch adds, relative to the room's own light. A torch
   // that made frames darker adds nothing; a black room counts as
   // ROOM_MEAN_FLOOR so the share stays finite (and large).
   // --------------------------------------------------------------------
   fun torchShare(offMean: Float, onMean: Float): Float {
      val added = (onMean - offMean).coerceAtLeast(0f)
      return added / offMean.coerceAtLeast(K.ROOM_MEAN_FLOOR)
   }
}
// ===== end LightingAdvisor =====
