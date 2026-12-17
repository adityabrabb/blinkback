// =======================================================================
// VerdictScreen.kt
// The end-of-sweep result. It never says "room safe": the headline
// says what was found in how many spots, then every check is listed as
// ran or skipped with its reason, then every spot, then what to check
// by hand. Stateless: draws VerdictState and calls VerdictActions.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.core.LockLevel
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.PosterButton
import com.blinkback.app.ui.components.PosterFrame
import com.blinkback.app.ui.components.SectionHeading
import com.blinkback.app.ui.components.StampTag
import com.blinkback.app.ui.components.stampFor
import com.blinkback.app.ui.state.LevelWords
import com.blinkback.app.ui.state.VerdictActions
import com.blinkback.app.ui.state.VerdictState
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The verdict screen. The "What to do now" danger button (police and
// helplines) shows only for a camera find; a lens-like glint is not one,
// so it is left to the check-by-hand list below.
// -----------------------------------------------------------------------
@Composable
fun VerdictScreen(state: VerdictState, actions: VerdictActions) {
   PosterFrame(backdrop = "नतीजा", kicker = "Result") {
      Headline(state)
      state.finds.forEach { FindCard(it) }
      if (LevelWords.isCamera(state.topLevel)) {
         PosterButton(
            "What to do now", actions.onWhatNext, Modifier.fillMaxWidth(),
            kind = ButtonKind.DANGER,
         )
      }
      SectionHeading("Checks")
      state.checks.forEach { CheckRow(it) }
      SectionHeading("Spots")
      BasicText(state.coverage.text(), style = TextStyles.BODY_DIM)
      state.spots.forEach { SpotRow(it) }
      SectionHeading("Check by hand")
      ByHandList(state.byHand)
      PosterButton(
         "Sweep again", actions.onSweepAgain, Modifier.fillMaxWidth(),
         kind = ButtonKind.GHOST,
      )
   }
}

// -----------------------------------------------------------------------
// Headline in the find's colour (sindoor for a camera, plain paper for
// lens-like or none, so a lens-like glint never wears a lock's haldi)
// with the level stamp so the words carry it too. Announced politely
// when the screen opens.
// -----------------------------------------------------------------------
@Composable
private fun Headline(state: VerdictState) {
   if (state.topLevel != LockLevel.NONE) {
      StampTag(LevelWords.tag(state.topLevel), stampFor(state.topLevel))
   }
   BasicText(
      state.headline,
      style = TextStyles.HERO.copy(color = headlineColour(state.topLevel)),
      modifier = Modifier.semantics {
         heading()
         liveRegion = LiveRegionMode.Polite
      },
   )
   BasicText(state.subline, style = TextStyles.BODY)
}

// -----------------------------------------------------------------------
// Headline colour per level. Large display type, so sindoor on kajal
// clears the 3:1 large-text contrast bar.
// -----------------------------------------------------------------------
private fun headlineColour(level: LockLevel): Color = when (level) {
   LockLevel.CONFIRMED, LockLevel.LOCKED -> Palette.SINDOOR
   LockLevel.LENS_LIKE, LockLevel.NONE -> Palette.PAPER
}
// ===== end VerdictScreen =====
