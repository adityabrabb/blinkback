// =======================================================================
// FakeCameraFeed.kt
// A drawn stand-in for the live camera in screenshot tests: a dim room
// wall with a switch board, a plugged-in charger and its lens glint,
// placed under the fake rings so the shot reads like a real sweep.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

private val WALL_TOP = Color(0xFF2C2622)
private val WALL_LOW = Color(0xFF15110F)
private val BOARD = Color(0xFF5A544C)
private val HOLE = Color(0xFF1A1714)
private val CHARGER = Color(0xFF0B0A0A)
private val GLINT = Color(0xFFFFF4D6)

// -----------------------------------------------------------------------
// The fake feed, filling its slot.
// -----------------------------------------------------------------------
@Composable
fun FakeCameraFeed() {
   Canvas(Modifier.fillMaxSize()) {
      drawRect(Brush.verticalGradient(listOf(WALL_TOP, WALL_LOW)))
      drawBoard()
      drawCharger()
      drawCircle(GLINT, size.minDimension * 0.012f,
         Offset(size.width * 0.58f, size.height * 0.46f))
      drawCircle(GLINT.copy(alpha = 0.6f), size.minDimension * 0.008f,
         Offset(size.width * 0.80f, size.height * 0.18f))
      drawCircle(GLINT.copy(alpha = 0.4f), size.minDimension * 0.01f,
         Offset(size.width * 0.22f, size.height * 0.70f))
   }
}

// -----------------------------------------------------------------------
// A switch board with two sockets and three switches.
// -----------------------------------------------------------------------
private fun DrawScope.drawBoard() {
   val left = size.width * 0.18f
   val top = size.height * 0.30f
   val w = size.width * 0.64f
   val h = size.height * 0.34f
   drawRoundRect(BOARD, Offset(left, top), Size(w, h), CornerRadius(12f))
   for (i in 0..1) {
      val cx = left + w * (0.22f + 0.22f * i)
      val cy = top + h * 0.62f
      drawCircle(HOLE, h * 0.16f, Offset(cx, cy))
   }
   for (i in 0..2) {
      val x = left + w * (0.62f + 0.11f * i)
      drawRect(HOLE, Offset(x, top + h * 0.2f), Size(w * 0.07f, h * 0.3f))
   }
}

// -----------------------------------------------------------------------
// A black charger block plugged into the right socket.
// -----------------------------------------------------------------------
private fun DrawScope.drawCharger() {
   val w = size.width * 0.16f
   val h = size.height * 0.15f
   val cx = size.width * 0.58f
   val cy = size.height * 0.46f
   drawRoundRect(
      CHARGER, Offset(cx - w / 2f, cy - h / 2f), Size(w, h),
      CornerRadius(10f),
   )
}
// ===== end FakeCameraFeed =====
