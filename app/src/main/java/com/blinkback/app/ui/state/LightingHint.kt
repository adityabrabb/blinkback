// =======================================================================
// LightingHint.kt
// What the light sensor says about the room. The glint check works best
// dimmed; with the lights on it only works up close, so the sweep tells
// the user to dim the lights or move closer instead of failing quietly.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.ui.UiConstants

// -----------------------------------------------------------------------
// One hint per lighting band, with the words the guide card shows.
// -----------------------------------------------------------------------
enum class LightingHint(val text: String) {
   NONE(""),
   DIM_IS_BEST("Dim the lights if you can: the glint shows best dim"),
   TOO_BRIGHT("Too bright: dim the lights or move closer"),
}

// -----------------------------------------------------------------------
// Maps a light-sensor reading to a hint. Pure, so it is unit tested.
// -----------------------------------------------------------------------
object LightingAdvice {

   // --------------------------------------------------------------------
   // Hint for a reading in lux. A null, negative or non-finite reading
   // (no sensor, or a glitch) gives NONE rather than a wrong warning.
   // --------------------------------------------------------------------
   fun fromLux(lux: Float?): LightingHint {
      if (lux == null || !lux.isFinite() || lux < 0f) {
         return LightingHint.NONE
      }
      return when {
         lux > UiConstants.TOO_BRIGHT_LUX -> LightingHint.TOO_BRIGHT
         lux > UiConstants.DIM_LUX -> LightingHint.DIM_IS_BEST
         else -> LightingHint.NONE
      }
   }
}
// ===== end LightingHint =====
