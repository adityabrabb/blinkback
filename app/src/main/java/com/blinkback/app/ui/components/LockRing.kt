// =======================================================================
// LockRing.kt
// The lock ring drawn over a glint: a viewfinder crosshair, four ticks
// and a circle.
//   LOCKED      rani ticks, solid rani circle
//   CONFIRMED   rani ticks, solid rani circle, filled, chuna dot
//   LENS_LIKE   genda ticks, dashed genda circle ("check by hand")
// Every stroke sits on a wider raat stroke so it reads on any preview.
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
// ----- The raat under-stroke is this many times the colour stroke.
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
   CONFIRMED(Palette.RANI, dashed = false, filled = true),
   LOCKED(Palette.RANI, dashed = false, filled = false),
   LENS_LIKE(Palette.GENDA, dashed = true, filled = false),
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
      drawTicks(Palette.RAAT, stroke * UNDER_STROKE)
      drawTicks(style.color, stroke)
      drawCircleMark(style, stroke)
   }
}

// -----------------------------------------------------------------------
// Four crosshair ticks, from just outside the circle to the box edge,
// one on each side.
// -----------------------------------------------------------------------
private fun DrawScope.drawTicks(color: Color, width: Float) {
   val c = center
   val outer = size.minDimension / 2f
   val inner = outer - Dims.RING_TICK.toPx()
   for ((dx, dy) in listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f)) {
      drawLine(
         color,
         Offset(c.x + dx * inner, c.y + dy * inner),
         Offset(c.x + dx * outer, c.y + dy * outer),
         width,
      )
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
      Palette.RAAT, radius,
      style = Stroke(width * UNDER_STROKE, pathEffect = effect),
   )
   drawCircle(style.color, radius, style = Stroke(width, pathEffect = effect))
   if (style.filled) {
      drawCircle(Palette.CHUNA, Dims.RING_DOT.toPx() / 2f)
   }
}
// ===== end LockRing =====
