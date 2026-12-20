// =======================================================================
// SweepScreen.kt
// The live sweep: camera preview with lock rings on top, the guide
// card, the coverage meter and the places-covered line. Stateless:
// the camera preview comes in as a slot, so this screen never touches
// the camera itself.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import com.blinkback.app.ui.components.RingOverlay
import com.blinkback.app.ui.state.OverlayMapper
import com.blinkback.app.ui.state.SweepActions
import com.blinkback.app.ui.state.SweepState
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
   BoxWithConstraints(
      Modifier.fillMaxSize().background(Palette.NIGHT),
   ) {
      val panelMax = maxHeight * Dims.SWEEP_PANEL_MAX
      Column(Modifier.fillMaxSize()) {
         PreviewArea(state, preview, Modifier.weight(1f).fillMaxWidth())
         SweepSheet(state, actions, Modifier.heightIn(max = panelMax))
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
      TopStrip(state, Modifier.align(Alignment.TopEnd))
   }
}

// -----------------------------------------------------------------------
// The torch state in words over the top of the picture, so the user
// knows why the room is flickering.
// -----------------------------------------------------------------------
@Composable
private fun TopStrip(state: SweepState, modifier: Modifier) {
   BasicText(
      torchWords(state),
      modifier
         .statusBarsPadding()
         .padding(Space.S)
         .background(
            Palette.NIGHT.copy(alpha = HUD_ALPHA),
            RoundedCornerShape(Dims.LABEL_RADIUS),
         )
         .padding(horizontal = Space.S, vertical = Space.XS),
      TextStyles.NIGHT_LABEL,
   )
}

// -----------------------------------------------------------------------
// What the torch is doing, in words.
// -----------------------------------------------------------------------
private fun torchWords(state: SweepState): String = when {
   !state.torchOn -> "Torch resting"
   state.slowFlash -> "Torch on, slow flash"
   else -> "Torch on"
}

private const val HUD_ALPHA = 0.6f

// ===== end SweepScreen =====
