// =======================================================================
// SweepConstants.kt
// Every tunable number of the sweep module in one place: the coverage
// grid, the turn-speed limit, the planner's patience and the log file
// names. Logic files use these names, never raw values.
// =======================================================================
package com.blinkback.app.sweep

// -----------------------------------------------------------------------
// Sweep module constants. Values chosen for one person turning a slow
// circle at a viewpoint while the torch strobes.
// -----------------------------------------------------------------------
object SweepConstants {
   // ----- Coverage grid: 24 columns of 15 degrees around the turn,
   // ----- 8 rows of 22.5 degrees from straight down to straight up.
   const val AZIMUTH_BINS = 24
   const val PITCH_BINS = 8
   const val FULL_TURN_DEG = 360f
   const val PITCH_MIN_DEG = -90f
   const val PITCH_MAX_DEG = 90f

   // ----- A turn counts as done when this share of the columns has
   // ----- been passed slowly. Not 1.0: people rarely close the circle
   // ----- exactly, and the camera's field of view overlaps the gap.
   const val TURN_COVERAGE_GOAL = 0.9f

   // ----- Only directions within this pitch of level count towards the
   // ----- turn. Steeper aim sees floor or ceiling, not the walls, and
   // ----- near vertical the azimuth is too unstable to trust.
   const val TURN_PITCH_LIMIT_DEG = 45f

   // ----- Turn speed. A glint has to stay in view for several torch
   // ----- on/off pairs; at 30 deg/s a point stays inside a 60 degree
   // ----- field of view for about 2 s, so one circle takes 12 s.
   const val MAX_TURN_DEG_PER_S = 30f
   const val SLOW_AGAIN_RATIO = 0.8f      // hysteresis: clear below this
   const val SPEED_SMOOTHING = 0.3f       // weight of the newest sample
   const val MAX_SAMPLE_GAP_NS = 500_000_000L   // longer gap: no speed
   const val NS_PER_SECOND = 1_000_000_000f

   // ----- Rotation-vector sensor rate, microseconds between samples
   // ----- (50 Hz, the same as SENSOR_DELAY_GAME).
   const val ROTATION_PERIOD_US = 20_000
   const val ROTATION_MATRIX_SIZE = 9
   const val ROTATION_HISTORY = 1_500            // 30 s at 50 Hz
   const val ROTATION_MATCH_NS = 40_000_000L     // two samples
   const val ROTATION_THREAD_NAME = "blinkback-rotation"

   // ----- Close check distance told to the user for hiding spots.
   const val CLOSE_MIN_M = 0.5
   const val CLOSE_MAX_M = 1.5

   // ----- How many times the planner asks for a re-check of a
   // ----- lens-like glint before handing it to the user's own hands.
   const val MAX_RECHECKS = 1

   // ----- Sweep log files: filesDir/logs/sweep-<startMs>.jsonl
   const val LOG_DIR = "logs"
   const val LOG_PREFIX = "sweep-"
   const val LOG_SUFFIX = ".jsonl"
   const val LOG_LINE_END = "\n"
}
// ===== end SweepConstants =====
