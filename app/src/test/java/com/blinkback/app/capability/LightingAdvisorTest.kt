// =======================================================================
// LightingAdvisorTest.kt
// Lighting advice: thresholds, the hysteresis gap, and bad input.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants as K
import org.junit.Assert.assertEquals
import org.junit.Test

class LightingAdvisorTest {
   private val line = K.TOO_BRIGHT_MEAN
   private val gap = K.BRIGHT_HYSTERESIS

   // --------------------------------------------------------------------
   // Dim and dark rooms are fine; at or above the line is too bright.
   // --------------------------------------------------------------------
   @Test
   fun thresholds() {
      assertEquals(LightingAdvice.FINE, LightingAdvisor.advise(0f))
      assertEquals(LightingAdvice.FINE, LightingAdvisor.advise(line - 1f))
      assertEquals(LightingAdvice.TOO_BRIGHT, LightingAdvisor.advise(line))
      assertEquals(LightingAdvice.TOO_BRIGHT, LightingAdvisor.advise(255f))
   }

   // --------------------------------------------------------------------
   // Once too bright, it stays so until the room is gap darker.
   // --------------------------------------------------------------------
   @Test
   fun hysteresisHoldsAdvice() {
      val was = LightingAdvice.TOO_BRIGHT
      assertEquals(was, LightingAdvisor.advise(line - gap / 2, was))
      assertEquals(was, LightingAdvisor.advise(line - gap, was))
      assertEquals(
         LightingAdvice.FINE,
         LightingAdvisor.advise(line - gap - 1f, was),
      )
   }

   // --------------------------------------------------------------------
   // Values that are not a brightness give UNKNOWN.
   // --------------------------------------------------------------------
   @Test
   fun badInputIsUnknown() {
      for (bad in listOf(Float.NaN, -1f, 256f, Float.POSITIVE_INFINITY)) {
         assertEquals(LightingAdvice.UNKNOWN, LightingAdvisor.advise(bad))
      }
   }

   // --------------------------------------------------------------------
   // The user sees the dim-or-move-closer line.
   // --------------------------------------------------------------------
   @Test
   fun messages() {
      assertEquals(
         "Too bright: dim the lights or move closer",
         LightingAdvice.TOO_BRIGHT.message,
      )
   }
}
// ===== end LightingAdvisorTest =====
