// =======================================================================
// VerdictSections.kt
// The verdict's rows: finds, checks, spots and the by-hand list. Each
// row puts its state in words, never colour alone.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.ui.components.Group
import com.blinkback.app.ui.components.GroupLine
import com.blinkback.app.ui.components.GroupOf
import com.blinkback.app.ui.components.GroupRow
import com.blinkback.app.ui.components.NumberedStep
import com.blinkback.app.ui.components.Tone
import com.blinkback.app.ui.components.toneFor
import com.blinkback.app.ui.state.CheckLine
import com.blinkback.app.ui.state.FindLine
import com.blinkback.app.ui.state.SpotLine
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// Every find. Glints that read exactly the same share one row with a
// count, so four alike do not fill the screen.
// -----------------------------------------------------------------------
@Composable
fun FindList(finds: List<FindLine>) {
   GroupOf(finds.groupingBy { it }.eachCount().toList()) { (find, count) ->
      val times = if (count > 1) "$count places" else ""
      GroupRow(
         find.tag, times, Tone.PLAIN,
         listOf(find.summary, passedText(find)).filter { it.isNotBlank() }
            .joinToString("\n\n"),
         titleInk = toneFor(find.level).ink,
      )
   }
}

// -----------------------------------------------------------------------
// The checks a find passed, as one line.
// -----------------------------------------------------------------------
private fun passedText(find: FindLine): String =
   if (find.passed.isEmpty()) ""
   else "Passed: " + find.passed.joinToString(", ") { name ->
      name.replaceFirstChar { it.lowercase() }
   }

// -----------------------------------------------------------------------
// Every check: done, skipped or not on this phone, and why.
// -----------------------------------------------------------------------
@Composable
fun CheckList(checks: List<CheckLine>) = GroupOf(checks) {
   val tone = if (it.status == CheckStatus.RAN) Tone.GOOD else Tone.CHECK
   GroupRow(it.name, it.statusText, tone, it.reason)
}

// -----------------------------------------------------------------------
// Every spot and what happened there.
// -----------------------------------------------------------------------
@Composable
fun SpotList(spots: List<SpotLine>) = GroupOf(spots) {
   GroupRow(it.label, it.outcomeText, spotTone(it.outcome))
}

// -----------------------------------------------------------------------
// A find is red, a glint to check is amber, a swept spot is sage.
// -----------------------------------------------------------------------
private fun spotTone(outcome: StepOutcome): Tone = when (outcome) {
   StepOutcome.FOUND -> Tone.LENS
   StepOutcome.LENS_LIKE -> Tone.CHECK
   StepOutcome.CLEAR -> Tone.GOOD
   StepOutcome.SKIPPED, StepOutcome.PENDING -> Tone.PLAIN
}

// -----------------------------------------------------------------------
// The things a phone cannot check, as a numbered list.
// -----------------------------------------------------------------------
@Composable
fun ByHandList(items: List<String>) {
   if (items.isEmpty()) return
   Group {
      items.forEachIndexed { i, text ->
         if (i > 0) GroupLine()
         NumberedStep(i + 1) { BasicText(text, style = TextStyles.BODY) }
      }
   }
}
// ===== end VerdictSections =====
