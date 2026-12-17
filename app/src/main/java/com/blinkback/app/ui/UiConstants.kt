// =======================================================================
// UiConstants.kt
// Plain numbers the screen logic depends on. Drawing sizes live in
// ui/theme; these are the thresholds and limits behind the words.
// =======================================================================
package com.blinkback.app.ui

// -----------------------------------------------------------------------
// Named values for the UI's pure logic. No Android types here, so the
// logic that reads them runs in plain JVM unit tests.
// -----------------------------------------------------------------------
object UiConstants {

   // ----- Light sensor: above this the torch glint drowns in room light
   // ----- photon noise and 100 Hz mains flicker (harden fix, optics).
   const val TOO_BRIGHT_LUX = 150f

   // ----- Light sensor: below this the room counts as dimmed.
   const val DIM_LUX = 30f

   // ----- Normalised frame coordinates run from 0 to 1.
   const val NORM_MIN = 0f
   const val NORM_MAX = 1f

   // ----- A glint this many pixels past the frame edge is rounding, not
   // ----- off-frame: it is clamped onto the edge instead of dropped.
   const val EDGE_TOLERANCE_PX = 1f

   // ----- Preview shape (width / height) until the controller reports
   // ----- the real one: a 4:3 sensor frame turned upright.
   const val DEFAULT_PREVIEW_ASPECT = 3f / 4f

   // ----- Splits a 0..1 axis into thirds for spoken positions.
   const val THIRD_LOW = 1f / 3f
   const val THIRD_HIGH = 2f / 3f

   // ----- Percent scale for the coverage meter.
   const val PERCENT_FULL = 100

   // ----- Kill-test pass bar, fixed before testing (idea v3):
   // ----- 8 of 10 locks at 1 m, 6 of 10 at 2 m, at most 1 false lock
   // ----- in 10 sweeps of a room with no camera.
   const val BAR_NEAR_M = 1f
   const val BAR_NEAR_HITS = 8
   const val BAR_FAR_M = 2f
   const val BAR_FAR_HITS = 6
   const val BAR_RUNS = 10
   const val BAR_MAX_FALSE_LOCKS = 1

   // ----- Two distances closer than this count as the same distance.
   const val DISTANCE_MATCH_M = 0.05f

   // ----- Words used where a count is one, so "1 camera", not "1 cameras".
   const val ONE = 1
}
// ===== end UiConstants =====
