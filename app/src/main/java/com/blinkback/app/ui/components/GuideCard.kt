// =======================================================================
// GuideCard.kt
// The sweep guide: where to point the phone, what to do there, and what
// the light sensor says.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.ui.state.LightingHint
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The guide text. The instruction is a polite live region so TalkBack
// reads each new step without the user having to look.
//   spot          the place, e.g. "Bed"
//   instruction   what to do there
//   lighting      the light-sensor hint, NONE hides it
// -----------------------------------------------------------------------
@Composable
fun GuideCard(
   spot: String,
   instruction: String,
   lighting: LightingHint,
   modifier: Modifier = Modifier,
) {
   Column(
      modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(Space.XS),
   ) {
      BasicText(spot, style = TextStyles.NIGHT_HEADING)
      BasicText(
         instruction,
         style = TextStyles.NIGHT_BODY,
         modifier = Modifier.semantics {
            liveRegion = LiveRegionMode.Polite
         },
      )
      if (lighting != LightingHint.NONE) {
         BasicText(
            lighting.text,
            style = TextStyles.NIGHT_BODY.copy(color = Palette.RING_MAYBE),
         )
      }
   }
}
// ===== end GuideCard =====
