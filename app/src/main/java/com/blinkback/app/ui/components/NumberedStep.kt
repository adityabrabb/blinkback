// =======================================================================
// NumberedStep.kt
// A small number beside a block of content, for steps that must be done
// in order, and for the check-by-hand list.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// One numbered step. The numeral is decoration for sighted users; the
// content is expected to make sense read in order without it.
// -----------------------------------------------------------------------
@Composable
fun NumberedStep(
   number: Int,
   modifier: Modifier = Modifier,
   content: @Composable ColumnScope.() -> Unit,
) {
   Row(
      modifier.fillMaxWidth().padding(Space.M),
      horizontalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      BasicText(
         number.toString(),
         style = TextStyles.ROW.copy(color = Palette.SAGE),
         modifier = Modifier
            .width(Dims.NUMERAL_COLUMN)
            .clearAndSetSemantics {},
      )
      Column(
         Modifier.weight(1f),
         verticalArrangement = Arrangement.spacedBy(Space.S),
         content = content,
      )
   }
}
// ===== end NumberedStep =====
