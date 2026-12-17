// =======================================================================
// TelemetryConstants.kt
// Every fixed number and name of the telemetry module: battery and
// temperature parsing limits, and the public test table's file and
// number formats. Logic files use these names, never raw values.
// =======================================================================
package com.blinkback.app.telemetry

// -----------------------------------------------------------------------
// Telemetry module constants.
// -----------------------------------------------------------------------
object TelemetryConstants {
   // ----- Battery: Android reports level out of scale, and temperature
   // ----- in tenths of a degree Celsius.
   const val FULL_PERCENT = 100
   const val TENTHS_PER_DEGREE = 10f

   // ----- Readings outside this range are sensor faults, not heat.
   const val MIN_PLAUSIBLE_TEMP_C = -40f
   const val MAX_PLAUSIBLE_TEMP_C = 100f

   // ----- Sentinel for "extra missing" when reading the battery intent.
   const val MISSING = Int.MIN_VALUE

   // ----- Public test table: filesDir/runs.csv
   const val RUNS_FILE = "runs.csv"
   const val CSV_SEPARATOR = ','
   const val CSV_QUOTE = '"'
   const val CSV_LINE_END = "\n"
   const val CHECK_SEPARATOR = "|"
   const val RUN_ID_PREFIX = "run-"
   const val RUN_ID_DIGITS = 3

   // ----- Number formats in the table (Locale.ROOT, so a phone set to
   // ----- a comma-decimal language cannot break the CSV).
   const val FPS_FORMAT = "%.1f"
   const val DISTANCE_FORMAT = "%.2f"
   const val TEMP_FORMAT = "%.1f"
}
// ===== end TelemetryConstants =====
