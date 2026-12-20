// =======================================================================
// RoomPen.kt
// Draws flat shapes and boxes of a small room seen from above one
// corner. x runs down the right wall, y down the left wall, z is up;
// the floor is ROOM_SIDE units square.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp

// ----- Room size in drawing units.
const val ROOM_SIDE = 10f
const val ROOM_HEIGHT = 7f

// ----- How far right and down one floor unit moves on screen (30 degrees).
const val ISO_X = 0.866f
const val ISO_Y = 0.5f

// ----- Width / height of the whole drawing.
const val ROOM_ASPECT =
   2f * ROOM_SIDE * ISO_X / (2f * ROOM_SIDE * ISO_Y + ROOM_HEIGHT)

// ----- The two visible sides of a box are darker than its top.
private const val LEFT_SHADE = 0.10f
private const val RIGHT_SHADE = 0.20f

// -----------------------------------------------------------------------
// A point in the room.
// -----------------------------------------------------------------------
data class RoomPoint(val x: Float, val y: Float, val z: Float)

// -----------------------------------------------------------------------
// A box: its corner nearest the back of the room, its size, its colour.
// -----------------------------------------------------------------------
data class Block(
   val x: Float,
   val y: Float,
   val z: Float,
   val w: Float,
   val d: Float,
   val h: Float,
   val color: Color,
)

// -----------------------------------------------------------------------
// Draws onto one canvas, scaled so the room fills its width.
// -----------------------------------------------------------------------
class RoomPen(private val scope: DrawScope) {

   private val unit = scope.size.width / (2f * ROOM_SIDE * ISO_X)

   // --------------------------------------------------------------------
   // Where a room point lands on the canvas.
   // --------------------------------------------------------------------
   fun at(p: RoomPoint): Offset = Offset(
      scope.size.width / 2f + (p.x - p.y) * ISO_X * unit,
      (ROOM_HEIGHT + (p.x + p.y) * ISO_Y - p.z) * unit,
   )

   // --------------------------------------------------------------------
   // A flat shape. The thin stroke closes hairline gaps between faces.
   // --------------------------------------------------------------------
   fun face(color: Color, vararg corners: RoomPoint) {
      val path = Path()
      corners.forEachIndexed { i, p ->
         val o = at(p)
         if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
      }
      path.close()
      scope.drawPath(path, color)
      if (color.alpha == 1f) scope.drawPath(path, color, style = Stroke(1f))
   }

   // --------------------------------------------------------------------
   // A rectangle on the floor, the left wall (x = 0) or the right wall
   // (y = 0), given its two opposite corners.
   // --------------------------------------------------------------------
   fun floor(c: Color, x0: Float, y0: Float, x1: Float, y1: Float) = face(
      c, RoomPoint(x0, y0, 0f), RoomPoint(x1, y0, 0f),
      RoomPoint(x1, y1, 0f), RoomPoint(x0, y1, 0f),
   )

   fun leftWall(c: Color, y0: Float, z0: Float, y1: Float, z1: Float) = face(
      c, RoomPoint(0f, y0, z0), RoomPoint(0f, y1, z0),
      RoomPoint(0f, y1, z1), RoomPoint(0f, y0, z1),
   )

   fun rightWall(c: Color, x0: Float, z0: Float, x1: Float, z1: Float) = face(
      c, RoomPoint(x0, 0f, z0), RoomPoint(x1, 0f, z0),
      RoomPoint(x1, 0f, z1), RoomPoint(x0, 0f, z1),
   )

   // --------------------------------------------------------------------
   // A box: left side, right side, then the top.
   // --------------------------------------------------------------------
   fun box(b: Block) {
      val (x1, y1, z1) = Triple(b.x + b.w, b.y + b.d, b.z + b.h)
      face(
         shade(b.color, LEFT_SHADE), RoomPoint(b.x, y1, b.z),
         RoomPoint(x1, y1, b.z), RoomPoint(x1, y1, z1),
         RoomPoint(b.x, y1, z1),
      )
      face(
         shade(b.color, RIGHT_SHADE), RoomPoint(x1, b.y, b.z),
         RoomPoint(x1, y1, b.z), RoomPoint(x1, y1, z1),
         RoomPoint(x1, b.y, z1),
      )
      face(
         b.color, RoomPoint(b.x, b.y, z1), RoomPoint(x1, b.y, z1),
         RoomPoint(x1, y1, z1), RoomPoint(b.x, y1, z1),
      )
   }

   private fun shade(c: Color, amount: Float): Color =
      lerp(c, Color.Black, amount).copy(alpha = c.alpha)
}
// ===== end RoomPen =====
