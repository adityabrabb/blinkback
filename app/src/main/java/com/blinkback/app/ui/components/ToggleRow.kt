// =======================================================================
// ToggleRow.kt
// An on/off row that says ON or OFF in words beside a square box, so
// the state never depends on colour alone. The whole row is the tap
// target, never smaller than Space.TOUCH_MIN.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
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
   modifier: Modifier = Modifier,
) {
   Row(
      modifier
         .fillMaxWidth()
         .heightIn(min = Space.TOUCH_MIN)
         .toggleable(checked, role = Role.Switch, onValueChange = onChange)
         .padding(vertical = Space.XS),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Space.M),
   ) {
      Box(
         Modifier
            .size(Space.L)
            .border(Dims.BORDER, Palette.RAAT)
            .padding(Dims.BORDER * 2)
            .background(if (checked) Palette.RANI else Palette.CHUNA),
      )
      BasicText(
         label, style = TextStyles.PAPER_BODY, modifier = Modifier.weight(1f),
      )
      StampTag(
         if (checked) "ON" else "OFF",
         if (checked) StampKind.GOOD else StampKind.OUTLINE,
         tilted = false,
      )
   }
}
// ===== end ToggleRow =====
