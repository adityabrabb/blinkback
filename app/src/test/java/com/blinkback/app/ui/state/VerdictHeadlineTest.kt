// =======================================================================
// VerdictHeadlineTest.kt
// Headline wording for every outcome, singular and plural, and bad
// counts.
// =======================================================================
package com.blinkback.app.ui.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VerdictHeadlineTest {

   // --------------------------------------------------------------------
   // Cameras win over lens-like spots in the headline.
   // --------------------------------------------------------------------
   @Test
   fun cameras() {
      assertEquals("1 camera found", VerdictHeadline.headline(1, 3, 9))
      assertEquals("2 cameras found", VerdictHeadline.headline(2, 0, 9))
   }

   // --------------------------------------------------------------------
   // Lens-like only: asks for a hand check, with matching pronoun.
   // --------------------------------------------------------------------
   @Test
   fun lensLikeOnly() {
      assertEquals(
         "1 lens-like spot: check it by hand",
         VerdictHeadline.headline(0, 1, 9),
      )
      assertEquals(
         "3 lens-like spots: check them by hand",
         VerdictHeadline.headline(0, 3, 9),
      )
   }

   // --------------------------------------------------------------------
   // No find names the number of spots swept; zero swept says so.
   // --------------------------------------------------------------------
   @Test
   fun noFind() {
      assertEquals(
         "No camera found in the 1 spot you swept",
         VerdictHeadline.headline(0, 0, 1),
      )
      assertEquals("No spots were swept", VerdictHeadline.headline(0, 0, 0))
      assertTrue(
         VerdictHeadline.subline(0, 0, 5).startsWith("Not a promise"),
      )
   }

   // --------------------------------------------------------------------
   // Negative counts from a buggy caller read as zero.
   // --------------------------------------------------------------------
   @Test
   fun negativeCountsAreZero() {
      assertEquals("No spots were swept", VerdictHeadline.headline(-1, -2, -3))
      assertEquals(
         "Nothing was checked. Start a sweep.",
         VerdictHeadline.subline(-1, -2, -3),
      )
   }
}
// ===== end VerdictHeadlineTest =====
