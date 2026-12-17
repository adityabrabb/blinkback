// =======================================================================
// Checks.kt
// The named checks BlinkBack runs, and how each one turned out.
// The verdict lists every check that ran and every one that was skipped,
// with the reason, so the app never claims a check it could not do.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
// One evidence check about a candidate glint.
// -----------------------------------------------------------------------
enum class Check {
   BLINK,        // brightens in step with the torch, dims when it is off
   POINT_SIZE,   // a small round point, not a streak or a patch
   STEP_ASIDE,   // stays pinned to its object after a hand-width shift
   IR_GLOW,      // night-vision LEDs glow at the same spot, lights off
   RADIO,        // a camera setup hotspot or Bluetooth name is nearby
   LENS_MODEL,   // the on-phone lens model scores the crop as a lens
}

// -----------------------------------------------------------------------
// Whether a check ran for this sweep.
// -----------------------------------------------------------------------
enum class CheckStatus { RAN, SKIPPED, UNAVAILABLE }

// -----------------------------------------------------------------------
// The outcome of one check over the whole sweep, for the verdict screen.
//   reason   plain words, shown to the user when skipped or unavailable,
//            e.g. "IR skipped: this phone's cameras can't see infrared"
// -----------------------------------------------------------------------
data class CheckReport(
   val check: Check,
   val status: CheckStatus,
   val reason: String,
)
// ===== end Checks =====
