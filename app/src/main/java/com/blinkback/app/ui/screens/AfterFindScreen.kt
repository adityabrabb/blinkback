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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blinkback.app.ui.components.AppButton
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.Group
import com.blinkback.app.ui.components.GroupLine
import com.blinkback.app.ui.components.GroupRow
import com.blinkback.app.ui.components.NumberedStep
import com.blinkback.app.ui.components.Page
import com.blinkback.app.ui.components.SectionHeading
import com.blinkback.app.ui.components.Tone
import com.blinkback.app.ui.state.AfterFindActions
import com.blinkback.app.ui.state.AfterFindState
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The after-find screen.
// -----------------------------------------------------------------------
@Composable
fun AfterFindScreen(state: AfterFindState, actions: AfterFindActions) {
   Page(
      title = "Don't touch it. Step out of its view.",
      subtitle = "Where: ${state.where}",
   ) {
      CallButtons(actions)
      SectionHeading("In this order")
      Group {
         state.steps.sortedBy { it.number }.forEachIndexed { i, step ->
            if (i > 0) GroupLine()
            NumberedStep(step.number) {
               BasicText(step.english, style = TextStyles.BODY)
               if (step.hindi.isNotBlank()) {
                  BasicText(step.hindi, style = TextStyles.HINDI)
               }
            }
         }
      }
      SectionHeading("Evidence")
      Evidence(state, actions)
      AppButton(
         "Back to result", actions.onBack, Modifier.fillMaxWidth(),
         ButtonKind.QUIET,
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
      horizontalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      AppButton(
         "Call 112", actions.onCall112, Modifier.weight(1f),
         ButtonKind.DANGER,
         description = "Call 112, emergency",
      )
      AppButton(
         "Call 181", actions.onCall181, Modifier.weight(1f),
         ButtonKind.DANGER,
         description = "Call 181, women helpline",
      )
   }
   BasicText(
      "112 is for emergencies, 181 is the women's helpline. Your dialer " +
         "opens first.",
      Modifier.padding(horizontal = Space.S),
      TextStyles.BODY_SOFT,
   )
}

// -----------------------------------------------------------------------
// The evidence: saved and signed (or not yet), with share and
// complaint-draft buttons.
// -----------------------------------------------------------------------
@Composable
private fun Evidence(state: AfterFindState, actions: AfterFindActions) {
   Group {
      GroupRow(
         "Photos and readings",
         if (state.evidenceSaved) "Saved and signed" else "Not saved yet",
         if (state.evidenceSaved) Tone.GOOD else Tone.CHECK,
         state.evidenceNote,
      )
   }
   AppButton(
      "Share evidence", actions.onShareEvidence, Modifier.fillMaxWidth(),
      enabled = state.evidenceSaved,
   )
   AppButton(
      "View complaint draft", actions.onViewComplaint,
      Modifier.fillMaxWidth(), ButtonKind.QUIET,
   )
}
// ===== end AfterFindScreen =====
