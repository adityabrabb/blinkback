// =======================================================================
// PowerParsing.kt
// Turns the raw numbers Android gives (battery level and scale,
// temperature in tenths of a degree) into checked values. Phones send
// missing or nonsense values often enough that every reading here can
// come back null instead of a wrong number in the test table.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.telemetry.TelemetryConstants.FULL_PERCENT
import com.blinkback.app.telemetry.TelemetryConstants.MAX_PLAUSIBLE_TEMP_C
import com.blinkback.app.telemetry.TelemetryConstants.MIN_PLAUSIBLE_TEMP_C
import com.blinkback.app.telemetry.TelemetryConstants.MISSING
import com.blinkback.app.telemetry.TelemetryConstants.TENTHS_PER_DEGREE
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// Pure parsing of battery-intent extras.
// -----------------------------------------------------------------------
object PowerParsing {

   // --------------------------------------------------------------------
   // Battery percent 0..100 from EXTRA_LEVEL and EXTRA_SCALE; null when
   // either is missing or the scale is not positive.
   // --------------------------------------------------------------------
   fun batteryPercent(level: Int, scale: Int): Int? {
      if (level == MISSING || scale == MISSING) return null
      if (level < 0 || scale <= 0) return null
      val pct = (level.toFloat() * FULL_PERCENT / scale).roundToInt()
      return pct.coerceIn(0, FULL_PERCENT)
   }

   // --------------------------------------------------------------------
   // Degrees Celsius from EXTRA_TEMPERATURE (tenths of a degree); null
   // when missing or outside what a working phone can report.
   // --------------------------------------------------------------------
   fun temperatureC(tenths: Int): Float? {
      if (tenths == MISSING) return null
      val celsius = tenths / TENTHS_PER_DEGREE
      val plausible = celsius in MIN_PLAUSIBLE_TEMP_C..MAX_PLAUSIBLE_TEMP_C
      return if (plausible) celsius else null
   }
}
// ===== end PowerParsing =====
