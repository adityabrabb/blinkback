// =======================================================================
// RunCsvTest.kt
// Test-table record <-> cells: locale-proof numbers, sorted checks,
// empty cells for unknowns, and damaged rows rejected, not guessed.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.core.LockLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class RunCsvTest {
   private val run = TestRuns.LOCKED.copy(fps = 29.97)

   // --------------------------------------------------------------------
   // Cells in header order, checks sorted, '.' decimals even when the
   // phone's language uses commas.
   // --------------------------------------------------------------------
   @Test
   fun cellsAreLocaleProof() {
      val saved = Locale.getDefault()
      Locale.setDefault(Locale.GERMANY)
      try {
         val f = RunCsv.toFields(run)
         assertEquals(RunCsv.HEADER.size, f.size)
         assertEquals("1.50", f[3])
         assertEquals("BLINK|POINT_SIZE|STEP_ASIDE", f[6])
         assertEquals("30.0", f[7])
         assertEquals("31.5", f[10])
      } finally {
         Locale.setDefault(saved)
      }
   }

   // --------------------------------------------------------------------
   // An empty-room control run: unknowns are empty cells and come back
   // as null.
   // --------------------------------------------------------------------
   @Test
   fun unknownsAreEmpty() {
      val control = TestRuns.LOCKED.copy(
         target = "none", distanceM = null, result = LockLevel.NONE,
         checksPassed = emptySet(), fps = null, batteryStart = null,
         tempEndC = null,
      )
      val f = RunCsv.toFields(control)
      assertEquals("", f[3])
      assertEquals("", f[6])
      assertEquals("", f[7])
      assertEquals(control, RunCsv.fromFields(f))
   }

   // --------------------------------------------------------------------
   // Wrong cell count or unparsable cells reject the row.
   // --------------------------------------------------------------------
   @Test
   fun damagedRowsRejected() {
      val good = RunCsv.toFields(run)
      fun broken(col: Int, text: String) =
         RunCsv.fromFields(good.toMutableList().also { it[col] = text })
      assertNull(RunCsv.fromFields(good.dropLast(1)))
      assertNull("time", broken(1, "x"))
      assertNull("lighting", broken(4, "DIM"))
      assertNull("checks", broken(6, "X"))
      assertNull("fps", broken(7, "?"))
      assertNull("battery", broken(8, "1.5"))
   }

}
// ===== end RunCsvTest =====
