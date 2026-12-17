// =======================================================================
// RunLogger.kt
// Keeps the public test table in filesDir/runs.csv: appends one row per
// test run and reads the table back for the TestTable screen. Rows are
// only ever added, so a miss cannot be quietly edited away. Plain
// java.io: no Android, so it runs in JVM tests on a temp folder.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.telemetry.TelemetryConstants.CSV_LINE_END
import com.blinkback.app.telemetry.TelemetryConstants.RUNS_FILE
import com.blinkback.app.telemetry.TelemetryConstants.RUN_ID_DIGITS
import com.blinkback.app.telemetry.TelemetryConstants.RUN_ID_PREFIX
import java.io.File
import java.io.IOException

// -----------------------------------------------------------------------
// The test table file.
//   filesDir   the app's private files folder (Context.filesDir)
// -----------------------------------------------------------------------
class RunLogger(filesDir: File) {
   val file = File(filesDir, RUNS_FILE)

   // --------------------------------------------------------------------
   // Side effect: appends one run, writing the header first when the
   // file is new or empty. Returns false when storage fails.
   // --------------------------------------------------------------------
   @Synchronized
   fun append(record: RunRecord): Boolean = try {
      file.parentFile?.mkdirs()
      val header = if (file.length() == 0L) headerLine() else ""
      val row = CsvFormat.row(RunCsv.toFields(record)) + CSV_LINE_END
      file.appendText(header + row, Charsets.UTF_8)
      true
   } catch (e: IOException) {
      false
   } catch (e: SecurityException) {
      false
   }

   // --------------------------------------------------------------------
   // Every readable run, oldest first. Damaged rows are skipped; a
   // missing or unreadable file gives an empty table.
   // --------------------------------------------------------------------
   @Synchronized
   fun readAll(): List<RunRecord> = rows().mapNotNull { RunCsv.fromFields(it) }

   // --------------------------------------------------------------------
   // The id for the next run, e.g. "run-008" after seven rows. Damaged
   // rows count too, so an id is never handed out twice.
   // --------------------------------------------------------------------
   @Synchronized
   fun nextRunId(): String {
      val n = rows().size + 1
      return RUN_ID_PREFIX + n.toString().padStart(RUN_ID_DIGITS, '0')
   }

   // --------------------------------------------------------------------
   // The parsed data rows (header removed), or empty when the file is
   // missing or unreadable.
   // --------------------------------------------------------------------
   private fun rows(): List<List<String>> {
      if (!file.exists()) return emptyList()
      val text = try {
         file.readText(Charsets.UTF_8)
      } catch (e: IOException) {
         return emptyList()
      }
      return CsvFormat.parse(text).filter { it != RunCsv.HEADER }
   }

   // --------------------------------------------------------------------
   // The header row with its line end.
   // --------------------------------------------------------------------
   private fun headerLine(): String =
      CsvFormat.row(RunCsv.HEADER) + CSV_LINE_END
}
// ===== end RunLogger =====
