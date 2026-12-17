// =======================================================================
// SweepLogTest.kt
// The JSON-lines sweep log: exact line format, escaping of any reason
// text, the file's place under logs/, append-only writing, and storage
// failures that must not crash the sweep.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.RoomKind
import com.blinkback.app.core.Spot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SweepLogTest {
   @get:Rule
   val tmp = TemporaryFolder()

   private val step = AgentStep(
      seq = 2,
      stepIndex = 1,
      spot = Spot.SHOWER,
      event = PlanEvent.COVERAGE_REACHED,
      decision = Decision.NEXT_SPOT,
      reason = "next: shower",
   )

   // --------------------------------------------------------------------
   // The exact line for a typical decision.
   // --------------------------------------------------------------------
   @Test
   fun lineFormat() {
      assertEquals(
         "{\"time\":1734,\"seq\":2,\"step\":1,\"spot\":\"SHOWER\"," +
            "\"event\":\"COVERAGE_REACHED\",\"decision\":\"NEXT_SPOT\"," +
            "\"reason\":\"next: shower\"}",
         SweepLogFormat.line(1734L, step),
      )
   }

   // --------------------------------------------------------------------
   // No spot or event are JSON nulls, not the text "null".
   // --------------------------------------------------------------------
   @Test
   fun nullsAreJsonNull() {
      val line = SweepLogFormat.line(0L, step.copy(spot = null, event = null))
      assertTrue(line.contains("\"spot\":null,\"event\":null"))
   }

   // --------------------------------------------------------------------
   // Quotes, backslashes, line breaks and control characters are
   // escaped, so a reason can never split or break a line.
   // --------------------------------------------------------------------
   @Test
   fun escaping() {
      assertEquals(
         "\"a\\\"b\\\\c\\nd\\re\\tf\\u0001\"",
         SweepLogFormat.quoted("a\"b\\c\nd\re\tf\u0001"),
      )
      assertEquals("\"हिन्दी\"", SweepLogFormat.quoted("हिन्दी"))
   }

   // --------------------------------------------------------------------
   // The file lives at logs/sweep-<start>.jsonl and only grows.
   // --------------------------------------------------------------------
   @Test
   fun appendsUnderLogs() {
      val log = SweepLog(tmp.root, 99L)
      assertEquals("logs", log.file.parentFile!!.name)
      assertEquals("sweep-99.jsonl", log.file.name)
      assertTrue(log.append(1L, step))
      assertTrue(log.append(2L, step))
      val lines = log.readLines()
      assertEquals(2, lines.size)
      assertTrue(lines[1].startsWith("{\"time\":2,"))
   }

   // --------------------------------------------------------------------
   // appendNew writes each planner decision exactly once.
   // --------------------------------------------------------------------
   @Test
   fun appendNewSkipsWritten() {
      val log = SweepLog(tmp.root, 1L)
      var s = SpotPlanner.start(RoomKind.WASHROOM)
      assertTrue(log.appendNew(10L, s.log))
      s = SpotPlanner.advance(s, PlanEvent.TOO_FAST)
      s = SpotPlanner.advance(s, PlanEvent.COVERAGE_REACHED)
      assertTrue(log.appendNew(20L, s.log))
      assertTrue(log.appendNew(30L, s.log))
      val lines = log.readLines()
      assertEquals(3, lines.size)
      assertTrue(lines[2].contains("\"decision\":\"NEXT_SPOT\""))
   }

   // --------------------------------------------------------------------
   // A files folder that is really a file: writes fail softly.
   // --------------------------------------------------------------------
   @Test
   fun storageFailureReturnsFalse() {
      val notADir = tmp.newFile("blocked")
      val log = SweepLog(notADir, 1L)
      assertFalse(log.append(0L, step))
      assertTrue(log.readLines().isEmpty())
   }
}
// ===== end SweepLogTest =====
