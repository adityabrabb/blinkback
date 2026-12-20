// =======================================================================
// AppButton.kt
// The app's one button: rounded, flat, sentence case, and never smaller
// than Space.TOUCH_MIN.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
//   PRIMARY       the main next step
//   DANGER        a camera was found: get help
//   QUIET         everything else
//   NIGHT_*       the same two on the dark sweep screen
// -----------------------------------------------------------------------
enum class ButtonKind(val fill: Color, val ink: Color) {
   PRIMARY(Palette.PINE, Palette.SURFACE),
   DANGER(Palette.RED, Palette.SURFACE),
   QUIET(Palette.PINE_SOFT, Palette.PINE),
   NIGHT_PRIMARY(Palette.NIGHT_PINE, Palette.NIGHT),
   NIGHT_QUIET(Palette.NIGHT_RAISED, Palette.NIGHT_INK),
}

// -----------------------------------------------------------------------
// A tappable button. When disabled it turns grey, and the screen is
// expected to say why next to it.
//   description   what TalkBack reads, when it should say more than
//                 the visible text (e.g. "Call 112, emergency")
// -----------------------------------------------------------------------
@Composable
fun AppButton(
   text: String,
   onClick: () -> Unit,
   modifier: Modifier = Modifier,
   kind: ButtonKind = ButtonKind.PRIMARY,
   enabled: Boolean = true,
   description: String? = null,
) {
   val fill = if (enabled) kind.fill else Palette.LINE
   val ink = if (enabled) kind.ink else Palette.INK_SOFT
   Box(
      modifier = modifier
         .heightIn(min = Space.TOUCH_MIN)
         .clip(RoundedCornerShape(Dims.BUTTON_RADIUS))
         .background(fill)
         .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
         .semantics {
            if (description != null) contentDescription = description
         }
         .padding(horizontal = Space.L, vertical = Space.S),
      contentAlignment = Alignment.Center,
   ) {
      BasicText(
         text,
         style = TextStyles.BUTTON.copy(
            color = ink,
            textAlign = TextAlign.Center,
         ),
      )
   }
}
// ===== end AppButton =====
