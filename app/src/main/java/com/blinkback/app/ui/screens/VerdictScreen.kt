// =======================================================================
// VerdictScreen.kt
// The end-of-sweep result. It never says "room safe": the title says
// what was found in how many spots, then every check is listed as done
// or skipped with its reason, then every spot, then what to check by
// hand. Stateless: draws VerdictState and calls VerdictActions.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blinkback.app.ui.components.AppButton
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.Page
import com.blinkback.app.ui.components.RoomView
import com.blinkback.app.ui.components.SectionHeading
import com.blinkback.app.ui.state.LevelWords
import com.blinkback.app.ui.state.RoomMarks
import com.blinkback.app.ui.state.VerdictActions
import com.blinkback.app.ui.state.VerdictState
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The verdict screen. The red "What to do now" button (police and
// helplines) and the red title show only for a camera find; a lens-like
// glint is not one, so it is left to the check-by-hand list.
// -----------------------------------------------------------------------
@Composable
fun VerdictScreen(state: VerdictState, actions: VerdictActions) {
   val camera = LevelWords.isCamera(state.topLevel)
   Page(
      title = state.headline,
      subtitle = state.subline,
      titleColor = if (camera) Palette.RED else Palette.INK,
      footer = {
         if (camera) {
            AppButton(
               "What to do now", actions.onWhatNext,
               Modifier.fillMaxWidth(), ButtonKind.DANGER,
            )
         } else {
            AppButton(
               "Sweep again", actions.onSweepAgain, Modifier.fillMaxWidth(),
            )
         }
      },
   ) {
      RoomView(
         state.spots.associate { it.spot to RoomMarks.of(it.outcome) },
         state.coverage.text(), Modifier.fillMaxWidth(),
      )
      FindList(state.finds)
      SectionHeading("Checks")
      CheckList(state.checks)
      SectionHeading("Spots")
      BasicText(
         state.coverage.text(),
         Modifier.padding(horizontal = Space.S),
         TextStyles.BODY_SOFT,
      )
      SpotList(state.spots)
      SectionHeading("Check these by hand")
      ByHandList(state.byHand)
      if (camera) {
         AppButton(
            "Sweep again", actions.onSweepAgain, Modifier.fillMaxWidth(),
            ButtonKind.QUIET,
         )
      }
   }
}
// ===== end VerdictScreen =====
