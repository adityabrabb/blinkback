// =======================================================================
// SweepScreen.kt
// The live sweep: camera preview with lock rings on top, the guide
// card, the coverage meter and the places-covered line. Stateless:
// the camera preview comes in as a slot, so this screen never touches
// the camera itself.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.CoverageMeter
import com.blinkback.app.ui.components.GuideCard
import com.blinkback.app.ui.components.PosterButton
import com.blinkback.app.ui.components.RingOverlay
import com.blinkback.app.ui.components.StampKind
import com.blinkback.app.ui.components.StampTag
import com.blinkback.app.ui.state.SweepActions
import com.blinkback.app.ui.state.SweepState
import com.blinkback.app.ui.state.SweepWords
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The sweep screen.
//   preview   the live camera view, drawn edge to edge under the rings
// -----------------------------------------------------------------------
@Composable
fun SweepScreen(
   state: SweepState,
   actions: SweepActions,
   preview: @Composable () -> Unit,
) {
   val stepLabel = SweepWords.stepLabel(state.stepIndex, state.stepCount)
   Column(Modifier.fillMaxSize().background(Palette.KAJAL)) {
      Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
         preview()
         RingOverlay(state.overlays, Modifier.fillMaxSize())
         TopStrip(state, Modifier.align(Alignment.TopStart))
      }
      Column(
         Modifier.padding(Space.M),
         verticalArrangement = Arrangement.spacedBy(Space.S),
      ) {
         GuideCard(
            stepLabel, state.spot.label, state.instruction, state.lighting,
         )
         CoverageMeter(
            state.coverage, "This spot covered", Modifier.fillMaxWidth(),
         )
         BasicText(state.progress.text(), style = TextStyles.BODY_DIM)
         Controls(actions)
      }
   }
}

// -----------------------------------------------------------------------
// Stamps over the top of the preview: torch state and flash mode, in
// words, so the user knows why the room is flickering.
// -----------------------------------------------------------------------
@Composable
private fun TopStrip(state: SweepState, modifier: Modifier) {
   Row(
      modifier.padding(Space.M),
      horizontalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      if (state.torchOn) {
         StampTag("● TORCH BLINKING", StampKind.HALDI, tilted = false)
      } else {
         StampTag("○ TORCH OFF", StampKind.OUTLINE, tilted = false)
      }
      if (state.slowFlash) {
         StampTag("SLOW FLASH", StampKind.OUTLINE, tilted = false)
      }
   }
}

// -----------------------------------------------------------------------
// Skip this spot (the verdict will list it as skipped) or finish now.
// -----------------------------------------------------------------------
@Composable
private fun Controls(actions: SweepActions) {
   Row(
      Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(Space.M),
   ) {
      PosterButton(
         "Skip spot", actions.onSkipSpot, Modifier.weight(1f),
         kind = ButtonKind.GHOST,
         description = "Skip this spot. The result will list it as skipped.",
      )
      PosterButton(
         "Finish", actions.onFinish, Modifier.weight(1f),
         description = "Finish the sweep and see the result",
      )
   }
}
// ===== end SweepScreen =====
