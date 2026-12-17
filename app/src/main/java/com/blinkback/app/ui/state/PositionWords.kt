// =======================================================================
// PositionWords.kt
// Says where a ring sits on screen in words ("upper left"), so a user
// on TalkBack knows where to point, not only that something was found.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.ui.UiConstants

// -----------------------------------------------------------------------
// Pure 0..1 position to words.
// -----------------------------------------------------------------------
object PositionWords {

   // --------------------------------------------------------------------
   // Screen area for a point, e.g. "upper left", "centre", "lower
   // middle". Out-of-range or NaN values are clamped first.
   // --------------------------------------------------------------------
   fun describe(x: Float, y: Float): String {
      val row = band(y, "upper", "middle", "lower")
      val col = band(x, "left", "middle", "right")
      return when {
         row == "middle" && col == "middle" -> "centre"
         row == "middle" -> "middle $col"
         else -> "$row $col"
      }
   }

   // --------------------------------------------------------------------
   // Which third of the axis a value falls in.
   // --------------------------------------------------------------------
   private fun band(value: Float, low: String, mid: String, high: String):
      String {
      val v = if (value.isNaN()) UiConstants.NORM_MIN
      else value.coerceIn(UiConstants.NORM_MIN, UiConstants.NORM_MAX)
      return when {
         v < UiConstants.THIRD_LOW -> low
         v > UiConstants.THIRD_HIGH -> high
         else -> mid
      }
   }
}
// ===== end PositionWords =====
