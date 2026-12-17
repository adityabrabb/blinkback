// =======================================================================
// TextStyles.kt
// Named text styles built from the tokens. Body text is never below
// 16 sp; the small mono LABEL is only for short uppercase tags.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// -----------------------------------------------------------------------
// Every style a screen uses. Colour is set here as the default for dark
// backgrounds; components override it for filled shapes.
// -----------------------------------------------------------------------
object TextStyles {

   val HERO = TextStyle(
      fontFamily = Fonts.DISPLAY,
      fontWeight = FontWeight.Bold,
      fontSize = TypeSize.HERO,
      lineHeight = 48.sp,
      color = Palette.CHUNA,
   )

   val TITLE = TextStyle(
      fontFamily = Fonts.DISPLAY,
      fontWeight = FontWeight.Bold,
      fontSize = TypeSize.TITLE,
      lineHeight = 32.sp,
      color = Palette.CHUNA,
   )

   val BODY = TextStyle(
      fontFamily = Fonts.BODY,
      fontSize = TypeSize.BODY,
      lineHeight = 24.sp,
      color = Palette.CHUNA,
   )

   val BODY_DIM = BODY.copy(color = Palette.MIST)

   // ----- The same three on chuna paper cards.
   val PAPER_TITLE = TITLE.copy(color = Palette.RAAT)
   val PAPER_BODY = BODY.copy(color = Palette.RAAT)
   val PAPER_DIM = BODY.copy(color = Palette.INK_DIM)

   val TYPED = TextStyle(
      fontFamily = Fonts.TYPED,
      fontSize = TypeSize.BODY,
      lineHeight = 24.sp,
      color = Palette.RAAT,
   )

   val BUTTON = TextStyle(
      fontFamily = Fonts.DISPLAY,
      fontWeight = FontWeight.Bold,
      fontSize = 19.sp,
      letterSpacing = 1.sp,
      color = Palette.RAAT,
   )

   val KICKER = TextStyle(
      fontFamily = Fonts.MONO,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 16.sp,
      letterSpacing = 2.sp,
      color = Palette.FIROZI,
   )

   val LABEL = TextStyle(
      fontFamily = Fonts.MONO,
      fontWeight = FontWeight.ExtraBold,
      fontSize = TypeSize.LABEL,
      letterSpacing = 1.sp,
      color = Palette.CHUNA,
   )

   val READING = TextStyle(
      fontFamily = Fonts.MONO,
      fontSize = 16.sp,
      color = Palette.CHUNA,
   )

   val HUD = TextStyle(
      fontFamily = Fonts.HUD,
      fontSize = 16.sp,
      letterSpacing = 1.sp,
      color = Palette.CHUNA,
   )

   val NUMERAL = TextStyle(
      fontFamily = Fonts.DISPLAY,
      fontWeight = FontWeight.Bold,
      fontSize = 36.sp,
      lineHeight = 40.sp,
      color = Palette.GENDA,
   )

   val HINDI = TextStyle(
      fontFamily = Fonts.DEVANAGARI,
      fontSize = 20.sp,
      lineHeight = 30.sp,
      color = Palette.FIROZI,
   )
}
// ===== end TextStyles =====
