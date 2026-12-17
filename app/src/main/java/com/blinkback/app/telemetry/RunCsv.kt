// =======================================================================
// RunCsv.kt
// Maps a RunRecord to the columns of the public test table and back.
// Times are ISO-8601 UTC and numbers use '.' decimals whatever the
// phone's language, so the table opens the same in any spreadsheet.
// Pure, no I/O.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.core.Check
import com.blinkback.app.core.LockLevel
import com.blinkback.app.telemetry.TelemetryConstants.CHECK_SEPARATOR
import com.blinkback.app.telemetry.TelemetryConstants.DISTANCE_FORMAT
import com.blinkback.app.telemetry.TelemetryConstants.FPS_FORMAT
import com.blinkback.app.telemetry.TelemetryConstants.TEMP_FORMAT
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Locale

// -----------------------------------------------------------------------
// Column order and conversions for runs.csv.
// -----------------------------------------------------------------------
object RunCsv {

   // ----- The table's columns, in file order. The header is their
   // ----- names in lower case.
   private enum class Col {
      RUN_ID, TIME, TARGET, DISTANCE_M, LIGHTING, RESULT, CHECKS_PASSED,
      FPS, BATTERY_START, BATTERY_END, TEMP_START_C, TEMP_END_C, NOTES,
      SECONDS_TO_LOCK,
   }

   val HEADER: List<String> =
      Col.entries.map { it.name.lowercase(Locale.ROOT) }

   // --------------------------------------------------------------------
   // The record's cells in HEADER order, unescaped.
   // --------------------------------------------------------------------
   fun toFields(r: RunRecord): List<String> = Col.entries.map { cell(r, it) }

   // --------------------------------------------------------------------
   // A record from one parsed row, or null when the row has the wrong
   // number of cells or a cell that does not parse (a hand-edited or
   // damaged row is skipped, not guessed at).
   // --------------------------------------------------------------------
   fun fromFields(f: List<String>): RunRecord? {
      if (f.size != Col.entries.size) return null
      fun at(c: Col) = f[c.ordinal]
      return try {
         RunRecord(
            runId = at(Col.RUN_ID),
            timeMs = Instant.parse(at(Col.TIME)).toEpochMilli(),
            target = at(Col.TARGET),
            distanceM = at(Col.DISTANCE_M).ifEmpty { null }?.toFloat(),
            lighting = Lighting.valueOf(at(Col.LIGHTING)),
            result = LockLevel.valueOf(at(Col.RESULT)),
            checksPassed = checks(at(Col.CHECKS_PASSED)),
            fps = at(Col.FPS).ifEmpty { null }?.toDouble(),
            batteryStart = at(Col.BATTERY_START).ifEmpty { null }?.toInt(),
            batteryEnd = at(Col.BATTERY_END).ifEmpty { null }?.toInt(),
            tempStartC = at(Col.TEMP_START_C).ifEmpty { null }?.toFloat(),
            tempEndC = at(Col.TEMP_END_C).ifEmpty { null }?.toFloat(),
            notes = at(Col.NOTES),
            secondsToLock =
               at(Col.SECONDS_TO_LOCK).ifEmpty { null }?.toFloat(),
         )
      } catch (e: IllegalArgumentException) {
         null   // NumberFormatException and bad enum names land here
      } catch (e: DateTimeParseException) {
         null
      }
   }

   // --------------------------------------------------------------------
   // One cell's text. Unknown values are empty cells, never zeros that
   // would look measured.
   // --------------------------------------------------------------------
   private fun cell(r: RunRecord, col: Col): String = when (col) {
      Col.RUN_ID -> r.runId
      Col.TIME -> Instant.ofEpochMilli(r.timeMs).toString()
      Col.TARGET -> r.target
      Col.DISTANCE_M -> num(DISTANCE_FORMAT, r.distanceM)
      Col.LIGHTING -> r.lighting.name
      Col.RESULT -> r.result.name
      Col.CHECKS_PASSED -> r.checksPassed.sortedBy { it.ordinal }
         .joinToString(CHECK_SEPARATOR) { it.name }
      Col.FPS -> num(FPS_FORMAT, r.fps)
      Col.BATTERY_START -> r.batteryStart?.toString().orEmpty()
      Col.BATTERY_END -> r.batteryEnd?.toString().orEmpty()
      Col.TEMP_START_C -> num(TEMP_FORMAT, r.tempStartC)
      Col.TEMP_END_C -> num(TEMP_FORMAT, r.tempEndC)
      Col.NOTES -> r.notes
      Col.SECONDS_TO_LOCK -> num(FPS_FORMAT, r.secondsToLock)
   }

   // --------------------------------------------------------------------
   // The set of checks in a "BLINK|POINT_SIZE" cell. An unknown name
   // throws, so the whole row is rejected rather than half-read.
   // --------------------------------------------------------------------
   private fun checks(cell: String): Set<Check> =
      if (cell.isEmpty()) emptySet()
      else cell.split(CHECK_SEPARATOR).map { Check.valueOf(it) }.toSet()

   // --------------------------------------------------------------------
   // A number with '.' decimals whatever the phone's locale; empty for
   // null.
   // --------------------------------------------------------------------
   private fun num(format: String, value: Number?): String =
      if (value == null) ""
      else String.format(Locale.ROOT, format, value.toDouble())
}
// ===== end RunCsv =====
