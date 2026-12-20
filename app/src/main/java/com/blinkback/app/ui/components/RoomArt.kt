// =======================================================================
// RoomArt.kt
// The furniture of the drawn room and where each place to check sits.
// It is a standard room, not a map of the user's own. Pieces are listed
// back to front, because each is painted over the ones before it.
// =======================================================================
package com.blinkback.app.ui.components

import com.blinkback.app.core.Spot
import com.blinkback.app.ui.theme.RoomColors as C

// -----------------------------------------------------------------------
// Where the marker for a place goes.
// -----------------------------------------------------------------------
fun roomPoint(spot: Spot): RoomPoint = when (spot) {
   Spot.BED -> RoomPoint(4.2f, 2.5f, 2.2f)
   Spot.SHOWER -> RoomPoint(8.5f, 1.4f, 1.6f)
   Spot.TOILET -> RoomPoint(8.3f, 4.4f, 1.3f)
   Spot.MIRROR -> RoomPoint(0f, 8.5f, 3.6f)
   Spot.CHANGING_SPOT -> RoomPoint(4.6f, 7.6f, 0f)
   Spot.SOCKETS -> RoomPoint(0f, 6.9f, 1.7f)
   Spot.CHARGERS -> RoomPoint(1.8f, 5.6f, 0.9f)
   Spot.SMOKE_DETECTOR -> RoomPoint(0f, 2.6f, 6f)
   Spot.CLOCK_OR_DECOR -> RoomPoint(5.5f, 0f, 4.7f)
   Spot.GEYSER_OR_VENT -> RoomPoint(8.8f, 0.9f, 5.5f)
}

private val BEDROOM = listOf(
   Block(0.10f, 0.4f, 0f, 0.35f, 4.2f, 3f, C.WOOD_DARK),    // headboard
   Block(0.45f, 0.5f, 0f, 5.9f, 4f, 0.8f, C.WOOD),          // bed frame
   Block(0.50f, 0.6f, 0.8f, 5.8f, 3.8f, 0.7f, C.LINEN),     // mattress
   Block(2.60f, 0.55f, 0.85f, 3.75f, 3.9f, 0.85f, C.BLANKET),
   Block(0.70f, 0.9f, 1.5f, 1.3f, 1.4f, 0.45f, C.LINEN),    // pillows
   Block(0.70f, 2.7f, 1.5f, 1.3f, 1.4f, 0.45f, C.LINEN),
   Block(0.30f, 4.9f, 0f, 1.5f, 1.5f, 1.5f, C.WOOD_DARK),   // side table
   Block(0.75f, 5.35f, 1.5f, 0.5f, 0.5f, 0.9f, C.LINEN),    // lamp
   Block(0.50f, 5.1f, 2.4f, 1f, 1f, 0.9f, C.LAMP),
)

private val BATHROOM = listOf(
   Block(7.6f, 0f, 4.9f, 1.8f, 0.9f, 1.2f, C.LINEN),        // geyser
   Block(7.1f, 0.1f, 0f, 2.8f, 2.6f, 0.25f, C.LINEN),       // shower tray
   Block(6.9f, 0f, 0f, 0.15f, 5.6f, 2.2f, C.GLASS),         // low screen
   Block(7.1f, 2.7f, 0.25f, 2.8f, 0.1f, 3.6f, C.GLASS),     // shower glass
   Block(7.1f, 3.8f, 0f, 0.6f, 1.3f, 1.9f, C.LINEN),        // toilet tank
   Block(7.7f, 3.9f, 0f, 1.4f, 1.1f, 0.9f, C.LINEN),        // toilet seat
)

// -----------------------------------------------------------------------
// Paints the empty room, then everything in it.
// -----------------------------------------------------------------------
fun RoomPen.drawRoom() {
   floor(C.FLOOR, 0f, 0f, ROOM_SIDE, ROOM_SIDE)
   rightWall(C.WALL_LIGHT, 0f, 0f, ROOM_SIDE, ROOM_HEIGHT)
   leftWall(C.WALL, 0f, 0f, ROOM_SIDE, ROOM_HEIGHT)
   floor(C.TILE, 6.9f, 0f, ROOM_SIDE, 5.6f)
   floor(C.RUG, 2.4f, 5.9f, 7.2f, 9.3f)
   drawWalls()
   BEDROOM.forEach { box(it) }
   BATHROOM.forEach { box(it) }
}

// -----------------------------------------------------------------------
// What hangs on the two walls: window, picture, mirror, switch board
// and smoke detector.
// -----------------------------------------------------------------------
private fun RoomPen.drawWalls() {
   rightWall(C.LINEN, 1.5f, 3.3f, 4.1f, 5.9f)
   rightWall(C.SKY, 1.7f, 3.5f, 2.7f, 5.7f)
   rightWall(C.SKY, 2.9f, 3.5f, 3.9f, 5.7f)
   rightWall(C.WOOD, 4.9f, 4f, 6.1f, 5.4f)
   rightWall(C.LAMP, 5.1f, 4.2f, 5.9f, 5.2f)
   leftWall(C.WOOD, 7.6f, 0.9f, 9.4f, 5.4f)
   leftWall(C.SKY_LIGHT, 7.8f, 1.1f, 9.2f, 5.2f)
   leftWall(C.LINEN, 6.5f, 1.3f, 7.3f, 2.1f)
   box(Block(0f, 2.2f, 5.8f, 0.3f, 0.8f, 0.4f, C.LINEN))
}
// ===== end RoomArt =====
