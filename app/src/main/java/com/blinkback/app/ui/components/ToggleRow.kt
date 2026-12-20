// =======================================================================
// ToggleRow.kt
// A labelled on/off switch. The knob's side shows the state as well as
// the colour, and the whole row is the tap target.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// One labelled switch. Fires onChange with the new value when tapped.
// -----------------------------------------------------------------------
@Composable
fun ToggleRow(
   label: String,
   checked: Boolean,
   onChange: (Boolean) -> Unit,
) {
   Row(
      Modifier
         .fillMaxWidth()
         .heightIn(min = Space.TOUCH_MIN)
         .toggleable(checked, role = Role.Switch, onValueChange = onChange)
         .padding(horizontal = Space.M, vertical = Space.S),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Space.M),
   ) {
      BasicText(label, Modifier.weight(1f), TextStyles.ROW)
      SwitchMark(checked)
   }
}

// -----------------------------------------------------------------------
// The drawn switch: knob on the right and pine when on, on the left and
// grey when off.
// -----------------------------------------------------------------------
@Composable
private fun SwitchMark(checked: Boolean) {
   Box(
      Modifier
         .size(Dims.SWITCH_WIDTH, Dims.SWITCH_HEIGHT)
         .background(
            if (checked) Palette.PINE else Palette.TRACK, CircleShape,
         )
         .padding(Dims.SWITCH_INSET),
      contentAlignment = if (checked) Alignment.CenterEnd
      else Alignment.CenterStart,
   ) {
      Box(
         Modifier
            .fillMaxHeight()
            .aspectRatio(1f)
            .background(Palette.SURFACE, CircleShape),
      )
   }
}
// ===== end ToggleRow =====
