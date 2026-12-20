// =======================================================================
// ContrastTest.kt
// Every text-on-fill pair the screens use clears WCAG contrast: 4.5:1
// for normal text, 3:1 for large display text and graphics (rings).
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.Tone
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class ContrastTest {

   private val normal = 4.5f
   private val large = 3.0f
   private val flare = 0.05f

   // --------------------------------------------------------------------
   // WCAG contrast ratio of two colours.
   // --------------------------------------------------------------------
   private fun ratio(a: Color, b: Color): Float {
      val la = a.luminance() + flare
      val lb = b.luminance() + flare
      return max(la, lb) / min(la, lb)
   }

   // --------------------------------------------------------------------
   // Asserts a pair clears the bar, naming the pair when it fails.
   // --------------------------------------------------------------------
   private fun check(name: String, ink: Color, fill: Color, bar: Float) {
      val r = ratio(ink, fill)
      assertTrue("$name is $r, needs $bar", r >= bar)
   }

   // --------------------------------------------------------------------
   // Text on the light page, on a white group, and on the dark sweep.
   // --------------------------------------------------------------------
   @Test
   fun bodyText() {
      for (fill in listOf(Palette.GROUND, Palette.SURFACE)) {
         check("ink", Palette.INK, fill, normal)
         check("soft ink", Palette.INK_SOFT, fill, normal)
         check("red", Palette.RED, fill, normal)
         Tone.entries.forEach { check("tone $it", it.ink, fill, normal) }
      }
      check("night ink", Palette.NIGHT_INK, Palette.NIGHT, normal)
      check("night soft", Palette.NIGHT_SOFT, Palette.NIGHT, normal)
      check("light hint", Palette.RING_MAYBE, Palette.NIGHT, normal)
   }

   // --------------------------------------------------------------------
   // Every button kind, enabled and disabled.
   // --------------------------------------------------------------------
   @Test
   fun buttons() {
      ButtonKind.entries.forEach {
         check("button $it", it.ink, it.fill, normal)
      }
      check("button disabled", Palette.INK_SOFT, Palette.LINE, normal)
   }

   // --------------------------------------------------------------------
   // Rings, the meter and the switch are graphics: 3:1. Ring labels are
   // text in the ring's colour, so the rings clear 4.5:1 as well.
   // --------------------------------------------------------------------
   @Test
   fun graphics() {
      check("lens ring", Palette.RING_LENS, Palette.NIGHT, normal)
      check("maybe ring", Palette.RING_MAYBE, Palette.NIGHT, normal)
      check("meter", Palette.NIGHT_PINE, Palette.NIGHT_RAISED, large)
      check("switch on", Palette.PINE, Palette.SURFACE, large)
   }
}
// ===== end ContrastTest =====
