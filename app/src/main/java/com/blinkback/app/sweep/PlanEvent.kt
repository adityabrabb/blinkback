// =======================================================================
// PlanEvent.kt
// What the planner hears from the rest of the app, and what it can
// decide in reply. Kept as small closed sets so every decision in the
// sweep log is one of a few words a reviewer can count.
// =======================================================================
package com.blinkback.app.sweep

// -----------------------------------------------------------------------
// Something that happened at the current spot.
//   COVERAGE_REACHED   the turn or close check covered enough
//   LENS_LIKE          a glint passed some optical checks, not all
//   FOUND              a glint locked (or was confirmed)
//   USER_SKIPPED       the user chose to skip this spot
//   TOO_BRIGHT         room light drowns the torch at this distance
//   TOO_FAST           the user is turning faster than the strobe allows
//   TOO_HOT            the phone is hot enough to cut the torch, so the
//                      spot ends as not checked, never clear
//   NO_SENSOR          no rotation sensor, so the turn cannot be measured
//                      and the spot ends as not checked
// -----------------------------------------------------------------------
enum class PlanEvent {
   COVERAGE_REACHED,
   LENS_LIKE,
   FOUND,
   USER_SKIPPED,
   TOO_BRIGHT,
   TOO_FAST,
   TOO_HOT,
   NO_SENSOR,
}

// -----------------------------------------------------------------------
// What the planner decided.
//   START        the first spot of the plan
//   NEXT_SPOT    moved on to the next spot
//   RECHECK      stay and test a lens-like glint again
//   DIM_LIGHTS   stay; ask for dimmer lights or a closer phone
//   SLOW_DOWN    stay; ask for a slower turn (the phone buzzes)
//   STOP_FOUND   a lens locked: stop the sweep, safety steps first
//   DONE         every spot visited
// -----------------------------------------------------------------------
enum class Decision {
   START,
   NEXT_SPOT,
   RECHECK,
   DIM_LIGHTS,
   SLOW_DOWN,
   STOP_FOUND,
   DONE,
}
// ===== end PlanEvent =====
