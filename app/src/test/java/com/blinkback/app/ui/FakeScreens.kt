// =======================================================================
// FakeScreens.kt
// Screen states that have no core builder (after-find, test table), and
// the verdict states built through the real VerdictStateBuilder.
// =======================================================================
package com.blinkback.app.ui

import com.blinkback.app.core.LockLevel
import com.blinkback.app.evidence.SafetySteps
import com.blinkback.app.ui.state.AfterFindState
import com.blinkback.app.ui.state.AfterFindStep
import com.blinkback.app.ui.state.TestRun
import com.blinkback.app.ui.state.TestTableState
import com.blinkback.app.ui.state.VerdictState
import com.blinkback.app.ui.state.VerdictStateBuilder

// -----------------------------------------------------------------------
// Fixture factory for whole screens.
// -----------------------------------------------------------------------
object FakeScreens {

   // --------------------------------------------------------------------
   // Verdict with a confirmed camera and a lens-like spot.
   // --------------------------------------------------------------------
   fun verdictFound(): VerdictState =
      VerdictStateBuilder.build(FakeStates.verdictFound())

   // --------------------------------------------------------------------
   // Verdict whose only find is lens-like: no camera, check by hand.
   // --------------------------------------------------------------------
   fun verdictLensLike(): VerdictState {
      val found = FakeStates.verdictFound()
      val lensOnly = found.finds.filter { it.level == LockLevel.LENS_LIKE }
      return VerdictStateBuilder.build(found.copy(finds = lensOnly))
   }

   // --------------------------------------------------------------------
   // Verdict with nothing found and IR not possible on this phone.
   // --------------------------------------------------------------------
   fun verdictNone(): VerdictState =
      VerdictStateBuilder.build(FakeStates.verdictNone())

   // --------------------------------------------------------------------
   // After a confirmed find, using the evidence module's real steps.
   // --------------------------------------------------------------------
   fun afterFind(): AfterFindState = AfterFindState(
      level = LockLevel.CONFIRMED,
      where = "Charger left of the bed",
      steps = SafetySteps.ALL.map {
         AfterFindStep(it.order, it.english, it.hindi)
      },
      evidenceSaved = true,
      evidenceNote = "6 files on this phone, SHA-256 hashed and signed. " +
         "Nothing is shared until you choose.",
   )

   // --------------------------------------------------------------------
   // A kill-test table: 10 runs at 1 m (8 locks), 4 at 2 m, 3 empty
   // rooms with one false lock.
   // --------------------------------------------------------------------
   fun testTable(): TestTableState {
      val near = (1..10).map { i ->
         val level = when (i) {
            3 -> LockLevel.LENS_LIKE
            7 -> LockLevel.NONE
            4, 9 -> LockLevel.CONFIRMED
            else -> LockLevel.LOCKED
         }
         val time = if (level == LockLevel.LOCKED ||
            level == LockLevel.CONFIRMED) 2f + i * 0.3f else null
         TestRun(i, true, "Charger cam", 1f, false, level, time)
      }
      val far = (11..14).map { i ->
         val level = if (i % 2 == 0) LockLevel.LOCKED else LockLevel.NONE
         val time = if (level == LockLevel.LOCKED) 5.1f else null
         TestRun(i, true, "Charger cam", 2f, i == 14, level, time)
      }
      val empty = (15..17).map { i ->
         val level = if (i == 16) LockLevel.LOCKED else LockLevel.NONE
         TestRun(i, false, "Empty room", 0f, false, level, null)
      }
      return TestTableState(near + far + empty)
   }
}
// ===== end FakeScreens =====
