// =======================================================================
// TestTableScreen.kt
// The public test table: the pass bar fixed before testing, how the
// runs score against it, then every run, misses and false locks
// included. Stateless: draws TestTableState and calls TestTableActions.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.PosterButton
import com.blinkback.app.ui.components.PosterFrame
import com.blinkback.app.ui.components.RuledPanel
import com.blinkback.app.ui.components.SectionHeading
import com.blinkback.app.ui.components.StampKind
import com.blinkback.app.ui.components.StampTag
import com.blinkback.app.ui.state.BarLine
import com.blinkback.app.ui.state.BarStatus
import com.blinkback.app.ui.state.TestRun
import com.blinkback.app.ui.state.TestRunWords
import com.blinkback.app.ui.state.TestTableActions
import com.blinkback.app.ui.state.TestTableState
import com.blinkback.app.ui.state.TestTableSummary
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The test table screen.
// -----------------------------------------------------------------------
@Composable
fun TestTableScreen(state: TestTableState, actions: TestTableActions) {
   PosterFrame(kicker = "Case log · test table") {
      BasicText(
         "Every run.\nMisses too.",
         style = TextStyles.HERO,
         modifier = Modifier.semantics { heading() },
      )
      BasicText(
         "Bar fixed before testing. Published pass or miss.",
         style = TextStyles.BODY_DIM,
      )
      TestTableSummary.lines(state.runs).forEach { BarCard(it) }
      SectionHeading("Runs (${state.runs.size})")
      if (state.runs.isEmpty()) {
         BasicText("No runs logged yet.", style = TextStyles.BODY)
      }
      state.runs.forEach { RunRow(it) }
      PosterButton(
         "Back", actions.onBack, Modifier.fillMaxWidth(),
         kind = ButtonKind.GHOST,
      )
   }
}

// -----------------------------------------------------------------------
// One bar line: the score big, the target small, the status stamped.
// -----------------------------------------------------------------------
@Composable
private fun BarCard(line: BarLine) {
   val (rule, kind) = when (line.status) {
      BarStatus.PASS -> Pair(Palette.FIROZI, StampKind.GOOD)
      BarStatus.MISS -> Pair(Palette.RANI, StampKind.LENS)
      BarStatus.TOO_FEW_RUNS -> Pair(Palette.GENDA, StampKind.NOTE)
   }
   RuledPanel(rule, Modifier.semantics(mergeDescendants = true) {}) {
      BasicText(line.label, style = TextStyles.PAPER_BODY)
      Row(
         verticalAlignment = Alignment.CenterVertically,
         horizontalArrangement = Arrangement.spacedBy(Space.M),
      ) {
         BasicText(
            "${line.count} / ${line.runs}", style = TextStyles.PAPER_TITLE,
         )
         StampTag(line.status.text, kind)
      }
      BasicText(line.target, style = TextStyles.PAPER_DIM)
   }
}

// -----------------------------------------------------------------------
// One run on two lines: number, setup and result stamp; then distance,
// lights and time to lock in mono.
// -----------------------------------------------------------------------
@Composable
private fun RunRow(run: TestRun) {
   val kind = if (TestRunWords.isGood(run)) StampKind.GOOD
   else StampKind.LENS
   Column(
      Modifier
         .fillMaxWidth()
         .semantics(mergeDescendants = true) {},
      verticalArrangement = Arrangement.spacedBy(Space.XS),
   ) {
      Row(
         Modifier.fillMaxWidth(),
         verticalAlignment = Alignment.CenterVertically,
         horizontalArrangement = Arrangement.spacedBy(Space.S),
      ) {
         BasicText(
            TestRunWords.title(run),
            Modifier.weight(1f),
            TextStyles.BODY,
         )
         StampTag(TestRunWords.result(run), kind, tilted = false)
      }
      BasicText(
         "${TestRunWords.distance(run)} · lights " +
            "${TestRunWords.lights(run)} · lock ${TestRunWords.time(run)}",
         style = TextStyles.READING.copy(color = Palette.MIST),
      )
   }
}
// ===== end TestTableScreen =====
