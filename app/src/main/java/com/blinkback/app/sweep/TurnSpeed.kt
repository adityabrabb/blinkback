// =======================================================================
// TurnSpeed.kt
// How fast the camera direction is changing, smoothed, with a "too
// fast" flag. The torch strobe needs a glint in view for several on/off
// pairs, so a fast turn sweeps past a lens without testing it. The flag
// has hysteresis so the buzz does not flutter at the limit.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.sweep.SweepConstants.MAX_SAMPLE_GAP_NS
import com.blinkback.app.sweep.SweepConstants.MAX_TURN_DEG_PER_S
import com.blinkback.app.sweep.SweepConstants.NS_PER_SECOND
import com.blinkback.app.sweep.SweepConstants.SLOW_AGAIN_RATIO
import com.blinkback.app.sweep.SweepConstants.SPEED_SMOOTHING
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin

// -----------------------------------------------------------------------
// Smoothed angular speed. Not thread-safe on its own.
// -----------------------------------------------------------------------
class TurnSpeed(private val maxDegPerS: Float = MAX_TURN_DEG_PER_S) {
   private var last: OrientationSample? = null
   private var smoothed = 0f

   // ----- True while turning faster than the limit.
   var tooFast = false
      private set

   // --------------------------------------------------------------------
   // Side effect: takes one sample and returns the smoothed speed in
   // degrees per second. A gap, a repeat or a backwards timestamp
   // restarts the measurement instead of producing a wild speed.
   // --------------------------------------------------------------------
   fun update(sample: OrientationSample): Float {
      if (!sample.isValid()) return smoothed
      val prev = last
      last = sample
      if (prev == null) return smoothed
      val dtNs = sample.timestampNs - prev.timestampNs
      if (dtNs <= 0L || dtNs > MAX_SAMPLE_GAP_NS) return smoothed
      val raw = angleBetween(prev, sample) / (dtNs / NS_PER_SECOND)
      smoothed += SPEED_SMOOTHING * (raw - smoothed)
      tooFast = nextTooFast(smoothed)
      return smoothed
   }

   // --------------------------------------------------------------------
   // Current smoothed speed, degrees per second.
   // --------------------------------------------------------------------
   fun degPerSecond(): Float = smoothed

   // --------------------------------------------------------------------
   // Side effect: forgets the last sample, the speed and the flag.
   // --------------------------------------------------------------------
   fun reset() {
      last = null
      smoothed = 0f
      tooFast = false
   }

   // --------------------------------------------------------------------
   // Rises above the limit, clears only below SLOW_AGAIN_RATIO of it.
   // --------------------------------------------------------------------
   private fun nextTooFast(speed: Float): Boolean =
      if (tooFast) speed >= maxDegPerS * SLOW_AGAIN_RATIO
      else speed > maxDegPerS

   companion object {
      // -----------------------------------------------------------------
      // Great-circle angle between two camera directions, in degrees.
      // Used instead of adding azimuth and pitch changes, which blows up
      // near straight up or down where azimuth swings wildly.
      // -----------------------------------------------------------------
      fun angleBetween(a: OrientationSample, b: OrientationSample): Float {
         val dot = dotOf(a, b).coerceIn(-1.0, 1.0)
         return Math.toDegrees(acos(dot)).toFloat()
      }

      // -----------------------------------------------------------------
      // Dot product of the two directions as unit vectors.
      // -----------------------------------------------------------------
      private fun dotOf(a: OrientationSample, b: OrientationSample): Double {
         val az1 = Math.toRadians(a.azimuthDeg.toDouble())
         val az2 = Math.toRadians(b.azimuthDeg.toDouble())
         val p1 = Math.toRadians(a.pitchDeg.toDouble())
         val p2 = Math.toRadians(b.pitchDeg.toDouble())
         return sin(p1) * sin(p2) + cos(p1) * cos(p2) * cos(az1 - az2)
      }
   }
}
// ===== end TurnSpeed =====
