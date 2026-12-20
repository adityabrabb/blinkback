// =======================================================================
// Tokens.kt
// The one place colours, sizes and type sizes live. Screens use these
// names, never raw values. Reading screens are light and quiet. The
// sweep is dark, because it is used in a dimmed room.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// -----------------------------------------------------------------------
// Colours. Each has one job: pine is "tap this" or "done", red is only
// ever a camera, amber is "look again". ContrastTest checks the pairs.
// -----------------------------------------------------------------------
object Palette {
   val GROUND = Color(0xFFF2F4F2)       // page behind the groups
   val SURFACE = Color(0xFFFFFFFF)      // a group of rows
   val INK = Color(0xFF1C2321)          // main text
   val INK_SOFT = Color(0xFF59645F)     // secondary text
   val LINE = Color(0xFFE3E8E5)         // hairline between rows
   val TRACK = Color(0xFFC3CCC8)        // a switch that is off
   val PINE = Color(0xFF23675A)         // main action, done
   val PINE_SOFT = Color(0xFFE0ECE8)    // quiet button
   val RED = Color(0xFFB2382C)          // a camera was found
   val AMBER = Color(0xFF7D5300)        // look again, skipped

   // ----- The sweep screen.
   val NIGHT = Color(0xFF131817)        // page
   val NIGHT_RAISED = Color(0xFF29312E) // quiet button, meter track
   val NIGHT_INK = Color(0xFFEDF2F0)    // main text
   val NIGHT_SOFT = Color(0xFFAAB6B1)   // secondary text
   val NIGHT_PINE = Color(0xFF8CCFBE)   // main action, progress
   val RING_LENS = Color(0xFFFF8375)    // ring on a lens
   val RING_MAYBE = Color(0xFFF3C75F)   // ring to check by hand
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
   val TITLE = 30.sp
   val HEADING = 20.sp
   val BODY = 16.sp
   val LABEL = 14.sp
}
// ===== end Tokens =====
