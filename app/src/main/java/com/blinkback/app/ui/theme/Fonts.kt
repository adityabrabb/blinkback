// =======================================================================
// Fonts.kt
// The three bundled OFL faces (licences in assets/licenses):
//   Rozha One       display: big, high-contrast, poster headlines
//   JetBrains Mono  utility: tags, counters, buttons, readings
//   Yatra One       Devanagari: the hand-painted Hindi words
// Bundled, not downloaded, because the app has no internet permission.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.blinkback.app.R

// -----------------------------------------------------------------------
// Font families used by TextStyles. JetBrains Mono ships as one
// variable file, so each weight pins the file's weight axis (that
// constructor is still marked experimental in Compose).
// -----------------------------------------------------------------------
@OptIn(ExperimentalTextApi::class)
object Fonts {

   private const val MONO_REGULAR = 400
   private const val MONO_BOLD = 800

   val DISPLAY: FontFamily = FontFamily(Font(R.font.rozha_one))

   val MONO: FontFamily = FontFamily(
      Font(
         R.font.jetbrains_mono,
         weight = FontWeight.Normal,
         variationSettings = FontVariation.Settings(
            FontVariation.weight(MONO_REGULAR),
         ),
      ),
      Font(
         R.font.jetbrains_mono,
         weight = FontWeight.ExtraBold,
         variationSettings = FontVariation.Settings(
            FontVariation.weight(MONO_BOLD),
         ),
      ),
   )

   val DEVANAGARI: FontFamily = FontFamily(Font(R.font.yatra_one))
}
// ===== end Fonts =====
