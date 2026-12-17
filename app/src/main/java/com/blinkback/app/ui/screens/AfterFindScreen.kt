// =======================================================================
// AfterFindScreen.kt
// Right after a find: don't touch it, step out, call for help, then the
// steps in the safe order (staff last), and the signed evidence. The
// call buttons only ask the controller to open the dialer with the
// number; the user still presses call.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.NumberedStep
import com.blinkback.app.ui.components.PosterButton
import com.blinkback.app.ui.components.PosterFrame
import com.blinkback.app.ui.components.RuledPanel
import com.blinkback.app.ui.components.SectionHeading
import com.blinkback.app.ui.components.StampKind
import com.blinkback.app.ui.components.StampTag
import com.blinkback.app.ui.components.stampFor
import com.blinkback.app.ui.state.AfterFindActions
import com.blinkback.app.ui.state.AfterFindState
import com.blinkback.app.ui.state.LevelWords
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The after-find screen.
// -----------------------------------------------------------------------
@Composable
fun AfterFindScreen(state: AfterFindState, actions: AfterFindActions) {
   PosterFrame(kicker = "After a find") {
      StampTag(LevelWords.tag(state.level), stampFor(state.level))
      BasicText("At: ${state.where}", style = TextStyles.BODY)
      BasicText(
         buildAnnotatedString {
            withStyle(SpanStyle(color = Palette.RANI)) {
               append("DON'T TOUCH IT.\n")
            }
            append("STEP OUT OF ITS VIEW.")
         },
         style = TextStyles.HERO,
         modifier = Modifier.semantics { heading() },
      )
      CallButtons(actions)
      SectionHeading("In this order")
      state.steps.sortedBy { it.number }.forEach { step ->
         NumberedStep(step.number) {
            BasicText(step.english, style = TextStyles.BODY)
            if (step.hindi.isNotBlank()) {
               BasicText(step.hindi, style = TextStyles.HINDI)
            }
         }
      }
      Evidence(state, actions)
      PosterButton(
         "Back to result", actions.onBack, Modifier.fillMaxWidth(),
         kind = ButtonKind.GHOST,
      )
   }
}

// -----------------------------------------------------------------------
// The two helplines, side by side and large: 112 emergency, 181 women
// helpline. TalkBack hears what each number is for.
// -----------------------------------------------------------------------
@Composable
private fun CallButtons(actions: AfterFindActions) {
   Row(
      Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(Space.M),
   ) {
      PosterButton(
         "Call 112", actions.onCall112, Modifier.weight(1f),
         kind = ButtonKind.DANGER,
         description = "Call 112, emergency",
      )
      PosterButton(
         "Call 181", actions.onCall181, Modifier.weight(1f),
         kind = ButtonKind.DANGER,
         description = "Call 181, women helpline",
      )
   }
   BasicText(
      "112 emergency · 181 women helpline. Opens your dialer.",
      style = TextStyles.BODY_DIM,
   )
}

// -----------------------------------------------------------------------
// The evidence sheet: saved and signed (or not yet), with share and
// complaint-draft buttons.
// -----------------------------------------------------------------------
@Composable
private fun Evidence(state: AfterFindState, actions: AfterFindActions) {
   RuledPanel(rule = Palette.FIROZI) {
      BasicText(
         "EVIDENCE · SHA-256 · SIGNED ON THIS PHONE",
         style = TextStyles.KICKER.copy(color = Palette.FIROZI_DEEP),
      )
      if (state.evidenceSaved) {
         StampTag("EVIDENCE SAVED · SIGNED", StampKind.GOOD)
      } else {
         StampTag("EVIDENCE NOT SAVED YET", StampKind.OUTLINE)
      }
      BasicText(state.evidenceNote, style = TextStyles.TYPED)
      PosterButton(
         "Share evidence", actions.onShareEvidence, Modifier.fillMaxWidth(),
         enabled = state.evidenceSaved,
      )
      PosterButton(
         "View complaint draft", actions.onViewComplaint,
         Modifier.fillMaxWidth(), kind = ButtonKind.GHOST,
      )
   }
}
// ===== end AfterFindScreen =====
