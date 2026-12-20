// =======================================================================
// CoverageMeter.kt
// A thin rounded bar for how much of the current spot is done,
// with the percent printed beside it so the number, not the fill,
// carries the meaning.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.ui.UiConstants
import com.blinkback.app.ui.state.SweepWords
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The meter row: the bar then "64%". TalkBack reads it as a progress
// bar with the label, e.g. "This spot covered, 64 percent".
// -----------------------------------------------------------------------
@Composable
fun CoverageMeter(coverage: Float, label: String, modifier: Modifier) {
   val percent = SweepWords.coveragePercent(coverage)
   Row(
      modifier = modifier.semantics(mergeDescendants = true) {
         contentDescription = "$label, $percent percent"
         progressBarRangeInfo = ProgressBarRangeInfo(
            percent.toFloat() / UiConstants.PERCENT_FULL,
            UiConstants.NORM_MIN..UiConstants.NORM_MAX,
         )
      },
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Space.M),
   ) {
      Bar(percent, Modifier.weight(1f).height(Dims.METER_HEIGHT))
      BasicText(
         "$percent%",
         style = TextStyles.NIGHT_LABEL,
         modifier = Modifier.clearAndSetSemantics {},
      )
   }
}

// -----------------------------------------------------------------------
// The track, and the done share of it drawn on top.
// -----------------------------------------------------------------------
@Composable
private fun Bar(percent: Int, modifier: Modifier) {
   Canvas(modifier.fillMaxWidth()) {
      val round = CornerRadius(size.height / 2f)
      val done = size.width * percent / UiConstants.PERCENT_FULL
      drawRoundRect(Palette.NIGHT_RAISED, cornerRadius = round)
      drawRoundRect(
         Palette.NIGHT_PINE,
         size = Size(done, size.height),
         cornerRadius = round,
      )
   }
}
// ===== end CoverageMeter =====
