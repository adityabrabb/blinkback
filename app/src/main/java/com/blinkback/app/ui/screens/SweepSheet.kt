// =======================================================================
// SweepSheet.kt
// The sheet under the camera picture during a sweep: which place this
// is, what to do there, how much is done, and Skip or Finish.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.blinkback.app.ui.components.AppButton
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.CoverageMeter
import com.blinkback.app.ui.components.GuideCard
import com.blinkback.app.ui.components.RoomView
import com.blinkback.app.ui.state.SweepActions
import com.blinkback.app.ui.state.SweepState
import com.blinkback.app.ui.state.SweepWords
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The sheet under the picture. Its text scrolls; Skip and Finish sit
// below the scroll so they are always on screen.
// -----------------------------------------------------------------------
@Composable
fun SweepSheet(
   state: SweepState,
   actions: SweepActions,
   modifier: Modifier,
) {
   val gap = Arrangement.spacedBy(Space.M)
   val top = Dims.SHEET_RADIUS
   Column(
      modifier
         .background(
            Palette.GROUND, RoundedCornerShape(topStart = top, topEnd = top),
         )
         .navigationBarsPadding()
         .padding(Space.M),
      verticalArrangement = gap,
   ) {
      Column(
         Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.S),
         verticalArrangement = gap,
      ) {
         Place(state)
         GuideCard(state.instruction, state.lighting)
         CoverageMeter(
            state.coverage, "This spot covered", Modifier.fillMaxWidth(),
         )
      }
      Controls(actions)
   }
}

// -----------------------------------------------------------------------
// Which place this is, beside the small room that shows where it is and
// what is left.
// -----------------------------------------------------------------------
@Composable
private fun Place(state: SweepState) {
   Row(
      Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      Column(Modifier.weight(1f)) {
         BasicText(
            SweepWords.stepLabel(state.stepIndex, state.stepCount),
            style = TextStyles.LABEL,
         )
         BasicText(state.spot.label, style = TextStyles.HEADING)
      }
      RoomView(
         state.marks, state.progress.text(),
         Modifier.width(Dims.ROOM_SMALL), small = true,
      )
   }
}

// -----------------------------------------------------------------------
// Skip this spot (the verdict will list it as skipped) or finish now.
// -----------------------------------------------------------------------
@Composable
private fun Controls(actions: SweepActions) {
   Row(
      Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      AppButton(
         "Skip spot", actions.onSkipSpot, Modifier.weight(1f),
         kind = ButtonKind.QUIET,
         description = "Skip this spot. The result will list it as skipped.",
      )
      AppButton(
         "Finish", actions.onFinish, Modifier.weight(1f),
         description = "Finish the sweep and see the result",
      )
   }
}
// ===== end SweepSheet =====
