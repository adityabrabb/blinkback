// =======================================================================
// ContrastTest.kt
// Every text-on-fill pair the screens use clears WCAG contrast: 4.5:1
// for normal text, 3:1 for large display text and graphics (rings).
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.StampKind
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
   // Body and dim text on the page and on panels.
   // --------------------------------------------------------------------
   @Test
   fun bodyText() {
      check("paper/kajal", Palette.PAPER, Palette.KAJAL, normal)
      check("dim/kajal", Palette.DIM, Palette.KAJAL, normal)
      check("paper/panel", Palette.PAPER, Palette.PANEL, normal)
      check("dim/panel", Palette.DIM, Palette.PANEL, normal)
      check("haldi/kajal", Palette.HALDI, Palette.KAJAL, normal)
      check("haldi/panel", Palette.HALDI, Palette.PANEL, normal)
   }

   // --------------------------------------------------------------------
   // Every button and stamp kind, enabled and disabled.
   // --------------------------------------------------------------------
   @Test
   fun buttonsAndStamps() {
      ButtonKind.entries.forEach {
         check("button $it", it.ink, it.fill, normal)
      }
      check("button disabled", Palette.DIM, Palette.KAJAL, normal)
      StampKind.entries.forEach {
         check("stamp $it", it.ink, it.fill, normal)
      }
   }

   // --------------------------------------------------------------------
   // Sindoor is only used for large headlines and ring strokes, which
   // need 3:1.
   // --------------------------------------------------------------------
   @Test
   fun largeTextAndGraphics() {
      check("sindoor headline", Palette.SINDOOR, Palette.KAJAL, large)
      check("dim ring", Palette.DIM, Palette.KAJAL, large)
   }
}
// ===== end ContrastTest =====
