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
   // Text on the raat page and on chuna paper cards.
   // --------------------------------------------------------------------
   @Test
   fun bodyText() {
      check("chuna/raat", Palette.CHUNA, Palette.RAAT, normal)
      check("mist/raat", Palette.MIST, Palette.RAAT, normal)
      check("genda/raat", Palette.GENDA, Palette.RAAT, normal)
      check("firozi/raat", Palette.FIROZI, Palette.RAAT, normal)
      check("rani/raat", Palette.RANI, Palette.RAAT, normal)
      check("raat/chuna", Palette.RAAT, Palette.CHUNA, normal)
      check("ink dim/chuna", Palette.INK_DIM, Palette.CHUNA, normal)
      check("rani deep/chuna", Palette.RANI_DEEP, Palette.CHUNA, normal)
      check("firozi deep/chuna", Palette.FIROZI_DEEP, Palette.CHUNA, normal)
      check("genda deep/chuna", Palette.GENDA_DEEP, Palette.CHUNA, normal)
   }

   // --------------------------------------------------------------------
   // Every button and stamp kind, enabled and disabled.
   // --------------------------------------------------------------------
   @Test
   fun buttonsAndStamps() {
      ButtonKind.entries.forEach {
         check("button $it", it.ink, it.fill, normal)
      }
      check("button disabled", Palette.MIST, Palette.RAAT, normal)
      StampKind.entries.forEach {
         check("stamp $it", it.ink, it.fill, normal)
      }
   }

   // --------------------------------------------------------------------
   // Rings and the coverage meter are graphics on the dark feed: 3:1.
   // --------------------------------------------------------------------
   @Test
   fun largeTextAndGraphics() {
      check("rani ring", Palette.RANI, Palette.RAAT, large)
      check("genda ring", Palette.GENDA, Palette.RAAT, large)
      check("rani meter on plum", Palette.RANI, Palette.PLUM, large)
   }
}
// ===== end ContrastTest =====
