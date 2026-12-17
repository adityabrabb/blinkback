// =======================================================================
// PosterButton.kt
// The app's one button: a flat block with a hard shadow, uppercase
// Oswald text, and never smaller than Space.TOUCH_MIN.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// Button looks. Each pairs a fill with a text colour that clears 4.5:1.
// The edge matches the fill on solid buttons so every kind has the same
// visible size side by side.
//   PRIMARY   rani block, raat text, genda shadow: the main next step
//   DANGER    rani block, raat text, chuna shadow: calls for help
//   GHOST     raat with a firozi outline: secondary steps
// -----------------------------------------------------------------------
enum class ButtonKind(
   val fill: Color,
   val ink: Color,
   val edge: Color,
   val shadow: Color,
) {
   PRIMARY(Palette.RANI, Palette.RAAT, Palette.RANI, Palette.GENDA),
   DANGER(Palette.RANI, Palette.RAAT, Palette.RANI, Palette.CHUNA),
   GHOST(Palette.RAAT, Palette.FIROZI, Palette.FIROZI, Palette.PLUM),
}

// -----------------------------------------------------------------------
// A tappable block. When disabled it turns dim and outlined, and the
// screen is expected to say why next to it.
//   description   what TalkBack reads, when it should say more than
//                 the visible text (e.g. "Call 112, emergency")
// -----------------------------------------------------------------------
@Composable
fun PosterButton(
   text: String,
   onClick: () -> Unit,
   modifier: Modifier = Modifier,
   kind: ButtonKind = ButtonKind.PRIMARY,
   enabled: Boolean = true,
   description: String? = null,
) {
   val fill = if (enabled) kind.fill else Palette.RAAT
   val ink = if (enabled) kind.ink else Palette.MIST
   val edge = if (enabled) kind.edge else Palette.MIST
   val shadow = if (enabled) kind.shadow else Color.Transparent
   Box(
      modifier = modifier
         .heightIn(min = Space.TOUCH_MIN)
         .hardShadow(shadow)
         .background(fill)
         .border(Dims.BORDER, edge)
         .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
         .semantics {
            if (description != null) contentDescription = description
         }
         .padding(horizontal = Space.M, vertical = Space.S),
      contentAlignment = Alignment.Center,
   ) {
      BasicText(
         text = text.uppercase(),
         style = TextStyles.BUTTON.copy(
            color = ink,
            textAlign = TextAlign.Center,
         ),
      )
   }
}
// ===== end PosterButton =====
