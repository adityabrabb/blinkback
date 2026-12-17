// =======================================================================
// CoverageMeter.kt
// A chunky segmented bar for how much of the current spot is done,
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
import androidx.compose.ui.geometry.Offset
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
// The meter row: segments then "64%". TalkBack reads it as a progress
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
      horizontalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      Segments(percent, Modifier.weight(1f).height(Dims.METER_HEIGHT))
      BasicText(
         "$percent%",
         style = TextStyles.KICKER,
         modifier = Modifier.clearAndSetSemantics {},
      )
   }
}

// -----------------------------------------------------------------------
// The blocks: filled haldi up to the percent, outlined dim after it.
// A partly done block is filled in proportion, so 64% shows 6.4.
// -----------------------------------------------------------------------
@Composable
private fun Segments(percent: Int, modifier: Modifier) {
   Canvas(modifier.fillMaxWidth()) {
      val n = Dims.METER_SEGMENTS
      val gap = Dims.METER_GAP.toPx()
      val cell = (size.width - gap * (n - 1)) / n
      val filled = percent.toFloat() * n / UiConstants.PERCENT_FULL
      for (i in 0 until n) {
         val left = i * (cell + gap)
         drawRect(Palette.PANEL, Offset(left, 0f), Size(cell, size.height))
         val share = (filled - i).coerceIn(0f, 1f)
         if (share > 0f) {
            drawRect(
               Palette.HALDI, Offset(left, 0f),
               Size(cell * share, size.height),
            )
         }
      }
   }
}
// ===== end CoverageMeter =====
