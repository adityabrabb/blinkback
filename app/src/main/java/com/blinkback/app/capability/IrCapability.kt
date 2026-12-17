// =======================================================================
// IrCapability.kt
// The outcome of the remote test across the phone's cameras: which
// camera the lights-off IR pass should use, or why that pass is off.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus

// -----------------------------------------------------------------------
//   cameraId   the camera that saw the remote best; null when none did
//   sightings  what each camera that ran saw, in the order tried
//   failed     camera ids whose frames could not be recorded
// -----------------------------------------------------------------------
data class IrCapability(
   val cameraId: String?,
   val sightings: Map<String, IrSighting>,
   val failed: List<String>,
) {
   val canSeeIr: Boolean get() = cameraId != null

   // --------------------------------------------------------------------
   // True when no camera saw the remote but the test proved nothing:
   // a camera saw motion, room flicker or too few frames, or one
   // camera failed. The controller should offer a retry before
   // skipping IR, since the IR-transparent camera may be the one that
   // failed or shook.
   // --------------------------------------------------------------------
   val needsRetry: Boolean
      get() = !canSeeIr && sightings.isNotEmpty() && !provedBlind()

   // --------------------------------------------------------------------
   // Strength of the chosen camera's sighting, 0 when none was chosen.
   // --------------------------------------------------------------------
   fun strength(): Float =
      cameraId?.let { sightings[it]?.strength } ?: 0f

   // --------------------------------------------------------------------
   // The IR_GLOW report for the verdict when the IR pass cannot run,
   // so the verdict says it was off and why; null when it can run.
   // --------------------------------------------------------------------
   fun skipReport(): CheckReport? {
      if (canSeeIr) return null
      val reason = when {
         sightings.isEmpty() && failed.isEmpty() ->
            CapabilityConstants.IR_NO_CAMERA
         sightings.isEmpty() -> CapabilityConstants.IR_CAMERA_FAILED
         provedBlind() -> CapabilityConstants.IR_CANT_SEE
         else -> CapabilityConstants.IR_INCONCLUSIVE
      }
      return CheckReport(Check.IR_GLOW, CheckStatus.UNAVAILABLE, reason)
   }

   // --------------------------------------------------------------------
   // True only when every camera opened and each one watched a full run
   // with nothing flickering: the one result that says the hardware
   // filters infrared rather than that the test went wrong.
   // --------------------------------------------------------------------
   private fun provedBlind(): Boolean =
      failed.isEmpty() && sightings.isNotEmpty() &&
         sightings.values.all { it.outcome == IrOutcome.NO_FLICKER }

   companion object {

      // -----------------------------------------------------------------
      // Picks the camera with the strongest SEEN sighting. Ties go to
      // the camera tried first, so the caller's order breaks them.
      // -----------------------------------------------------------------
      fun choose(
         sightings: Map<String, IrSighting>,
         failed: List<String>,
      ): IrCapability {
         var best: String? = null
         var bestStrength = -1f
         for ((id, s) in sightings) {
            if (s.seen && s.strength > bestStrength) {
               best = id
               bestStrength = s.strength
            }
         }
         return IrCapability(best, sightings, failed)
      }
   }
}
// ===== end IrCapability =====
