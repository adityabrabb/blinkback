// =======================================================================
// Fonts.kt
// Nunito, a rounded sans (licence in assets/licenses). Bundled, because
// the app has no internet permission. Hindi falls back to the phone's
// own Devanagari font.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.blinkback.app.R

// -----------------------------------------------------------------------
// One variable file; each weight pins the file's weight axis (that
// constructor is still marked experimental in Compose).
// -----------------------------------------------------------------------
@OptIn(ExperimentalTextApi::class)
object Fonts {

   private fun nunito(weight: FontWeight) = Font(
      R.font.nunito,
      weight = weight,
      variationSettings = FontVariation.Settings(
         FontVariation.weight(weight.weight),
      ),
   )

   val NUNITO: FontFamily = FontFamily(
      nunito(FontWeight.Medium),
      nunito(FontWeight.Bold),
      nunito(FontWeight.ExtraBold),
   )
}
// ===== end Fonts =====
