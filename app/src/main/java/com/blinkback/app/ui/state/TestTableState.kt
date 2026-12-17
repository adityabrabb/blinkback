// =======================================================================
// TestTableState.kt
// The public test table: every kill-test run, misses included, so the
// result can be checked against the pass bar fixed before testing.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.LockLevel

// -----------------------------------------------------------------------
// One sweep of the kill-test.
//   number          run number, from 1
//   hasCamera       a camera was in the room; false for empty-room runs
//   setup           what was tested, e.g. "Charger cam" or "Empty room"
//   distanceM       phone-to-camera distance, metres (0 for empty rooms)
//   lightsOn        room lights on during the run
//   result          strongest lock the app reported
//   secondsToLock   time to first lock, null if it never locked
// -----------------------------------------------------------------------
data class TestRun(
   val number: Int,
   val hasCamera: Boolean,
   val setup: String,
   val distanceM: Float,
   val lightsOn: Boolean,
   val result: LockLevel,
   val secondsToLock: Float?,
)

// -----------------------------------------------------------------------
// All runs, in the order they were done.
// -----------------------------------------------------------------------
data class TestTableState(val runs: List<TestRun>)
// ===== end TestTableState =====
