// =======================================================================
// ExposurePlanner.kt
// Decides how exposure, white balance and focus are held still while
// the torch blinks. If auto exposure chased the torch, torch-on and
// torch-off frames would be exposed differently and the subtraction
// that finds glints would fail.
// =======================================================================
package com.blinkback.app.camera

import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// How focus is held.
//   FIXED_LENS            the lens cannot focus; nothing to set
//   FIXED_DISTANCE        manual focus at FOCUS_DISTANCE_M, no hunting
//                         (only on a lens with calibrated distances)
//   CONTINUOUS_THEN_LOCK  autofocus settles, then a trigger locks it
// -----------------------------------------------------------------------
enum class FocusMode { FIXED_LENS, FIXED_DISTANCE, CONTINUOUS_THEN_LOCK }

// -----------------------------------------------------------------------
// The exposure plan sent with every capture request.
//   manual               AE off; exposureNs and iso are used as is
//   exposureNs, iso      manual exposure (ignored when not manual)
//   frameDurationNs      manual frame time, never shorter than exposure
//   aeCompensationSteps  auto path bias, in the camera's own steps
//   focusMode            how focus is held
//   focusDiopters        manual focus distance as 1 / metres
//   aeFpsRange           auto path frame-rate range, null = camera default
// -----------------------------------------------------------------------
data class ExposureSettings(
   val manual: Boolean,
   val exposureNs: Long,
   val iso: Int,
   val frameDurationNs: Long,
   val aeCompensationSteps: Int,
   val focusMode: FocusMode,
   val focusDiopters: Float,
   val aeFpsRange: IntRange? = null,
)

object ExposurePlanner {

   // --------------------------------------------------------------------
   // The plan for this camera. Manual exposure needs MANUAL_SENSOR and
   // known ranges; requested values are clamped into those ranges so
   // a user adjustment can never produce an invalid request.
   // --------------------------------------------------------------------
   fun plan(
      info: CameraInfo,
      exposureNs: Long = CameraConstants.MANUAL_EXPOSURE_NS,
      iso: Int = CameraConstants.MANUAL_ISO,
   ): ExposureSettings {
      val manual = info.manualSensor &&
         info.exposureRangeNs != null && info.isoRange != null
      val exposure = clampLong(exposureNs, info.exposureRangeNs)
      val focus = focusMode(info)
      return ExposureSettings(
         manual = manual,
         exposureNs = exposure,
         iso = clampInt(iso, info.isoRange),
         frameDurationNs = maxOf(CameraConstants.FRAME_DURATION_NS, exposure),
         aeCompensationSteps = compensationSteps(
            CameraConstants.AE_COMPENSATION_EV,
            info.aeCompensationStepEv,
            info.aeCompensationRange,
         ),
         focusMode = focus,
         focusDiopters = if (focus == FocusMode.FIXED_DISTANCE) {
            focusDiopters(CameraConstants.FOCUS_DISTANCE_M, info)
         } else 0f,
         aeFpsRange = aeFpsRange(info.aeFpsRanges),
      )
   }

   // --------------------------------------------------------------------
   // Fixed distance needs manual lens control and real diopters (on an
   // uncalibrated lens 1.0 is an arbitrary position and a pinhole glint
   // would blur); otherwise autofocus if the lens has it; otherwise the
   // lens is treated as fixed-focus.
   // --------------------------------------------------------------------
   fun focusMode(info: CameraInfo): FocusMode = when {
      info.minFocusDiopters <= 0f -> FocusMode.FIXED_LENS
      info.manualSensor && info.focusCalibrated -> FocusMode.FIXED_DISTANCE
      info.hasAutoFocus -> FocusMode.CONTINUOUS_THEN_LOCK
      else -> FocusMode.FIXED_LENS
   }

   // --------------------------------------------------------------------
   // Focus distance in diopters, kept within what the lens can reach.
   // A non-positive distance means infinity (0 diopters).
   // --------------------------------------------------------------------
   fun focusDiopters(distanceM: Float, info: CameraInfo): Float {
      if (distanceM <= 0f || distanceM.isNaN()) return 0f
      val wanted = CameraConstants.METRES_TO_DIOPTERS / distanceM
      return wanted.coerceIn(0f, maxOf(0f, info.minFocusDiopters))
   }

   // --------------------------------------------------------------------
   // Auto exposure frame-rate range that keeps frames short and steady.
   // A variable default like [7,30] lets AE lock long, blurry exposures
   // in a dim room. Prefers exactly [target,target], then the fastest
   // fixed range not above target, then the range with the highest
   // floor. Null when the camera lists no valid range.
   // --------------------------------------------------------------------
   fun aeFpsRange(
      ranges: List<IntRange>,
      targetFps: Int = CameraConstants.TARGET_FPS,
   ): IntRange? {
      val valid = ranges.filter { !it.isEmpty() && it.first > 0 }
      valid.firstOrNull { it.first == targetFps && it.last == targetFps }
         ?.let { return it }
      valid.filter { it.first == it.last && it.last <= targetFps }
         .maxByOrNull { it.last }
         ?.let { return it }
      return valid.sortedBy { it.last }.maxByOrNull { it.first }
   }

   // --------------------------------------------------------------------
   // Compensation in camera steps for a target EV, within range. A
   // zero or invalid step size means compensation is not offered.
   // --------------------------------------------------------------------
   fun compensationSteps(
      targetEv: Float,
      stepEv: Float,
      range: IntRange,
   ): Int {
      if (stepEv <= 0f || stepEv.isNaN() || range.isEmpty()) return 0
      val steps = (targetEv / stepEv).roundToInt()
      return steps.coerceIn(range.first, range.last)
   }

   // --------------------------------------------------------------------
   // value kept inside range; unchanged when the range is unknown/empty.
   // --------------------------------------------------------------------
   fun clampLong(value: Long, range: LongRange?): Long =
      if (range == null || range.isEmpty()) value
      else value.coerceIn(range.first, range.last)

   // --------------------------------------------------------------------
   // value kept inside range; unchanged when the range is unknown/empty.
   // --------------------------------------------------------------------
   fun clampInt(value: Int, range: IntRange?): Int =
      if (range == null || range.isEmpty()) value
      else value.coerceIn(range.first, range.last)
}
// ===== end ExposurePlanner =====
