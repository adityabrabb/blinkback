// =======================================================================
// VerdictSections.kt
// The verdict's lists: find cards, check rows, spot rows and the
// by-hand list. Each row puts its status in words, never colour alone.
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
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.ui.components.RingStyle
import com.blinkback.app.ui.components.RuledPanel
import com.blinkback.app.ui.components.StampKind
import com.blinkback.app.ui.components.StampTag
import com.blinkback.app.ui.components.stampFor
import com.blinkback.app.ui.state.CheckLine
import com.blinkback.app.ui.state.FindLine
import com.blinkback.app.ui.state.SpotLine
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// One find: rule and stamp in the level's ring colour, the judge's
// sentence, and the checks it passed.
// -----------------------------------------------------------------------
@Composable
fun FindCard(find: FindLine) {
   val rule = RingStyle.of(find.level).color
   RuledPanel(rule, Modifier.semantics(mergeDescendants = true) {}) {
      StampTag(find.tag, stampFor(find.level))
      BasicText(find.summary, style = TextStyles.BODY)
      if (find.passed.isNotEmpty()) {
         BasicText(
            "Passed: " + find.passed.joinToString(" · "),
            style = TextStyles.BODY_DIM,
         )
      }
   }
}

// -----------------------------------------------------------------------
// One check row: name, RAN / SKIPPED / NOT ON THIS PHONE, and why.
// -----------------------------------------------------------------------
@Composable
fun CheckRow(line: CheckLine) {
   val kind = if (line.status == CheckStatus.RAN) StampKind.HALDI
   else StampKind.OUTLINE
   StatusRow(line.name, line.statusText, kind, line.reason)
}

// -----------------------------------------------------------------------
// One spot row: the place and what happened there. A find and a
// lens-like spot use their lock level's stamp (stampFor), so they look
// the same as on the rings; a clear spot is haldi good news.
// -----------------------------------------------------------------------
@Composable
fun SpotRow(line: SpotLine) {
   val kind = when (line.outcome) {
      StepOutcome.FOUND -> StampKind.SINDOOR
      StepOutcome.LENS_LIKE -> stampFor(LockLevel.LENS_LIKE)
      StepOutcome.CLEAR -> StampKind.HALDI
      StepOutcome.SKIPPED, StepOutcome.PENDING -> StampKind.OUTLINE
   }
   StatusRow(line.label, line.outcomeText, kind, line.note)
}

// -----------------------------------------------------------------------
// The things a phone cannot check, as a numbered list.
// -----------------------------------------------------------------------
@Composable
fun ByHandList(items: List<String>) {
   items.forEachIndexed { i, text ->
      Row(horizontalArrangement = Arrangement.spacedBy(Space.S)) {
         BasicText("${i + 1}.", style = TextStyles.KICKER)
         BasicText(text, style = TextStyles.BODY)
      }
   }
}

// -----------------------------------------------------------------------
// Shared row: title and stamp on one line, a dim note under them. The
// row is merged so TalkBack reads it as one sentence.
// -----------------------------------------------------------------------
@Composable
private fun StatusRow(
   title: String,
   tag: String,
   kind: StampKind,
   note: String,
) {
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
         BasicText(title, Modifier.weight(1f), TextStyles.BODY)
         StampTag(tag, kind, tilted = false)
      }
      if (note.isNotBlank()) {
         BasicText(note, style = TextStyles.BODY_DIM)
      }
   }
}
// ===== end VerdictSections =====
