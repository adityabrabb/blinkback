// =======================================================================
// VerdictHeadline.kt
// The verdict's headline and subline. The one rule: never "room safe".
// A sweep with no find says how many spots it covered, and what a
// phone cannot see.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.ui.UiConstants

// -----------------------------------------------------------------------
// Pure wording from three counts.
// -----------------------------------------------------------------------
object VerdictHeadline {

   // --------------------------------------------------------------------
   // Headline, e.g. "1 camera found", "2 lens-like spots: check them by
   // hand", "No camera found in the 5 spots you swept". Negative counts
   // are treated as zero.
   // --------------------------------------------------------------------
   fun headline(cameras: Int, lensLike: Int, spotsSwept: Int): String {
      val cams = cameras.coerceAtLeast(0)
      val lens = lensLike.coerceAtLeast(0)
      val swept = spotsSwept.coerceAtLeast(0)
      return when {
         cams > 0 -> "$cams ${plural(cams, "camera", "cameras")} found"
         lens > 0 ->
            "$lens lens-like ${plural(lens, "spot", "spots")}: check " +
               "${plural(lens, "it", "them")} by hand"
         swept == 0 -> "No spots were swept"
         else ->
            "No camera found in the $swept " +
               "${plural(swept, "spot", "spots")} you swept"
      }
   }

   // --------------------------------------------------------------------
   // Subline under the headline: the next thing to know.
   // --------------------------------------------------------------------
   fun subline(cameras: Int, lensLike: Int, spotsSwept: Int): String {
      val lens = lensLike.coerceAtLeast(0)
      return when {
         cameras > 0 && lens > 0 ->
            "Don't touch it. Plus $lens lens-like " +
               "${plural(lens, "spot", "spots")} to check by hand."
         cameras > 0 -> "Don't touch it. See what to do next."
         lens > 0 ->
            "Passed some checks, not all. Look closely with your torch."
         spotsSwept <= 0 -> "Nothing was checked. Start a sweep."
         else ->
            "Not a promise: a phone can't see inside objects, or " +
               "cameras aimed away from where you stood."
      }
   }

   // --------------------------------------------------------------------
   // Picks the singular word for exactly one, plural otherwise.
   // --------------------------------------------------------------------
   private fun plural(count: Int, one: String, many: String): String =
      if (count == UiConstants.ONE) one else many
}
// ===== end VerdictHeadline =====
