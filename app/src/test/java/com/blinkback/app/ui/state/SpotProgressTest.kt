// =======================================================================
// SpotProgressTest.kt
// Coverage counts places by role, and only steps with a result count.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.ui.FakeStates.step
import org.junit.Assert.assertEquals
import org.junit.Test

class SpotProgressTest {

   // --------------------------------------------------------------------
   // Pending and skipped steps are in the totals but not done.
   // --------------------------------------------------------------------
   @Test
   fun countsByRoleAndOutcome() {
      val p = SpotProgress.from(
         listOf(
            step(0, Spot.BED, StepOutcome.CLEAR),
            step(1, Spot.SHOWER, StepOutcome.SKIPPED),
            step(2, Spot.SOCKETS, StepOutcome.FOUND),
            step(3, Spot.CHARGERS, StepOutcome.LENS_LIKE),
            step(4, Spot.CLOCK_OR_DECOR, StepOutcome.PENDING),
         ),
      )
      assertEquals(SpotProgress(1, 2, 2, 3), p)
   }

   // --------------------------------------------------------------------
   // The line reads places first, then hiding spots.
   // --------------------------------------------------------------------
   @Test
   fun text() {
      assertEquals(
         "4 of 4 places you'd be seen from, 9 of 11 hiding spots checked",
         SpotProgress(4, 4, 9, 11).text(),
      )
   }

   // --------------------------------------------------------------------
   // An empty plan is all zeros, not a crash.
   // --------------------------------------------------------------------
   @Test
   fun emptyPlan() {
      assertEquals(SpotProgress(0, 0, 0, 0), SpotProgress.from(emptyList()))
   }
}
// ===== end SpotProgressTest =====
