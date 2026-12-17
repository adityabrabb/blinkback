// =======================================================================
// CapabilityConstants.kt
// Every tuning number and user-facing line of the first-run checks
// (IR remote test, torch self-test, lighting advice), in one place,
// with why. Logic files use these names, never raw values.
// =======================================================================
package com.blinkback.app.capability

// -----------------------------------------------------------------------
// First-run check constants. Brightness values are 0..255 luma levels.
// -----------------------------------------------------------------------
object CapabilityConstants {
   // ----- Frame statistics
   const val LUMA_MAX = 255
   const val MEAN_SAMPLE_STEP = 4     // every 4th pixel is plenty for a mean
   const val DEFAULT_FPS = 30         // assumed when timestamps are unusable

   // ----- IR remote test. The frame is cut into square cells and each
   // ----- cell keeps its brightest pixel per frame, so a remote LED a
   // ----- few pixels wide still dominates its cell.
   const val IR_CELL_PX = 16
   const val IR_MIN_FRAMES = 10       // about 1/3 s at 30 fps
   const val IR_MIN_DELTA = 50        // flicker swing above sensor noise
   const val IR_MIN_PEAK = 100        // the lit LED must look bright
   const val IR_MIN_TOGGLES = 2       // at least one off-on-off flash
   const val IR_MAX_SPOT_FRACTION = 0.02f // more flickering cells = room
                                          // light or exposure, not an LED
   const val IR_MIN_SPOT_CELLS = 1
   const val IR_FULL_STRENGTH_DELTA = 160f // swing that counts as 1.0
   const val HALF = 2                 // integer midpoint divisor
   const val CELL_MIDDLE = 0.5f       // cell centre, in cells

   // ----- Hand-shake rejection. A steady light whose edge slides
   // ----- between cells makes one cell brighten as its neighbour
   // ----- darkens; an LED flash brightens its cells together. A long
   // ----- edge sliding lights a line of cells, wider than any LED.
   const val IR_MOTION_CORR = -0.5f   // neighbour this anti-correlated
   const val IR_MAX_SPOT_SPAN_CELLS = 6 // widest LED cluster, in cells
   const val IR_NEIGHBOUR_REACH = 1   // compare with the 8 cells around

   // ----- Torch self-test pattern: a long off/on/off lead pins the lag
   // ----- without the 2-frame ambiguity of pure alternation, then fast
   // ----- [on, off] pairs and medium [on, on, off, off] quads. 18 + 36
   // ----- + 36 = 90 frames, 3 s at 30 fps. The fast run length and the
   // ----- longest run come from CameraConstants, so they cannot drift.
   const val TEST_LEAD_FRAMES = 6
   const val TEST_FAST_PAIRS = 18
   const val TEST_MEDIUM_QUADS = 9
   const val MEDIUM_RUN_FRAMES = 2

   // ----- Torch self-test analysis
   const val TORCH_MIN_SAMPLES = 24
   const val TORCH_MAX_LAG_FRAMES = 4 // longest lag searched; a longer
                                      // one reads as a shorter lag
   const val TORCH_MIN_CONTRAST = 6f  // on vs off mean swing; less = none
   const val TORCH_LOW_PERCENTILE = 0.1f
   const val TORCH_HIGH_PERCENTILE = 0.9f
   const val TORCH_HALF_BAND = 0.25f  // middle of the swing = half-lit
   const val TORCH_CLEAN_AGREEMENT = 0.9f // settled frames that must match
   const val TORCH_MIN_RUNS = 4       // runs needed to judge a speed
   const val HOLD_ON_SECONDS = 1.0    // hold-still: 1 s on, 1 s off

   // ----- Lighting. The torch's share of the frame light, (on - off) /
   // ----- off, is the same at any locked exposure, so it works on both
   // ----- the manual path and the auto-exposure path (where auto
   // ----- exposure makes every room's torch-off mean look alike).
   // ----- Below this share the room's photon noise drowns a distant
   // ----- glint. The gap stops the advice flickering near the line.
   const val MIN_TORCH_TO_ROOM_RATIO = 0.25f
   const val RATIO_HYSTERESIS = 0.05f
   const val ROOM_MEAN_FLOOR = 1f     // a black room: avoid divide by ~0

   // ----- Words shown to the user
   const val IR_CANT_SEE =
      "IR skipped: this phone's cameras can't see infrared"
   const val IR_INCONCLUSIVE = "IR skipped: the remote test was " +
      "unclear; hold the phone still and try again"
   const val IR_NO_CAMERA = "IR skipped: no camera to test"
   const val IR_CAMERA_FAILED =
      "IR skipped: the cameras couldn't be opened for the remote test"
   const val NO_TORCH = "Blink check off: the torch never lit the scene"
   const val LIGHT_FINE = "Lighting is fine"
   const val LIGHT_TOO_BRIGHT = "Too bright: dim the lights or move closer"
   const val LIGHT_UNKNOWN = "Couldn't read the room light"
}
// ===== end CapabilityConstants =====
