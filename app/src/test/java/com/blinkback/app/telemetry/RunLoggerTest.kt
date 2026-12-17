// =======================================================================
// RunLoggerTest.kt
// The runs.csv file: header once, append-only, damaged rows skipped,
// ids never reused, storage failures reported, not thrown.
// =======================================================================
package com.blinkback.app.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RunLoggerTest {
   @get:Rule
   val tmp = TemporaryFolder()

   private val run = TestRuns.LOCKED

   // --------------------------------------------------------------------
   // Two runs written and read back; header written once.
   // --------------------------------------------------------------------
   @Test
   fun appendAndRead() {
      val log = RunLogger(tmp.root)
      assertEquals("run-001", log.nextRunId())
      val second = run.copy(runId = "run-002", notes = "multi\nline, note")
      assertTrue(log.append(run))
      assertTrue(log.append(second))
      val back = log.readAll()
      assertEquals(listOf(run, second), back)
      val text = log.file.readText()
      val headers = Regex("^run_id,", RegexOption.MULTILINE).findAll(text)
      assertEquals(1, headers.count())
      assertEquals("run-003", log.nextRunId())
   }

   // --------------------------------------------------------------------
   // A damaged row is skipped on read but still uses up its id.
   // --------------------------------------------------------------------
   @Test
   fun damagedRowSkippedButCounted() {
      val log = RunLogger(tmp.root)
      log.append(run)
      log.file.appendText("garbage,row\n")
      assertEquals(1, log.readAll().size)
      assertEquals("run-003", log.nextRunId())
   }

   // --------------------------------------------------------------------
   // No file: empty table. Files folder blocked: append says false.
   // --------------------------------------------------------------------
   @Test
   fun missingAndBlocked() {
      assertTrue(RunLogger(tmp.root).readAll().isEmpty())
      val blocked = RunLogger(tmp.newFile("blocked"))
      assertFalse(blocked.append(run))
      assertTrue(blocked.readAll().isEmpty())
   }
}
// ===== end RunLoggerTest =====
