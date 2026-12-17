// =======================================================================
// LightingAdvisor.kt
// Tells the user when the room is too bright for the torch glint.
// Subtracting torch-off frames removes room light but not its photon
// noise, so in a bright room a distant glint is lost. The advice comes
// from the mean brightness of torch-off frames at locked exposure.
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
   // Advice for a torch-off mean brightness (0..255). Once TOO_BRIGHT,
   // the room must get BRIGHT_HYSTERESIS darker before it reads FINE
   // again, so the message does not flicker near the line. Values that
   // are not a brightness give UNKNOWN.
   //   previous   the advice last shown, FINE at the start
   // --------------------------------------------------------------------
   fun advise(
      offMean: Float,
      previous: LightingAdvice = LightingAdvice.FINE,
   ): LightingAdvice {
      if (!TorchLevels.isValidMean(offMean)) return LightingAdvice.UNKNOWN
      val line =
         if (previous == LightingAdvice.TOO_BRIGHT) {
            K.TOO_BRIGHT_MEAN - K.BRIGHT_HYSTERESIS
         } else {
            K.TOO_BRIGHT_MEAN
         }
      return if (offMean >= line) LightingAdvice.TOO_BRIGHT
      else LightingAdvice.FINE
   }
}
// ===== end LightingAdvisor =====
