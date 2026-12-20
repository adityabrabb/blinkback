// =======================================================================
// TestRunWords.kt
// The cell text for one test-table row, so the table screen only lays
// text out and every number is formatted the same way.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.LockLevel
import com.blinkback.app.ui.UiConstants
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// Pure formatting for TestRun fields.
// -----------------------------------------------------------------------
object TestRunWords {

   // ----- Shown where a value does not apply (no lock, empty room).
   const val NONE = "-"

   // --------------------------------------------------------------------
   // A distance as "1 m" or "1.5 m", dropping a needless ".0". Rounds
   // to the nearest metre first, so 0.98 reads "1 m" like the 1 m bar
   // it counts towards. Bad values (NaN, negative) print as NONE.
   // --------------------------------------------------------------------
   fun metres(distanceM: Float): String {
      if (!distanceM.isFinite() || distanceM < 0f) return NONE
      val whole = distanceM.roundToInt()
      return if (abs(distanceM - whole) < UiConstants.DISTANCE_MATCH_M) {
         "$whole m"
      } else {
         "${"%.1f".format(Locale.ROOT, distanceM)} m"
      }
   }

   // --------------------------------------------------------------------
   // The row title, e.g. "#07  Charger cam". Digits stay Western in
   // every locale so run numbers match the published table.
   // --------------------------------------------------------------------
   fun title(run: TestRun): String =
      "#%02d  %s".format(Locale.ROOT, run.number, run.setup)

   // --------------------------------------------------------------------
   // The distance cell: empty-room runs have no distance.
   // --------------------------------------------------------------------
   fun distance(run: TestRun): String =
      if (run.hasCamera) metres(run.distanceM) else NONE

   // --------------------------------------------------------------------
   // The lights cell.
   // --------------------------------------------------------------------
   fun lights(run: TestRun): String =
      if (run.lightsOn) "on" else "dim"

   // --------------------------------------------------------------------
   // The result cell in words, so a miss reads "Miss", and a lock in an
   // empty room reads "False alarm" instead of looking like a success.
   // --------------------------------------------------------------------
   fun result(run: TestRun): String {
      val locked = LevelWords.isCamera(run.result)
      return when {
         !run.hasCamera && locked -> "False alarm"
         !run.hasCamera -> "Clear"
         run.result == LockLevel.LENS_LIKE -> "Check by hand"
         locked -> "Found"
         else -> "Miss"
      }
   }

   // --------------------------------------------------------------------
   // Seconds to first lock, e.g. "4.2 s", or NONE if it never locked.
   // --------------------------------------------------------------------
   fun time(run: TestRun): String {
      val s = run.secondsToLock ?: return NONE
      if (!s.isFinite() || s < 0f) return NONE
      return "${"%.1f".format(Locale.ROOT, s)} s"
   }

   // --------------------------------------------------------------------
   // The line under a run, e.g. "1 m, lights dim, found in 4.2 s". Parts
   // that do not apply are left out.
   // --------------------------------------------------------------------
   fun details(run: TestRun): String = listOfNotNull(
      distance(run).takeIf { it != NONE },
      "lights ${lights(run)}",
      time(run).takeIf { it != NONE }?.let { "found in $it" },
   ).joinToString(", ")

   // --------------------------------------------------------------------
   // True when the row is good news for the test: a lock on a camera, or
   // no lock in an empty room. Drives the row's tag, not only colour.
   // --------------------------------------------------------------------
   fun isGood(run: TestRun): Boolean =
      LevelWords.isCamera(run.result) == run.hasCamera
}
// ===== end TestRunWords =====
