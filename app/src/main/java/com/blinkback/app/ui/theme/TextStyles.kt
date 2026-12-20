// =======================================================================
// TextStyles.kt
// Named text styles built from the tokens. Body text is
// never below 16 sp.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// -----------------------------------------------------------------------
// Every style a screen uses. Colour here is the default for the light
// page; NIGHT_LABEL is for words over the camera picture.
// -----------------------------------------------------------------------
object TextStyles {

   val TITLE = TextStyle(
      fontFamily = Fonts.NUNITO,
      fontWeight = FontWeight.ExtraBold,
      fontSize = TypeSize.TITLE,
      lineHeight = 39.sp,
      letterSpacing = (-0.3).sp,
      color = Palette.INK,
   )

   val HEADING = TextStyle(
      fontFamily = Fonts.NUNITO,
      fontWeight = FontWeight.ExtraBold,
      fontSize = TypeSize.HEADING,
      lineHeight = 29.sp,
      color = Palette.INK,
   )

   val BODY = TextStyle(
      fontFamily = Fonts.NUNITO,
      fontWeight = FontWeight.Medium,
      fontSize = TypeSize.BODY,
      lineHeight = 24.sp,
      color = Palette.INK,
   )

   val BODY_SOFT = BODY.copy(color = Palette.INK_SOFT)

   // ----- The name of a row.
   val ROW = BODY.copy(fontWeight = FontWeight.Bold)

   // ----- Words and buttons that carry a state or an action.
   val LABEL = TextStyle(
      fontFamily = Fonts.NUNITO,
      fontWeight = FontWeight.Bold,
      fontSize = TypeSize.LABEL,
      lineHeight = 20.sp,
      color = Palette.INK_SOFT,
   )

   val BUTTON = TextStyle(
      fontFamily = Fonts.NUNITO,
      fontWeight = FontWeight.ExtraBold,
      fontSize = TypeSize.BODY,
      lineHeight = 22.sp,
   )

   // ----- Devanagari needs more line height than Latin text.
   val HINDI = BODY_SOFT.copy(lineHeight = 26.sp)

   val NIGHT_LABEL = LABEL.copy(color = Palette.NIGHT_INK)
}
// ===== end TextStyles =====
