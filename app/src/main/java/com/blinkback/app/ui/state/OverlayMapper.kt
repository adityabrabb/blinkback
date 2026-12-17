// =======================================================================
// OverlayMapper.kt
// Turns lock results in camera-frame pixels into overlays in 0..1
// preview coordinates. Sensors are mounted sideways, so the point is
// rotated by the sensor orientation before it reaches the screen.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.ui.UiConstants

// -----------------------------------------------------------------------
// Pure mapping from frame space to preview space.
// -----------------------------------------------------------------------
object OverlayMapper {

   private const val QUARTER_TURN = 90
   private const val FULL_TURN = 360

   // --------------------------------------------------------------------
   // Overlays for every result worth drawing (LENS_LIKE and above),
   // strongest first so the top ring is drawn last and stays on top.
   //   frameWidth, frameHeight   size of the frame the pixels came from
   //   rotationDeg               sensor orientation, clockwise degrees
   //   mirrored                  true for a front camera preview
   // A frame size of zero or less gives no overlays instead of dividing
   // by zero.
   // --------------------------------------------------------------------
   fun map(
      results: List<LockResult>,
      frameWidth: Int,
      frameHeight: Int,
      rotationDeg: Int,
      mirrored: Boolean,
   ): List<CandidateOverlay> {
      if (frameWidth <= 0 || frameHeight <= 0) return emptyList()
      return results
         .filter { it.level != LockLevel.NONE }
         .sortedBy { it.level }
         .map { r ->
            val u = clamp(r.candidate.x / frameWidth)
            val v = clamp(r.candidate.y / frameHeight)
            val (x, y) = rotate(u, v, rotationDeg)
            val sx = if (mirrored) UiConstants.NORM_MAX - x else x
            CandidateOverlay(r.candidate.id, sx, y, r.level)
         }
   }

   // --------------------------------------------------------------------
   // Rotates a normalised point clockwise by the sensor orientation.
   // Angles are wrapped to 0..359 and snapped to the nearest quarter
   // turn, so a bad value still gives a usable point.
   // --------------------------------------------------------------------
   fun rotate(u: Float, v: Float, rotationDeg: Int): Pair<Float, Float> {
      val one = UiConstants.NORM_MAX
      // ----- Cases are quarter-turn counts: 90, 180 and 270 degrees.
      return when (quarterTurns(rotationDeg)) {
         1 -> Pair(one - v, u)
         2 -> Pair(one - u, one - v)
         3 -> Pair(v, one - u)
         else -> Pair(u, v)
      }
   }

   // --------------------------------------------------------------------
   // Number of clockwise quarter turns, 0..3, for any integer angle.
   // --------------------------------------------------------------------
   fun quarterTurns(rotationDeg: Int): Int {
      val wrapped = ((rotationDeg % FULL_TURN) + FULL_TURN) % FULL_TURN
      val half = QUARTER_TURN / 2
      return ((wrapped + half) / QUARTER_TURN) % (FULL_TURN / QUARTER_TURN)
   }

   // --------------------------------------------------------------------
   // Keeps a coordinate inside 0..1; NaN becomes 0 so the ring still
   // lands on screen instead of vanishing.
   // --------------------------------------------------------------------
   private fun clamp(value: Float): Float =
      if (value.isNaN()) UiConstants.NORM_MIN
      else value.coerceIn(UiConstants.NORM_MIN, UiConstants.NORM_MAX)
}
// ===== end OverlayMapper =====
