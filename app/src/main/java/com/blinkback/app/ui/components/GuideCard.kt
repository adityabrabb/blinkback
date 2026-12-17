// =======================================================================
// GuideCard.kt
// The sweep guide's card: where to go, what to do there, and what the
// light sensor says. Big type, because the user is moving.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.ui.state.LightingHint
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The card. The instruction is a polite live region so TalkBack reads
// each new step without the user having to look.
//   stepLabel     e.g. "Step 3 of 9"
//   spot          the place, e.g. "Bed"
//   instruction   what to do there
//   lighting      the light-sensor hint, NONE hides it
// -----------------------------------------------------------------------
@Composable
fun GuideCard(
   stepLabel: String,
   spot: String,
   instruction: String,
   lighting: LightingHint,
   modifier: Modifier = Modifier,
) {
   RuledPanel(rule = Palette.HALDI, modifier = modifier) {
      BasicText(stepLabel.uppercase(), style = TextStyles.KICKER)
      BasicText(spot, style = TextStyles.TITLE)
      BasicText(
         instruction,
         style = TextStyles.BODY,
         modifier = Modifier.semantics {
            liveRegion = LiveRegionMode.Polite
         },
      )
      if (lighting != LightingHint.NONE) {
         LightingLine(lighting)
      }
   }
}

// -----------------------------------------------------------------------
// The lighting hint with a stamp. Too bright is sindoor (act now); the
// softer "dim is best" is haldi.
// -----------------------------------------------------------------------
@Composable
private fun LightingLine(hint: LightingHint) {
   val kind = if (hint == LightingHint.TOO_BRIGHT) StampKind.SINDOOR
   else StampKind.HALDI
   Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      StampTag("LIGHT", kind)
      BasicText(hint.text, style = TextStyles.BODY)
   }
}
// ===== end GuideCard =====
