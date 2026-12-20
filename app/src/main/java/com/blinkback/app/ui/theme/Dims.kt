// =======================================================================
// Dims.kt
// Drawing sizes for single components, kept apart from Tokens.kt's
// shared spacing so each can be tuned on its own.
// =======================================================================
package com.blinkback.app.ui.theme

import androidx.compose.ui.unit.dp

// -----------------------------------------------------------------------
// Sizes for components. Names say what they size.
// -----------------------------------------------------------------------
object Dims {
   val MARK = 10.dp                // marker radius in the big room
   val MARK_SMALL = 5.dp           // marker radius in the small room
   val ROOM_SMALL = 132.dp         // width of the sweep's small room
   val SHEET_RADIUS = 32.dp        // top corners of the sweep's sheet
   val RING_SIZE = 72.dp           // lock ring box
   val RING_DASH = 6.dp            // dash and gap of the dashed ring
   val RING_DOT = 7.dp             // centre dot on a confirmed ring
   val GROUP_RADIUS = 20.dp        // corners of a group of rows
   val BUTTON_RADIUS = 28.dp       // fully rounded at TOUCH_MIN height
   val LABEL_RADIUS = 10.dp        // corners of a ring's label
   val HAIRLINE = 1.dp             // line between rows
   val METER_HEIGHT = 6.dp         // coverage meter bar
   val NUMERAL_COLUMN = 20.dp      // width of a step number
   val SWITCH_WIDTH = 48.dp
   val SWITCH_HEIGHT = 28.dp
   val SWITCH_INSET = 3.dp         // gap round the switch's knob
   const val RING_FILL_ALPHA = 0.22f // confirmed ring's fill
   const val SWEEP_PANEL_MAX = 0.55f // sweep panel's most screen share
}
// ===== end Dims =====
