// =======================================================================
// LightingAdviceTest.kt
// Light-sensor bands, edges and bad readings.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.ui.UiConstants
import org.junit.Assert.assertEquals
import org.junit.Test

class LightingAdviceTest {

   // --------------------------------------------------------------------
   // Dark, dim-ish and bright rooms each get their own hint.
   // --------------------------------------------------------------------
   @Test
   fun bands() {
      assertEquals(LightingHint.NONE, LightingAdvice.fromLux(5f))
      assertEquals(LightingHint.DIM_IS_BEST, LightingAdvice.fromLux(80f))
      assertEquals(LightingHint.TOO_BRIGHT, LightingAdvice.fromLux(400f))
   }

   // --------------------------------------------------------------------
   // Exactly on a threshold stays in the lower band.
   // --------------------------------------------------------------------
   @Test
   fun thresholdsAreInclusiveBelow() {
      assertEquals(
         LightingHint.NONE, LightingAdvice.fromLux(UiConstants.DIM_LUX),
      )
      assertEquals(
         LightingHint.DIM_IS_BEST,
         LightingAdvice.fromLux(UiConstants.TOO_BRIGHT_LUX),
      )
   }

   // --------------------------------------------------------------------
   // No sensor, negative or NaN readings never raise a false warning.
   // --------------------------------------------------------------------
   @Test
   fun badReadingsGiveNoHint() {
      assertEquals(LightingHint.NONE, LightingAdvice.fromLux(null))
      assertEquals(LightingHint.NONE, LightingAdvice.fromLux(-1f))
      assertEquals(LightingHint.NONE, LightingAdvice.fromLux(Float.NaN))
      assertEquals(
         LightingHint.NONE,
         LightingAdvice.fromLux(Float.POSITIVE_INFINITY),
      )
   }

   // --------------------------------------------------------------------
   // The too-bright text tells the user both ways out.
   // --------------------------------------------------------------------
   @Test
   fun tooBrightSaysWhatToDo() {
      val text = LightingHint.TOO_BRIGHT.text
      assertEquals("Too bright: dim the lights or move closer", text)
   }
}
// ===== end LightingAdviceTest =====
