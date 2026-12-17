// =======================================================================
// CoverageTracker.kt
// Measures one slow turn at a viewpoint: which directions the camera
// passed at a usable speed, and when the user turns too fast. Fed by
// RotationSource on its sensor thread, read by the sweep screen.
// Directions passed while turning too fast are NOT counted: the strobe
// had no time to test them.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.sweep.SweepConstants.TURN_COVERAGE_GOAL

// -----------------------------------------------------------------------
// One reading of the tracker.
//   turnCoverage     0..1 share of the circle passed slowly
//   cellCoverage     0..1 share of the whole direction grid
//   degPerSecond     smoothed turn speed
//   tooFast          turning faster than the strobe allows
//   startedTooFast   true only on the sample where tooFast switched on,
//                    so the caller buzzes once per episode
//   goalReached      turnCoverage reached TURN_COVERAGE_GOAL
// -----------------------------------------------------------------------
data class CoverageUpdate(
   val turnCoverage: Float,
   val cellCoverage: Float,
   val degPerSecond: Float,
   val tooFast: Boolean,
   val startedTooFast: Boolean,
   val goalReached: Boolean,
)

// -----------------------------------------------------------------------
// Grid plus speed for one viewpoint. Thread-safe.
// -----------------------------------------------------------------------
class CoverageTracker(
   private val grid: CoverageGrid = CoverageGrid(),
   private val speed: TurnSpeed = TurnSpeed(),
   private val goal: Float = TURN_COVERAGE_GOAL,
) {

   // --------------------------------------------------------------------
   // Side effect: takes one camera direction and returns the new state.
   // --------------------------------------------------------------------
   @Synchronized
   fun add(sample: OrientationSample): CoverageUpdate {
      val wasTooFast = speed.tooFast
      speed.update(sample)
      if (!speed.tooFast) grid.mark(sample)
      return reading(started = speed.tooFast && !wasTooFast)
   }

   // --------------------------------------------------------------------
   // The state now, without adding a sample.
   // --------------------------------------------------------------------
   @Synchronized
   fun current(): CoverageUpdate = reading(started = false)

   // --------------------------------------------------------------------
   // Whether a grid cell was passed, for drawing the coverage map.
   // --------------------------------------------------------------------
   @Synchronized
   fun isMarked(col: Int, row: Int): Boolean = grid.isMarked(col, row)

   // --------------------------------------------------------------------
   // Side effect: starts over, for the next viewpoint.
   // --------------------------------------------------------------------
   @Synchronized
   fun reset() {
      grid.clear()
      speed.reset()
   }

   // --------------------------------------------------------------------
   // Builds a reading from the grid and speed as they stand.
   // --------------------------------------------------------------------
   private fun reading(started: Boolean): CoverageUpdate {
      val turn = grid.turnCoverage()
      return CoverageUpdate(
         turnCoverage = turn,
         cellCoverage = grid.cellCoverage(),
         degPerSecond = speed.degPerSecond(),
         tooFast = speed.tooFast,
         startedTooFast = started,
         goalReached = turn >= goal,
      )
   }
}
// ===== end CoverageTracker =====
