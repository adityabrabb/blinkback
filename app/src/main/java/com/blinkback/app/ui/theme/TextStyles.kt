// =======================================================================
// TextStyles.kt
// Named text styles built from the tokens. They use the phone's own
// font, so the app reads like the rest of the phone, Hindi included.
// Body text is never below 16 sp.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// -----------------------------------------------------------------------
// Every style a screen uses. Colour here is the default for the light
// screens; the sweep uses the NIGHT_* styles.
// -----------------------------------------------------------------------
object TextStyles {

   val TITLE = TextStyle(
      fontWeight = FontWeight.SemiBold,
      fontSize = TypeSize.TITLE,
      lineHeight = 37.sp,
      letterSpacing = (-0.3).sp,
      color = Palette.INK,
   )

   val HEADING = TextStyle(
      fontWeight = FontWeight.SemiBold,
      fontSize = TypeSize.HEADING,
      lineHeight = 27.sp,
      color = Palette.INK,
   )

   val BODY = TextStyle(
      fontSize = TypeSize.BODY,
      lineHeight = 23.sp,
      color = Palette.INK,
   )

   val BODY_SOFT = BODY.copy(color = Palette.INK_SOFT)

   // ----- The name of a row.
   val ROW = BODY.copy(fontWeight = FontWeight.Medium)

   // ----- Words and buttons that carry a state or an action.
   val LABEL = TextStyle(
      fontWeight = FontWeight.Medium,
      fontSize = TypeSize.LABEL,
      lineHeight = 20.sp,
      color = Palette.INK_SOFT,
   )

   val BUTTON = TextStyle(
      fontWeight = FontWeight.SemiBold,
      fontSize = TypeSize.BODY,
      lineHeight = 22.sp,
   )

   // ----- Devanagari needs more line height than Latin text.
   val HINDI = BODY_SOFT.copy(lineHeight = 26.sp)

   val NIGHT_HEADING = HEADING.copy(color = Palette.NIGHT_INK)
   val NIGHT_BODY = BODY.copy(color = Palette.NIGHT_INK)
   val NIGHT_SOFT = BODY.copy(color = Palette.NIGHT_SOFT)
   val NIGHT_LABEL = LABEL.copy(color = Palette.NIGHT_INK)
}
// ===== end TextStyles =====
