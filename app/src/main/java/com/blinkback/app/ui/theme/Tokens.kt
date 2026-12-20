// =======================================================================
// Tokens.kt
// The one place colours, sizes and type sizes live. Screens use these
// names, never raw values. Warm and light, with the dark kept behind
// the camera picture.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// -----------------------------------------------------------------------
// Colours. Each has one job: ink is the main button, sage is done, red
// is only ever a camera, amber is "look again". ContrastTest checks
// the pairs.
// -----------------------------------------------------------------------
object Palette {
   val GROUND = Color(0xFFFBF4EC)       // page
   val SURFACE = Color(0xFFFFFDFA)      // a group of rows
   val INK = Color(0xFF33302E)          // main text, main button
   val INK_SOFT = Color(0xFF6B5F57)     // secondary text
   val LINE = Color(0xFFEFE4D8)         // hairline between rows
   val TRACK = Color(0xFFD2C5B8)        // a switch that is off
   val SAND = Color(0xFFF1E3D4)         // quiet button, meter track
   val SAGE = Color(0xFF35705F)         // done, nothing seen
   val RED = Color(0xFFB93525)          // a camera was found
   val AMBER = Color(0xFF875100)        // look again, skipped
   val GLOW = Color(0xFFFFB629)         // the place being checked

   // ----- Over the camera picture.
   val NIGHT = Color(0xFF211D1A)        // behind the picture
   val NIGHT_INK = Color(0xFFFBF4EC)    // text
   val RING_LENS = Color(0xFFFF8F7C)    // ring on a lens
   val RING_MAYBE = Color(0xFFFFC85C)   // ring to check by hand
}

// -----------------------------------------------------------------------
// The drawn room's own colours. They carry no meaning.
// -----------------------------------------------------------------------
object RoomColors {
   val FLOOR = Color(0xFFEBCDB2)
   val RUG = Color(0xFFF5E2D0)
   val TILE = Color(0xFFDCE7E6)
   val WALL = Color(0xFFBDD3CD)
   val WALL_LIGHT = Color(0xFFCFE0DB)
   val WOOD = Color(0xFFC98F6B)
   val WOOD_DARK = Color(0xFFB97F5E)
   val LINEN = Color(0xFFFFFBF5)
   val BLANKET = Color(0xFFF2B79B)
   val LAMP = Color(0xFFFFD98A)
   val SKY = Color(0xFF9CC3D6)
   val SKY_LIGHT = Color(0xFFE4F0F2)
   val GLASS = Color(0x66B5D3DE)
}

object Space {
   val XS = 4.dp
   val S = 8.dp
   val M = 16.dp
   val L = 24.dp
   val XL = 40.dp
   val TOUCH_MIN = 56.dp             // smallest tap target
   val RING_STROKE = 3.dp            // lock ring line width
}

// -----------------------------------------------------------------------
// Type sizes (body never below 16 sp).
// -----------------------------------------------------------------------
object TypeSize {
   val TITLE = 34.sp
   val HEADING = 23.sp
   val BODY = 17.sp
   val LABEL = 15.sp
}
// ===== end Tokens =====
