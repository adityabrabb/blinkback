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
   // weakest first, so the strongest ring is drawn last and stays on top.
   //   frameWidth, frameHeight   size of the frame the pixels came from
   //   rotationDeg               sensor orientation, clockwise degrees
   //   mirrored                  true for a front camera preview
   // A frame size of zero or less gives no overlays instead of dividing
   // by zero. A result whose point is NaN or off the frame is dropped:
   // a ring at the frame edge would claim a glint where none was seen.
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
         .mapNotNull { r ->
            val u = normalise(r.candidate.x, frameWidth)
            val v = normalise(r.candidate.y, frameHeight)
            if (u == null || v == null) return@mapNotNull null
            val (x, y) = rotate(u, v, rotationDeg)
            val sx = if (mirrored) UiConstants.NORM_MAX - x else x
            CandidateOverlay(r.candidate.id, sx, y, r.level)
         }
   }

   // --------------------------------------------------------------------
   // Shape of the preview (width / height) for a frame turned upright
   // by the sensor orientation, for SweepState.previewAspect. A bad
   // frame size gives the default shape rather than zero or infinity.
   // --------------------------------------------------------------------
   fun previewAspect(
      frameWidth: Int,
      frameHeight: Int,
      rotationDeg: Int,
   ): Float {
      if (frameWidth <= 0 || frameHeight <= 0) {
         return UiConstants.DEFAULT_PREVIEW_ASPECT
      }
      val sideways = quarterTurns(rotationDeg) % 2 == 1
      val w = if (sideways) frameHeight else frameWidth
      val h = if (sideways) frameWidth else frameHeight
      return w.toFloat() / h.toFloat()
   }

   // --------------------------------------------------------------------
   // An aspect ratio safe to lay out: NaN, infinite, zero or negative
   // values fall back to the default shape instead of crashing layout.
   // --------------------------------------------------------------------
   fun safeAspect(aspect: Float): Float =
      if (aspect.isFinite() && aspect > 0f) aspect
      else UiConstants.DEFAULT_PREVIEW_ASPECT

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
   // A pixel coordinate as 0..1 of the frame side, or null when it is
   // NaN or further off the frame than EDGE_TOLERANCE_PX. Points within
   // the tolerance are clamped onto the edge.
   // --------------------------------------------------------------------
   private fun normalise(value: Float, size: Int): Float? {
      val tol = UiConstants.EDGE_TOLERANCE_PX
      if (!value.isFinite() || value < -tol || value > size + tol) {
         return null
      }
      return (value / size).coerceIn(
         UiConstants.NORM_MIN, UiConstants.NORM_MAX,
      )
   }
}
// ===== end OverlayMapper =====
