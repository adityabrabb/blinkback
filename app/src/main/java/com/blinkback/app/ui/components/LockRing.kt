// =======================================================================
// LockRing.kt
// The lock ring drawn over a glint: four corner brackets and a circle.
//   LOCKED      haldi brackets, dashed haldi circle
//   CONFIRMED   sindoor brackets, solid sindoor circle, filled, dot
//   LENS_LIKE   dim brackets, dashed dim circle ("check by hand")
// Every stroke sits on a wider kajal stroke so it reads on any preview.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.blinkback.app.core.LockLevel
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space

// ----- Circle radius as a share of half the ring box.
private const val CIRCLE_SHARE = 0.62f
// ----- The kajal under-stroke is this many times the colour stroke.
private const val UNDER_STROKE = 2.2f

// -----------------------------------------------------------------------
// How one level is drawn. NONE is listed for completeness; the overlay
// never draws it.
// -----------------------------------------------------------------------
enum class RingStyle(
   val color: Color,
   val dashed: Boolean,
   val filled: Boolean,
) {
   CONFIRMED(Palette.SINDOOR, dashed = false, filled = true),
   LOCKED(Palette.HALDI, dashed = true, filled = false),
   LENS_LIKE(Palette.DIM, dashed = true, filled = false),
   NONE(Color.Transparent, dashed = false, filled = false);

   companion object {

      // -----------------------------------------------------------------
      // The style for a lock level.
      // -----------------------------------------------------------------
      fun of(level: LockLevel): RingStyle = when (level) {
         LockLevel.CONFIRMED -> CONFIRMED
         LockLevel.LOCKED -> LOCKED
         LockLevel.LENS_LIKE -> LENS_LIKE
         LockLevel.NONE -> NONE
      }
   }
}

// -----------------------------------------------------------------------
// Draws the ring for a level into the given modifier's box. Purely
// visual: the caller adds the words and the semantics.
// -----------------------------------------------------------------------
@Composable
fun LockRing(level: LockLevel, modifier: Modifier = Modifier) {
   val style = RingStyle.of(level)
   Canvas(modifier) {
      if (style == RingStyle.NONE) return@Canvas
      val stroke = Space.RING_STROKE.toPx()
      drawBrackets(Palette.KAJAL, stroke * UNDER_STROKE)
      drawBrackets(style.color, stroke)
      drawCircleMark(style, stroke)
   }
}

// -----------------------------------------------------------------------
// Four L-shaped corner brackets at the corners of the box.
// -----------------------------------------------------------------------
private fun DrawScope.drawBrackets(color: Color, width: Float) {
   val arm = Dims.RING_BRACKET.toPx()
   val w = size.width
   val h = size.height
   val inset = width / 2f
   val corners = listOf(
      Triple(Offset(inset, inset), 1f, 1f),
      Triple(Offset(w - inset, inset), -1f, 1f),
      Triple(Offset(inset, h - inset), 1f, -1f),
      Triple(Offset(w - inset, h - inset), -1f, -1f),
   )
   for ((c, dx, dy) in corners) {
      drawLine(color, c, Offset(c.x + dx * arm, c.y), width)
      drawLine(color, c, Offset(c.x, c.y + dy * arm), width)
   }
}

// -----------------------------------------------------------------------
// The centre circle: dashed or solid, with a fill and centre dot for a
// confirmed lens.
// -----------------------------------------------------------------------
private fun DrawScope.drawCircleMark(style: RingStyle, width: Float) {
   val radius = size.minDimension / 2f * CIRCLE_SHARE
   val dash = Dims.RING_DASH.toPx()
   val effect = if (style.dashed) {
      PathEffect.dashPathEffect(floatArrayOf(dash, dash))
   } else {
      null
   }
   if (style.filled) {
      drawCircle(style.color.copy(alpha = Dims.RING_FILL_ALPHA), radius)
   }
   drawCircle(
      Palette.KAJAL, radius,
      style = Stroke(width * UNDER_STROKE, pathEffect = effect),
   )
   drawCircle(style.color, radius, style = Stroke(width, pathEffect = effect))
   if (style.filled) {
      drawCircle(Palette.PAPER, Dims.RING_DOT.toPx() / 2f)
   }
}
// ===== end LockRing =====
