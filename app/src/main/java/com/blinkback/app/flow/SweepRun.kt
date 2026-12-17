// =====================================================================
// SweepRun.kt
// Everything one sweep remembers between ticks: the planner, the lock
// flow, the finds, the radio snapshot and the photos taken at a find.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.capability.LightingAdvice
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.RadioSnapshot
import com.blinkback.app.sweep.PlannerState
import com.blinkback.app.telemetry.PerfSnapshot

class SweepRun(
   var planner: PlannerState,
   val lock: LockFlow,
   val startedAtMs: Long,
   val perfStart: PerfSnapshot,
   val timedCoverage: Boolean,
) {
   val finds = mutableListOf<LockResult>()
   var radioStart: RadioSnapshot? = null
   var spotStartMs = startedAtMs
   var warnedFast = false
   var stopAsked = false
   var ticks = 0L
   var light = LightingAdvice.FINE
   var photos: List<ByteArray> = emptyList()
   var blink: List<ByteArray> = emptyList()
   var lockAtMs: Long? = null
   var crops: CropLog? = null   // kill-test runs only

   // -----------------------------------------------------------------
   // True when the start-of-sweep radio scan saw a camera-like signal;
   // null when the scan has not finished or could not run.
   fun radioNearby(): Boolean? = radioStart?.let { it.hits.isNotEmpty() }
}
// ===== end SweepRun =====
