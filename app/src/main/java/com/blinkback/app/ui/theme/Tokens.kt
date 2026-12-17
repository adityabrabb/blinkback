// =======================================================================
// Tokens.kt
// The one place colours, sizes and timings live. Screens use these
// names, never raw values. Palette is the pitch deck's:
// kajal black, haldi yellow, sindoor red, paper.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// -----------------------------------------------------------------------
// Colours.
// -----------------------------------------------------------------------
object Palette {
   val KAJAL = Color(0xFF121012)     // background
   val HALDI = Color(0xFFFFC21A)     // the lock ring, anything you press
   val SINDOOR = Color(0xFFE8341C)   // a find, danger, the lens dot
   val PAPER = Color(0xFFF2EADB)     // body text on dark
   val DIM = Color(0xFF9A9088)       // secondary text
   val PANEL = Color(0xFF1E1A1C)     // raised panels on kajal
   val SINDOOR_DEEP = Color(0xFFC4280F) // fill behind paper text, 4.5:1
   val HALDI_GHOST = Color(0x1FFFC21A)  // backdrop; text over it stays 3:1
}

// -----------------------------------------------------------------------
// Spacing and sizes.
// -----------------------------------------------------------------------
object Space {
   val XS = 4.dp
   val S = 8.dp
   val M = 16.dp
   val L = 24.dp
   val XL = 40.dp
   val TOUCH_MIN = 56.dp             // smallest tap target
   val RING_STROKE = 4.dp            // lock ring line width
}

// -----------------------------------------------------------------------
// Type sizes (body never below 16 sp).
// -----------------------------------------------------------------------
object TypeSize {
   val HERO = 44.sp
   val TITLE = 28.sp
   val BODY = 17.sp
   val LABEL = 13.sp
}
// ===== end Tokens =====
