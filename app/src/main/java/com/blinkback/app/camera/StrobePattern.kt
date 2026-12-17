// =======================================================================
// StrobePattern.kt
// Builds the per-frame torch pattern that a repeating capture burst
// plays: true = torch on for that frame, false = off.
// =======================================================================
package com.blinkback.app.camera

import kotlin.math.ceil

// -----------------------------------------------------------------------
// Strobe speeds.
//   FAST   [on, off]: most on/off pairs per second, best for vision
//   SLOW   runs long enough that the torch flashes under SAFE_FLASH_HZ,
//          for anyone sensitive to flashing light
// -----------------------------------------------------------------------
enum class StrobeMode { FAST, SLOW }

object StrobePattern {

   // --------------------------------------------------------------------
   // onFrames torch-on frames followed by offFrames torch-off frames.
   // Empty when either run is outside 1..MAX_RUN_FRAMES, so a bad value
   // never reaches the camera.
   // --------------------------------------------------------------------
   fun build(onFrames: Int, offFrames: Int): List<Boolean> {
      val runs = 1..CameraConstants.MAX_RUN_FRAMES
      if (onFrames !in runs || offFrames !in runs) return emptyList()
      return List(onFrames) { true } + List(offFrames) { false }
   }

   // --------------------------------------------------------------------
   // The pattern for a mode at the camera's frame rate.
   // --------------------------------------------------------------------
   fun forMode(mode: StrobeMode, fps: Int): List<Boolean> {
      val run = when (mode) {
         StrobeMode.FAST -> CameraConstants.FAST_RUN_FRAMES
         StrobeMode.SLOW -> slowRunFrames(fps)
      }
      return build(run, run)
   }

   // --------------------------------------------------------------------
   // Frames per on (and off) run so that one on/off cycle lasts at least
   // 1 / SAFE_FLASH_HZ seconds. At 30 fps that is 6 on, 6 off (2.5 Hz).
   // Unknown fps assumes TARGET_FPS so the result stays safe.
   // --------------------------------------------------------------------
   fun slowRunFrames(fps: Int): Int {
      val rate = if (fps > 0) fps else CameraConstants.TARGET_FPS
      val run = ceil(rate / (2.0 * CameraConstants.SAFE_FLASH_HZ)).toInt()
      return run.coerceIn(1, CameraConstants.MAX_RUN_FRAMES)
   }

   // --------------------------------------------------------------------
   // Torch flashes per second this pattern gives at fps, for the UI and
   // the safety test. Zero for an empty or all-off pattern.
   // --------------------------------------------------------------------
   fun flashHz(pattern: List<Boolean>, fps: Int): Double {
      if (pattern.isEmpty() || fps <= 0) return 0.0
      val flashes = pattern.indices.count { i ->
         pattern[i] && !pattern[(i - 1 + pattern.size) % pattern.size]
      }
      return flashes * fps.toDouble() / pattern.size
   }
}
// ===== end StrobePattern =====
