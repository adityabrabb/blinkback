// =======================================================================
// TestRuns.kt
// A typical test-table row shared by the telemetry tests.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.core.Check
import com.blinkback.app.core.LockLevel

// -----------------------------------------------------------------------
// One locked run at 1.5 m with every field filled. fps is already at
// the table's one-decimal precision so it survives a round trip.
// -----------------------------------------------------------------------
object TestRuns {
   val LOCKED = RunRecord(
      runId = "run-001",
      timeMs = 1_766_000_000_000L,
      target = "power-strip camera",
      distanceM = 1.5f,
      lighting = Lighting.DIMMED,
      result = LockLevel.LOCKED,
      checksPassed = setOf(Check.STEP_ASIDE, Check.BLINK, Check.POINT_SIZE),
      fps = 30.0,
      batteryStart = 81,
      batteryEnd = 79,
      tempStartC = 31.5f,
      tempEndC = 34f,
      notes = "lights dimmed, \"mirror\" glare, 2nd try",
   )
}
// ===== end TestRuns =====
