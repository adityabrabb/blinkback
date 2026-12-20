// =======================================================================
// TestTableScreen.kt
// The public test table: the pass bar fixed before testing, how the
// runs score against it, then every run, misses and false alarms
// included. Stateless: draws TestTableState and calls TestTableActions.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blinkback.app.ui.components.AppButton
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.GroupOf
import com.blinkback.app.ui.components.GroupRow
import com.blinkback.app.ui.components.Page
import com.blinkback.app.ui.components.SectionHeading
import com.blinkback.app.ui.components.Tone
import com.blinkback.app.ui.state.BarLine
import com.blinkback.app.ui.state.BarStatus
import com.blinkback.app.ui.state.TestRun
import com.blinkback.app.ui.state.TestRunWords
import com.blinkback.app.ui.state.TestTableActions
import com.blinkback.app.ui.state.TestTableState
import com.blinkback.app.ui.state.TestTableSummary
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The test table screen.
// -----------------------------------------------------------------------
@Composable
fun TestTableScreen(state: TestTableState, actions: TestTableActions) {
   Page(
      title = "Test results",
      subtitle = "Every run, misses included. The targets were set before " +
         "testing.",
   ) {
      GroupOf(TestTableSummary.lines(state.runs)) { BarRow(it) }
      SectionHeading("Runs (${state.runs.size})")
      if (state.runs.isEmpty()) {
         BasicText(
            "No runs yet.", Modifier.padding(horizontal = Space.S),
            TextStyles.BODY_SOFT,
         )
      }
      GroupOf(state.runs) { RunRow(it) }
      AppButton(
         "Back", actions.onBack, Modifier.fillMaxWidth(), ButtonKind.QUIET,
      )
   }
}

// -----------------------------------------------------------------------
// One target: what it measures, the score so far, and the bar.
// -----------------------------------------------------------------------
@Composable
private fun BarRow(line: BarLine) {
   val tone = when (line.status) {
      BarStatus.PASS -> Tone.GOOD
      BarStatus.MISS -> Tone.LENS
      BarStatus.TOO_FEW_RUNS -> Tone.CHECK
   }
   GroupRow(
      line.label, line.status.text, tone,
      "${line.count} of ${line.runs} so far, ${line.target}",
   )
}

// -----------------------------------------------------------------------
// One run: number, setup and result, then distance, lights and time.
// -----------------------------------------------------------------------
@Composable
private fun RunRow(run: TestRun) {
   GroupRow(
      TestRunWords.title(run), TestRunWords.result(run),
      if (TestRunWords.isGood(run)) Tone.GOOD else Tone.LENS,
      TestRunWords.details(run),
   )
}
// ===== end TestTableScreen =====
