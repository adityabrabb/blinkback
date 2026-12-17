// =======================================================================
// LightingAdvisorTest.kt
// Lighting advice: the torch-to-room share line, the hysteresis gap,
// auto-exposure rooms that look dim but drown the torch, and bad input.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants as K
import org.junit.Assert.assertEquals
import org.junit.Test

class LightingAdvisorTest {
   private val room = 40f
   private val line = K.MIN_TORCH_TO_ROOM_RATIO
   private val gap = K.RATIO_HYSTERESIS

   // --------------------------------------------------------------------
   // Torch-on mean for a room at `room` and this torch share.
   // --------------------------------------------------------------------
   private fun onFor(share: Float): Float = room * (1f + share)

   // --------------------------------------------------------------------
   // A torch that adds a lot is fine; below the line is too bright.
   // --------------------------------------------------------------------
   @Test
   fun thresholds() {
      assertEquals(LightingAdvice.FINE, LightingAdvisor.advise(room, 200f))
      assertEquals(
         LightingAdvice.FINE,
         LightingAdvisor.advise(room, onFor(line + 0.01f)),
      )
      assertEquals(
         LightingAdvice.TOO_BRIGHT,
         LightingAdvisor.advise(room, onFor(line - 0.01f)),
      )
   }

   // --------------------------------------------------------------------
   // Auto exposure makes a bright room's torch-off mean look dim (here
   // 30), but the torch barely adds anything: still too bright.
   // --------------------------------------------------------------------
   @Test
   fun dimLookingRoomWithWeakTorchIsTooBright() {
      assertEquals(
         LightingAdvice.TOO_BRIGHT,
         LightingAdvisor.advise(30f, 32f),
      )
   }

   // --------------------------------------------------------------------
   // A black room cannot divide by zero and reads fine.
   // --------------------------------------------------------------------
   @Test
   fun blackRoomIsFine() {
      assertEquals(LightingAdvice.FINE, LightingAdvisor.advise(0f, 20f))
      assertEquals(20f, LightingAdvisor.torchShare(0f, 20f), 0f)
   }

   // --------------------------------------------------------------------
   // A torch that made frames darker adds nothing: too bright.
   // --------------------------------------------------------------------
   @Test
   fun darkerTorchFramesAddNothing() {
      assertEquals(0f, LightingAdvisor.torchShare(80f, 70f), 0f)
      assertEquals(
         LightingAdvice.TOO_BRIGHT,
         LightingAdvisor.advise(80f, 70f),
      )
   }

   // --------------------------------------------------------------------
   // Once too bright, the share must clear the line by the gap.
   // --------------------------------------------------------------------
   @Test
   fun hysteresisHoldsAdvice() {
      val was = LightingAdvice.TOO_BRIGHT
      val justOver = onFor(line + gap / 2)
      assertEquals(was, LightingAdvisor.advise(room, justOver, was))
      assertEquals(
         LightingAdvice.FINE,
         LightingAdvisor.advise(room, justOver),
      )
      assertEquals(
         LightingAdvice.FINE,
         LightingAdvisor.advise(room, onFor(line + gap + 0.01f), was),
      )
   }

   // --------------------------------------------------------------------
   // Values that are not a brightness give UNKNOWN, on either side.
   // --------------------------------------------------------------------
   @Test
   fun badInputIsUnknown() {
      for (bad in listOf(Float.NaN, -1f, 256f, Float.POSITIVE_INFINITY)) {
         assertEquals(LightingAdvice.UNKNOWN, LightingAdvisor.advise(bad, 90f))
         assertEquals(LightingAdvice.UNKNOWN, LightingAdvisor.advise(40f, bad))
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
