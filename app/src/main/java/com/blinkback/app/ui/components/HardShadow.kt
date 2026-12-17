// =======================================================================
// HardShadow.kt
// A flat, offset drop-shadow block, the comic-panel / screen-print look.
// Soft blurred shadows would read as a stock material app.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.blinkback.app.ui.theme.Dims

// -----------------------------------------------------------------------
// Draws a solid block of the given colour behind the element, shifted
// down and right. Put it before background() in the modifier chain so
// the element paints over it and only the offset edge shows.
// -----------------------------------------------------------------------
fun Modifier.hardShadow(color: Color, offset: Dp = Dims.SHADOW): Modifier =
   drawBehind {
      val px = offset.toPx()
      drawRect(color = color, topLeft = Offset(px, px), size = size)
   }
// ===== end HardShadow =====
