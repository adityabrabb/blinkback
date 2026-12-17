// =======================================================================
// Tokens.kt
// The one place colours, sizes and timings live. Screens use these
// names, never raw values. Palette is the painted-sign set: raat
// night, rani pink, genda marigold, firozi turquoise, chuna paper.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// -----------------------------------------------------------------------
// Colours. Each has one job, so a colour always means the same thing.
// Contrast is checked for the pairs used: text on RAAT, text on CHUNA
// paper (the *_DEEP inks), and RAAT text on RANI, GENDA and FIROZI.
// -----------------------------------------------------------------------
object Palette {
   val RAAT = Color(0xFF1D0F2B)        // night: the ground, ink on fills
   val PLUM = Color(0xFF2C1A3F)        // raised strips on raat
   val RANI = Color(0xFFFF2E88)        // a lens: rings, lock stamps, CTA
   val GENDA = Color(0xFFFFB81C)       // numbers, skipped, kickers
   val FIROZI = Color(0xFF2EE6D6)      // a check passed, secondary taps
   val CHUNA = Color(0xFFFFF3D6)       // paper: cards you read; text
   val MIST = Color(0xFFBFAFCB)        // secondary text on raat (8:1)
   val INK_DIM = Color(0xFF5B4A6B)     // secondary text on chuna (7:1)
   val RANI_DEEP = Color(0xFFC20058)   // rani text on chuna (5:1)
   val FIROZI_DEEP = Color(0xFF0B6E66) // firozi text on chuna (5:1)
   val GENDA_DEEP = Color(0xFF8A5A00)  // genda text on chuna (5:1)
}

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
