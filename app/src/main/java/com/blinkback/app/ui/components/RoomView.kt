// =======================================================================
// RoomView.kt
// The drawn room with a marker on each place to check. Markers differ
// by shape as well as colour. The drawing only repeats what the lists
// and titles say, so TalkBack reads one sentence for all of it.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.core.Spot
import com.blinkback.app.ui.state.RoomMark
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette

// ----- Parts of a marker, as shares of its radius.
private const val LINE = 0.28f
private const val HALO = 2.1f
private const val GLYPH = 0.42f
private const val HALO_ALPHA = 0.28f

// -----------------------------------------------------------------------
// The room. Set only the width; the height follows.
//   description   the same facts in words, for TalkBack
//   small         smaller markers with no sign inside
// -----------------------------------------------------------------------
@Composable
fun RoomView(
   marks: Map<Spot, RoomMark>,
   description: String,
   modifier: Modifier = Modifier,
   small: Boolean = false,
) {
   val radius = if (small) Dims.MARK_SMALL else Dims.MARK
   Canvas(
      modifier
         .aspectRatio(ROOM_ASPECT)
         .semantics { contentDescription = description },
   ) {
      val pen = RoomPen(this)
      pen.drawRoom()
      // ----- The place that matters most is drawn last, on top.
      marks.entries.sortedBy { priority(it.value) }.forEach { (spot, mark) ->
         drawMark(mark, pen.at(roomPoint(spot)), radius.toPx(), !small)
      }
   }
}

private fun priority(mark: RoomMark): Int = when (mark) {
   RoomMark.FOUND -> 2
   RoomMark.NOW, RoomMark.CHECK -> 1
   else -> 0
}

// -----------------------------------------------------------------------
// One marker: hollow while waiting, glowing while being checked, then a
// tick, a "!" to look again, a dash when skipped, or the red camera dot.
// -----------------------------------------------------------------------
private fun DrawScope.drawMark(
   mark: RoomMark,
   at: Offset,
   r: Float,
   sign: Boolean,
) {
   when (mark) {
      RoomMark.TODO -> ringDot(Palette.SURFACE, Palette.INK, at, r)
      RoomMark.SKIPPED -> {
         ringDot(Palette.SURFACE, Palette.INK_SOFT, at, r)
         if (sign) line(Palette.INK_SOFT, at, r, -1f to 0f, 1f to 0f)
      }
      RoomMark.NOW -> {
         drawCircle(Palette.GLOW.copy(alpha = HALO_ALPHA * 2), r * HALO, at)
         ringDot(Palette.GLOW, Palette.SURFACE, at, r)
      }
      RoomMark.CLEAR -> {
         ringDot(Palette.SAGE, Palette.SURFACE, at, r)
         if (sign) {
            line(Palette.SURFACE, at, r, -1f to 0.1f, -0.25f to 0.8f)
            line(Palette.SURFACE, at, r, -0.25f to 0.8f, 1f to -0.7f)
         }
      }
      RoomMark.CHECK -> {
         ringDot(Palette.AMBER, Palette.SURFACE, at, r)
         if (sign) {
            line(Palette.SURFACE, at, r, 0f to -1.1f, 0f to 0.2f)
            line(Palette.SURFACE, at, r, 0f to 1f, 0f to 1.05f)
         }
      }
      RoomMark.FOUND -> {
         drawCircle(Palette.RED.copy(alpha = HALO_ALPHA), r * HALO * 1.4f, at)
         drawCircle(Palette.RED.copy(alpha = HALO_ALPHA), r * HALO, at)
         ringDot(Palette.RED, Palette.SURFACE, at, r * 1.2f)
      }
   }
}

// -----------------------------------------------------------------------
// A filled dot with an outline, the base of every marker.
// -----------------------------------------------------------------------
private fun DrawScope.ringDot(fill: Color, edge: Color, at: Offset, r: Float) {
   drawCircle(fill, r, at)
   drawCircle(edge, r, at, style = Stroke(r * LINE))
}

// -----------------------------------------------------------------------
// One stroke of a sign, from and to given in glyph units round "at".
// -----------------------------------------------------------------------
private fun DrawScope.line(
   color: Color,
   at: Offset,
   r: Float,
   from: Pair<Float, Float>,
   to: Pair<Float, Float>,
) {
   val g = r * GLYPH
   drawLine(
      color,
      Offset(at.x + from.first * g, at.y + from.second * g),
      Offset(at.x + to.first * g, at.y + to.second * g),
      r * LINE, StrokeCap.Round,
   )
}
// ===== end RoomView =====
