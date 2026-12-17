// =======================================================================
// SweepLog.kt
// Append-only log of every planner decision for one sweep, as JSON
// Lines in filesDir/logs/sweep-<startMs>.jsonl. It is the agent step
// log reviewers read, and the sweep record a warden can share. Lines
// are only ever added, never rewritten. Plain java.io: no Android.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.sweep.SweepConstants.LOG_DIR
import com.blinkback.app.sweep.SweepConstants.LOG_LINE_END
import com.blinkback.app.sweep.SweepConstants.LOG_PREFIX
import com.blinkback.app.sweep.SweepConstants.LOG_SUFFIX
import java.io.File
import java.io.IOException

// -----------------------------------------------------------------------
// One sweep's log file.
//   filesDir      the app's private files folder (Context.filesDir)
//   sweepStartMs  phone-clock start of the sweep; names the file
// -----------------------------------------------------------------------
class SweepLog(filesDir: File, sweepStartMs: Long) {
   val file = File(
      File(filesDir, LOG_DIR),
      "$LOG_PREFIX$sweepStartMs$LOG_SUFFIX",
   )

   // ----- Decisions already written, so appendNew skips them.
   private var written = 0

   // --------------------------------------------------------------------
   // Side effect: appends one decision line. Returns false (and keeps
   // the sweep running) when storage fails.
   // --------------------------------------------------------------------
   @Synchronized
   fun append(timeMs: Long, step: AgentStep): Boolean =
      write(SweepLogFormat.line(timeMs, step) + LOG_LINE_END)

   // --------------------------------------------------------------------
   // Side effect: appends the decisions of a planner log that are not
   // written yet, all stamped timeMs. Lets the caller pass the whole
   // PlannerState.log after each event without tracking positions.
   // --------------------------------------------------------------------
   @Synchronized
   fun appendNew(timeMs: Long, log: List<AgentStep>): Boolean {
      if (written >= log.size) return true
      val text = log.subList(written, log.size).joinToString("") {
         SweepLogFormat.line(timeMs, it) + LOG_LINE_END
      }
      val ok = write(text)
      if (ok) written = log.size
      return ok
   }

   // --------------------------------------------------------------------
   // The log's lines as stored, or empty when missing or unreadable.
   // --------------------------------------------------------------------
   @Synchronized
   fun readLines(): List<String> = try {
      if (file.exists()) file.readLines(Charsets.UTF_8) else emptyList()
   } catch (e: IOException) {
      emptyList()
   }

   // --------------------------------------------------------------------
   // Side effect: creates the logs folder and appends text in UTF-8.
   // --------------------------------------------------------------------
   private fun write(text: String): Boolean = try {
      file.parentFile?.mkdirs()
      file.appendText(text, Charsets.UTF_8)
      true
   } catch (e: IOException) {
      false
   } catch (e: SecurityException) {
      false
   }
}
// ===== end SweepLog =====
