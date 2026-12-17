// =======================================================================
// SafetyStepsTest.kt
// The after-find steps come in the safe order, in both languages.
// =======================================================================
package com.blinkback.app.evidence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyStepsTest {

   // --------------------------------------------------------------------
   // Index of the first step whose English text contains the needle.
   // --------------------------------------------------------------------
   private fun stepWith(needle: String): Int =
      SafetySteps.ALL.indexOfFirst { it.english.contains(needle) }

   // --------------------------------------------------------------------
   // Don't touch, don't tell staff, step out, share, call, then file.
   // --------------------------------------------------------------------
   @Test
   fun stepsInSafeOrder() {
      val order = listOf(
         "Don't touch", "Don't tell the staff", "Step out",
         "someone you trust", "Call 112", "file the complaint",
      ).map { stepWith(it) }
      assertEquals((0 until SafetySteps.ALL.size).toList(), order)
   }

   // --------------------------------------------------------------------
   // Numbers run 1..n and every step has both languages.
   // --------------------------------------------------------------------
   @Test
   fun numberedAndBilingual() {
      SafetySteps.ALL.forEachIndexed { i, step ->
         assertEquals(i + 1, step.order)
         assertTrue(step.english.isNotBlank() && step.hindi.isNotBlank())
      }
   }

   // --------------------------------------------------------------------
   // The text form numbers each line and keeps helplines in Hindi.
   // --------------------------------------------------------------------
   @Test
   fun textFormNumbersLines() {
      val en = SafetySteps.text(Language.ENGLISH).lines()
      val hi = SafetySteps.text(Language.HINDI)
      assertEquals(SafetySteps.ALL.size, en.size)
      assertTrue(en.first().startsWith("1. "))
      assertTrue(hi.contains("112") && hi.contains("181"))
      assertTrue(hi.contains("स्टाफ़"))
   }
}
// ===== end SafetyStepsTest =====
