// =======================================================================
// RunRecord.kt
// One row of the public test table: a single test sweep against a
// known target (or an empty room), with its result and what it cost
// the phone. Every run is kept, misses included, so the table shows
// where detection stops instead of only the wins.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.core.Check
import com.blinkback.app.core.LockLevel

// -----------------------------------------------------------------------
// Room light during the run; Chamak works best dimmed.
// -----------------------------------------------------------------------
enum class Lighting { DARK, DIMMED, LIGHTS_ON }

// -----------------------------------------------------------------------
//   runId          e.g. "run-007"
//   timeMs         phone clock at the start of the run
//   target         what was hidden, e.g. "power-strip camera";
//                  "none" for an empty-room control run
//   distanceM      phone to target in metres; null with no target
//   lighting       room light
//   result         the highest lock level the sweep reached
//   checksPassed   checks the strongest find passed
//   fps            mean camera frame rate over the run (meanFps());
//                  null when no frames were timed
//   batteryStart   battery percent at start / end; null if unknown
//   tempStartC     battery temperature at start / end; null if unknown
//   notes          free text
//   secondsToLock  run start to the first lock; null if it never
//                  locked
// -----------------------------------------------------------------------
data class RunRecord(
   val runId: String,
   val timeMs: Long,
   val target: String,
   val distanceM: Float?,
   val lighting: Lighting,
   val result: LockLevel,
   val checksPassed: Set<Check>,
   val fps: Double?,
   val batteryStart: Int?,
   val batteryEnd: Int?,
   val tempStartC: Float?,
   val tempEndC: Float?,
   val notes: String,
   val secondsToLock: Float? = null,
)
// ===== end RunRecord =====
