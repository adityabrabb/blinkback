// =======================================================================
// Dims.kt
// Drawing sizes for the poster look and the lock ring, kept apart from
// Tokens.kt's shared spacing so the ring can be tuned on its own.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.unit.dp

// -----------------------------------------------------------------------
// Sizes for components. Names say what they size.
// -----------------------------------------------------------------------
object Dims {
   val RING_SIZE = 76.dp           // lock ring box, brackets included
   val RING_BRACKET = 16.dp        // corner bracket arm length
   val RING_DASH = 7.dp            // dash and gap of the dashed circle
   val RING_DOT = 7.dp             // centre dot on a confirmed ring
   val BORDER = 3.dp               // poster panel and button outline
   val SHADOW = 5.dp               // hard comic drop-shadow offset
   val RULE = 6.dp                 // thick accent rule on cards
   val METER_HEIGHT = 22.dp        // coverage meter bar
   val METER_GAP = 3.dp            // gap between meter segments
   val NUMERAL_COLUMN = 44.dp      // width of big step numerals
   val BACKDROP_SHIFT = 120.dp     // how far the backdrop word bleeds
   const val METER_SEGMENTS = 10   // coverage blocks, 10% each
   const val STAMP_TILT_DEG = -3f  // rubber-stamp tilt
   const val RING_FILL_ALPHA = 0.28f // confirmed ring's sindoor fill
   const val BACKDROP_TILT_DEG = -8f // tilt of the backdrop word
   const val SWEEP_PANEL_MAX = 0.55f // sweep panel's most screen share
}
// ===== end Dims =====
