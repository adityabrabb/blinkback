// =======================================================================
// SpotInstructions.kt
// The plain words shown at each spot. Viewpoints ask for one slow turn
// (that is where a lens aimed at you shines back); hiding spots ask for
// a close check, because a phone torch only lights a pinhole lens well
// at short range.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.Spot
import com.blinkback.app.core.SpotRole
import com.blinkback.app.sweep.SweepConstants.CLOSE_MAX_M
import com.blinkback.app.sweep.SweepConstants.CLOSE_MIN_M
import com.blinkback.app.sweep.SweepConstants.FULL_TURN_DEG
import com.blinkback.app.sweep.SweepConstants.MAX_TURN_DEG_PER_S
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// Builds instruction text from a spot's role and label.
// -----------------------------------------------------------------------
object SpotInstructions {

   // --------------------------------------------------------------------
   // Seconds one full circle should take at the speed limit, so the
   // instruction and the "too fast" buzz agree.
   // --------------------------------------------------------------------
   fun secondsPerTurn(): Int = (FULL_TURN_DEG / MAX_TURN_DEG_PER_S)
      .roundToInt()

   // --------------------------------------------------------------------
   // What to tell the user at this spot.
   // --------------------------------------------------------------------
   fun forSpot(spot: Spot): String = when (spot.role) {
      SpotRole.VIEWPOINT ->
         "Go to: ${spot.label}. Hold the phone at chest height and " +
            "turn one slow circle, about ${secondsPerTurn()} seconds."
      SpotRole.HIDING ->
         "Up close: ${spot.label}. Hold the phone $CLOSE_MIN_M to " +
            "$CLOSE_MAX_M m away and move it slowly across."
   }
}
// ===== end SpotInstructions =====
