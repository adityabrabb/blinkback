// =======================================================================
// Fonts.kt
// The bundled faces (licences in assets/licenses):
//   Oswald          display: case-file headings and buttons
//   Courier Prime   body: typed like a form
//   Special Elite   typed notes and the complaint draft
//   Chakra Petch    the sweep viewfinder's read-outs
//   JetBrains Mono  tags, counters, readings
//   Yatra One       Devanagari: the hand-painted Hindi lines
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
   private const val DISPLAY_BOLD = 700

   // ----- Case-file headings and buttons (Oswald, variable weight).
   val DISPLAY: FontFamily = FontFamily(
      Font(
         R.font.oswald,
         weight = FontWeight.Bold,
         variationSettings = FontVariation.Settings(
            FontVariation.weight(DISPLAY_BOLD),
         ),
      ),
   )

   // ----- Body text, typed like a form (Courier Prime).
   val BODY: FontFamily = FontFamily(
      Font(R.font.courier_prime, FontWeight.Normal),
      Font(R.font.courier_prime_bold, FontWeight.Bold),
   )

   // ----- Typewritten notes and the complaint draft (Special Elite).
   val TYPED: FontFamily = FontFamily(Font(R.font.special_elite))

   // ----- Viewfinder read-outs on the sweep (Chakra Petch).
   val HUD: FontFamily = FontFamily(Font(R.font.chakra_petch_bold))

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
