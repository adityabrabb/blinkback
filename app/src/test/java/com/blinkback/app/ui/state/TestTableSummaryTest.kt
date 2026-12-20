// =======================================================================
// TestTableSummaryTest.kt
// Scoring against the kill-test bar: only dimmed camera runs at the
// distance count, LENS_LIKE is not a lock, too few runs is never a
// pass, and empty-room locks are false.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.LockLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class TestTableSummaryTest {

   // --------------------------------------------------------------------
   // n camera runs at a distance, lights dimmed, the first hits locked.
   // --------------------------------------------------------------------
   private fun cameraRuns(n: Int, hits: Int, distanceM: Float) =
      (0 until n).map { i ->
         val level = if (i < hits) LockLevel.LOCKED else LockLevel.NONE
         TestRun(i + 1, true, "Charger cam", distanceM, false, level, null)
      }

   // --------------------------------------------------------------------
   // n empty-room runs, the first falseLocks of them locked.
   // --------------------------------------------------------------------
   private fun emptyRuns(n: Int, falseLocks: Int) = (0 until n).map { i ->
      val level = if (i < falseLocks) LockLevel.LOCKED else LockLevel.NONE
      TestRun(i + 1, false, "Empty room", 0f, false, level, null)
   }

   // --------------------------------------------------------------------
   // 8 of 10 passes the near bar; 7 of 10 misses.
   // --------------------------------------------------------------------
   @Test
   fun nearBarEdge() {
      val pass = TestTableSummary.lockLine(cameraRuns(10, 8, 1f), 1f, 8)
      assertEquals(BarStatus.PASS, pass.status)
      assertEquals(8, pass.count)
      val miss = TestTableSummary.lockLine(cameraRuns(10, 7, 1f), 1f, 8)
      assertEquals(BarStatus.MISS, miss.status)
   }

   // --------------------------------------------------------------------
   // Three of three is too few runs, not a pass.
   // --------------------------------------------------------------------
   @Test
   fun tooFewRuns() {
      val line = TestTableSummary.lockLine(cameraRuns(3, 3, 1f), 1f, 8)
      assertEquals(BarStatus.TOO_FEW_RUNS, line.status)
   }

   // --------------------------------------------------------------------
   // Lights-on runs, other distances and LENS_LIKE results don't count.
   // --------------------------------------------------------------------
   @Test
   fun onlyQualifyingRunsCount() {
      val runs = cameraRuns(10, 10, 2f) +
         cameraRuns(5, 5, 1f).map { it.copy(lightsOn = true) } +
         cameraRuns(2, 0, 2f).map { it.copy(result = LockLevel.LENS_LIKE) }
      val line = TestTableSummary.lockLine(runs, 2f, 6)
      assertEquals(12, line.runs)
      assertEquals(10, line.count)
      assertEquals("Locks at 2 m, lights dimmed", line.label)
   }

   // --------------------------------------------------------------------
   // One false lock in 10 empty rooms passes; two misses.
   // --------------------------------------------------------------------
   @Test
   fun falseLocks() {
      val ok = TestTableSummary.falseLockLine(emptyRuns(10, 1))
      assertEquals(BarStatus.PASS, ok.status)
      val bad = TestTableSummary.falseLockLine(emptyRuns(10, 2))
      assertEquals(BarStatus.MISS, bad.status)
      assertEquals(2, bad.count)
   }

   // --------------------------------------------------------------------
   // No runs at all: three lines, all waiting for runs.
   // --------------------------------------------------------------------
   @Test
   fun emptyTable() {
      val lines = TestTableSummary.lines(emptyList())
      assertEquals(3, lines.size)
      lines.forEach { assertEquals(BarStatus.TOO_FEW_RUNS, it.status) }
   }

   // --------------------------------------------------------------------
   // Row cells: distances, times, and results in words.
   // --------------------------------------------------------------------
   @Test
   fun runWords() {
      assertEquals("1 m", TestRunWords.metres(1f))
      assertEquals("1.5 m", TestRunWords.metres(1.5f))
      assertEquals("-", TestRunWords.metres(Float.NaN))
      val run = cameraRuns(1, 0, 2f).single()
      assertEquals("Miss", TestRunWords.result(run))
      assertEquals("-", TestRunWords.time(run))
      assertEquals("2.4 s", TestRunWords.time(run.copy(secondsToLock = 2.4f)))
      val falseLock = emptyRuns(1, 1).single()
      assertEquals("False alarm", TestRunWords.result(falseLock))
      assertEquals("-", TestRunWords.distance(falseLock))
      val seventh = falseLock.copy(number = 7)
      assertEquals("#07  Empty room", TestRunWords.title(seventh))
   }

   // --------------------------------------------------------------------
   // Distances just under or over a whole metre round to it, so a run
   // counted towards the 1 m bar also reads "1 m"; halves keep a digit.
   // --------------------------------------------------------------------
   @Test
   fun metresRoundToNearestWhole() {
      assertEquals("1 m", TestRunWords.metres(0.98f))
      assertEquals("2 m", TestRunWords.metres(1.97f))
      assertEquals("1 m", TestRunWords.metres(1.03f))
      assertEquals("0 m", TestRunWords.metres(0f))
      assertEquals("0.9 m", TestRunWords.metres(0.9f))
      assertEquals("-", TestRunWords.metres(-0.5f))
   }
}
// ===== end TestTableSummaryTest =====
