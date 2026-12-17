// =======================================================================
// TestTableSummary.kt
// Scores the test table against the kill-test bar fixed in advance:
// 8 of 10 locks at 1 m and 6 of 10 at 2 m with the lights dimmed, and
// at most 1 false lock in 10 sweeps of a room with no camera. Only a
// LOCKED or CONFIRMED result counts as a lock; LENS_LIKE does not.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.ui.UiConstants
import kotlin.math.abs

// -----------------------------------------------------------------------
// Where a bar line stands. Fewer runs than the bar asks for is its own
// state, so a lucky 3 of 3 is never shown as a pass.
// -----------------------------------------------------------------------
enum class BarStatus(val text: String) {
   PASS("PASS"),
   MISS("MISS"),
   TOO_FEW_RUNS("NEEDS MORE RUNS"),
}

// -----------------------------------------------------------------------
//   label     what the line measures
//   count     locks (or false locks) seen
//   runs      runs that qualify for this line
//   target    the bar in words, e.g. "need 8 of 10"
//   status    pass, miss or too few runs
// -----------------------------------------------------------------------
data class BarLine(
   val label: String,
   val count: Int,
   val runs: Int,
   val target: String,
   val status: BarStatus,
)

// -----------------------------------------------------------------------
// Pure scoring of a run list.
// -----------------------------------------------------------------------
object TestTableSummary {

   // --------------------------------------------------------------------
   // The three bar lines: near locks, far locks, false locks.
   // --------------------------------------------------------------------
   fun lines(runs: List<TestRun>): List<BarLine> = listOf(
      lockLine(runs, UiConstants.BAR_NEAR_M, UiConstants.BAR_NEAR_HITS),
      lockLine(runs, UiConstants.BAR_FAR_M, UiConstants.BAR_FAR_HITS),
      falseLockLine(runs),
   )

   // --------------------------------------------------------------------
   // Locks among dimmed-light camera runs at one distance. A bar of k in
   // 10 scales to more runs: hits * 10 >= k * runs.
   // --------------------------------------------------------------------
   fun lockLine(runs: List<TestRun>, distanceM: Float, need: Int):
      BarLine {
      val qualifying = runs.filter {
         it.hasCamera && !it.lightsOn &&
            abs(it.distanceM - distanceM) < UiConstants.DISTANCE_MATCH_M
      }
      val hits = qualifying.count { LevelWords.isCamera(it.result) }
      val n = qualifying.size
      val status = when {
         n < UiConstants.BAR_RUNS -> BarStatus.TOO_FEW_RUNS
         hits * UiConstants.BAR_RUNS >= need * n -> BarStatus.PASS
         else -> BarStatus.MISS
      }
      val where = TestRunWords.metres(distanceM)
      return BarLine(
         label = "Locks at $where, lights dimmed",
         count = hits,
         runs = n,
         target = "need $need of ${UiConstants.BAR_RUNS}",
         status = status,
      )
   }

   // --------------------------------------------------------------------
   // Locks reported in rooms with no camera: every one is false.
   // --------------------------------------------------------------------
   fun falseLockLine(runs: List<TestRun>): BarLine {
      val empty = runs.filter { !it.hasCamera }
      val falseLocks = empty.count { LevelWords.isCamera(it.result) }
      val n = empty.size
      val max = UiConstants.BAR_MAX_FALSE_LOCKS
      val status = when {
         n < UiConstants.BAR_RUNS -> BarStatus.TOO_FEW_RUNS
         falseLocks * UiConstants.BAR_RUNS <= max * n -> BarStatus.PASS
         else -> BarStatus.MISS
      }
      return BarLine(
         label = "False locks, room with no camera",
         count = falseLocks,
         runs = n,
         target = "at most $max in ${UiConstants.BAR_RUNS}",
         status = status,
      )
   }
}
// ===== end TestTableSummary =====
