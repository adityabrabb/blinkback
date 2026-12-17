// =======================================================================
// TextStyles.kt
// Named text styles built from the tokens. Body text is never below
// 16 sp; the small mono LABEL is only for short uppercase tags.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// -----------------------------------------------------------------------
// Every style a screen uses. Colour is set here as the default for dark
// backgrounds; components override it for filled shapes.
// -----------------------------------------------------------------------
object TextStyles {

   val HERO = TextStyle(
      fontFamily = Fonts.DISPLAY,
      fontSize = TypeSize.HERO,
      lineHeight = 46.sp,
      color = Palette.PAPER,
   )

   val TITLE = TextStyle(
      fontFamily = Fonts.DISPLAY,
      fontSize = TypeSize.TITLE,
      lineHeight = 32.sp,
      color = Palette.PAPER,
   )

   val BODY = TextStyle(
      fontFamily = FontFamily.SansSerif,
      fontSize = TypeSize.BODY,
      lineHeight = 24.sp,
      color = Palette.PAPER,
   )

   val BODY_DIM = BODY.copy(color = Palette.DIM)

   val BUTTON = TextStyle(
      fontFamily = Fonts.MONO,
      fontWeight = FontWeight.ExtraBold,
      fontSize = TypeSize.BODY,
      letterSpacing = 1.sp,
      color = Palette.KAJAL,
   )

   val KICKER = TextStyle(
      fontFamily = Fonts.MONO,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 16.sp,
      letterSpacing = 2.sp,
      color = Palette.HALDI,
   )

   val LABEL = TextStyle(
      fontFamily = Fonts.MONO,
      fontWeight = FontWeight.ExtraBold,
      fontSize = TypeSize.LABEL,
      letterSpacing = 1.sp,
      color = Palette.PAPER,
   )

   val READING = TextStyle(
      fontFamily = Fonts.MONO,
      fontSize = 16.sp,
      color = Palette.PAPER,
   )

   val NUMERAL = TextStyle(
      fontFamily = Fonts.DISPLAY,
      fontSize = 40.sp,
      lineHeight = 40.sp,
      color = Palette.HALDI,
   )

   val DEVANAGARI_BACKDROP = TextStyle(
      fontFamily = Fonts.DEVANAGARI,
      fontSize = 168.sp,
      lineHeight = 180.sp,
      color = Palette.HALDI_GHOST,
   )
}
// ===== end TextStyles =====
