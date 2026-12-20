// =======================================================================
// SweepWordsTest.kt
// Step counter, coverage percent, ring descriptions and screen
// positions in words.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.LockLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SweepWordsTest {

   // --------------------------------------------------------------------
   // 0-based index shows 1-based; broken values are clamped.
   // --------------------------------------------------------------------
   @Test
   fun stepLabelClamps() {
      assertEquals("Step 3 of 9", SweepWords.stepLabel(2, 9))
      assertEquals("Step 9 of 9", SweepWords.stepLabel(40, 9))
      assertEquals("Step 1 of 9", SweepWords.stepLabel(-5, 9))
      assertEquals("Step 1 of 1", SweepWords.stepLabel(0, 0))
   }

   // --------------------------------------------------------------------
   // Coverage rounds, clamps and survives NaN.
   // --------------------------------------------------------------------
   @Test
   fun coveragePercent() {
      assertEquals(64, SweepWords.coveragePercent(0.636f))
      assertEquals(100, SweepWords.coveragePercent(1.7f))
      assertEquals(0, SweepWords.coveragePercent(-0.2f))
      assertEquals(0, SweepWords.coveragePercent(Float.NaN))
   }

   // --------------------------------------------------------------------
   // Thirds of the screen, with the middle called "centre".
   // --------------------------------------------------------------------
   @Test
   fun positions() {
      assertEquals("upper left", PositionWords.describe(0.1f, 0.1f))
      assertEquals("centre", PositionWords.describe(0.5f, 0.5f))
      assertEquals("middle right", PositionWords.describe(0.9f, 0.5f))
      assertEquals("lower middle", PositionWords.describe(0.5f, 0.95f))
      assertEquals("upper left", PositionWords.describe(Float.NaN, -3f))
   }

   // --------------------------------------------------------------------
   // A ring's spoken text names its level, place and meaning.
   // --------------------------------------------------------------------
   @Test
   fun ringDescription() {
      val text = SweepWords.ringDescription(
         CandidateOverlay(4, 0.9f, 0.1f, LockLevel.CONFIRMED),
      )
      assertTrue(text.startsWith("Camera confirmed at upper right."))
      assertTrue(text.contains("confirmed by infrared glow"))
   }

   // --------------------------------------------------------------------
   // Only LOCKED and CONFIRMED count as a camera; every drawn level has
   // a tag word.
   // --------------------------------------------------------------------
   @Test
   fun levelWords() {
      assertTrue(LevelWords.isCamera(LockLevel.LOCKED))
      assertTrue(LevelWords.isCamera(LockLevel.CONFIRMED))
      assertTrue(!LevelWords.isCamera(LockLevel.LENS_LIKE))
      assertEquals("", LevelWords.tag(LockLevel.NONE))
      LockLevel.entries.filter { it != LockLevel.NONE }.forEach {
         assertTrue(LevelWords.tag(it).isNotBlank())
      }
   }
}
// ===== end SweepWordsTest =====
