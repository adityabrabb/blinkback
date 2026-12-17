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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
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
import com.blinkback.app.ui.state.OverlayMapper
import com.blinkback.app.ui.state.SweepActions
import com.blinkback.app.ui.state.SweepState
import com.blinkback.app.ui.state.SweepWords
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The sweep screen. The bottom panel is capped at a share of the screen
// so large font sizes can never squeeze the preview away.
//   preview   the live camera view; it should fill its slot, which has
//             the frame's own shape (state.previewAspect)
// -----------------------------------------------------------------------
@Composable
fun SweepScreen(
   state: SweepState,
   actions: SweepActions,
   preview: @Composable () -> Unit,
) {
   BoxWithConstraints(Modifier.fillMaxSize().background(Palette.KAJAL)) {
      val panelMax = maxHeight * Dims.SWEEP_PANEL_MAX
      Column(Modifier.fillMaxSize()) {
         PreviewArea(state, preview, Modifier.weight(1f).fillMaxWidth())
         Panel(state, actions, Modifier.heightIn(max = panelMax))
      }
   }
}

// -----------------------------------------------------------------------
// The preview and its rings share one box of the frame's exact shape,
// centred in the space left over, so a ring's 0..1 point is the same
// point of the drawn picture however the screen is shaped.
// -----------------------------------------------------------------------
@Composable
private fun PreviewArea(
   state: SweepState,
   preview: @Composable () -> Unit,
   modifier: Modifier,
) {
   val aspect = OverlayMapper.safeAspect(state.previewAspect)
   Box(modifier.clipToBounds()) {
      Box(Modifier.align(Alignment.Center).aspectRatio(aspect)) {
         preview()
         RingOverlay(state.overlays, Modifier.fillMaxSize())
      }
      TopStrip(state, Modifier.align(Alignment.TopStart))
   }
}

// -----------------------------------------------------------------------
// Guide card, meter and progress scroll inside the panel; the Skip and
// Finish buttons sit below the scroll so they are always on screen.
// -----------------------------------------------------------------------
@Composable
private fun Panel(
   state: SweepState,
   actions: SweepActions,
   modifier: Modifier,
) {
   val stepLabel = SweepWords.stepLabel(state.stepIndex, state.stepCount)
   val gap = Arrangement.spacedBy(Space.S)
   Column(modifier.padding(Space.M), verticalArrangement = gap) {
      Column(
         Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
         verticalArrangement = gap,
      ) {
         GuideCard(
            stepLabel, state.spot.label, state.instruction, state.lighting,
         )
         CoverageMeter(
            state.coverage, "This spot covered", Modifier.fillMaxWidth(),
         )
         BasicText(state.progress.text(), style = TextStyles.BODY_DIM)
      }
      Controls(actions)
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
