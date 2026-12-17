// =====================================================================
// TestLabel.kt
// The ground truth for a kill-test run: what was hidden, how far away
// and how the room was lit. It comes from the launch intent, so the
// tester sets it over adb and the app never guesses whether a camera
// was there. A plain sweep has no label and stays out of the test
// table. Pure, no Android.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.telemetry.Lighting
import java.util.Locale

// ---------------------------------------------------------------------
//   target     what was hidden, e.g. "charger-cam"; EMPTY_ROOM for a
//              control run; RUN_TARGET for an ordinary sweep
//   distanceM  phone to target in metres; null for an empty room
//   lighting   room light as the tester set it; null = measure it
// ---------------------------------------------------------------------
data class TestLabel(
   val target: String,
   val distanceM: Float?,
   val lighting: Lighting?,
) {
   val isTest: Boolean get() = target != FlowConstants.RUN_TARGET
   val hasCamera: Boolean get() = isTest && target != EMPTY_ROOM

   companion object {
      const val EMPTY_ROOM = "none"
      const val EXTRA_TARGET = "target"
      const val EXTRA_DISTANCE = "distance"
      const val EXTRA_LIGHT = "light"
      val NONE = TestLabel(FlowConstants.RUN_TARGET, null, null)

      // ---------------------------------------------------------------
      // The label from the three intent extras. No target means an
      // ordinary sweep. A distance that is missing, not a number or
      // not above zero is dropped, as is an unknown light name, rather
      // than logged as if it were measured.
      fun parse(target: String?, distance: String?, light: String?)
         : TestLabel {
         val t = target?.trim()?.lowercase(Locale.ROOT)
         if (t.isNullOrEmpty() || t == FlowConstants.RUN_TARGET) {
            return NONE
         }
         val d = distance?.trim()?.toFloatOrNull()
            ?.takeIf { it > 0f && t != EMPTY_ROOM }
         val l = Lighting.entries.firstOrNull {
            it.name == light?.trim()?.uppercase(Locale.ROOT)
         }
         return TestLabel(t, d, l)
      }
   }
}
// ===== end TestLabel =====
