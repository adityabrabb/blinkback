// =======================================================================
// TorchSelfTestResult.kt
// What the 3-second torch self-test learned about this phone's torch,
// and the strobe it recommends for the sweep.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.camera.CameraConstants
import com.blinkback.app.camera.StrobePattern
import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus

// -----------------------------------------------------------------------
// Whether the self-test could judge the torch.
//   OK                judged; see speed
//   NO_TORCH          brightness never changed with the torch
//   NOT_ENOUGH_DATA   too few frames, or the torch was never both
//                     requested on and off; run the test again
// -----------------------------------------------------------------------
enum class TorchStatus { OK, NO_TORCH, NOT_ENOUGH_DATA }

// -----------------------------------------------------------------------
// Recommended strobe.
//   FAST         [on, off]: the torch settles within one frame
//   MEDIUM       [on, on, off, off]: the second frame of a run is clean
//   HOLD_STILL   the torch can't keep up: about 1 s on, 1 s off per
//                spot while the user holds the phone still
// -----------------------------------------------------------------------
enum class StrobeSpeed { FAST, MEDIUM, HOLD_STILL }

// -----------------------------------------------------------------------
//   lagFrames         frames the torch trails its request
//   fastAgreement     share of [on, off] frames that came out clean
//   mediumAgreement   share of settled 2-frame runs that came out clean
//   contrast          torch-on minus torch-off mean brightness
//   roomLevel         torch-off mean brightness, for LightingAdvisor
//   runFrames         frames per on (and per off) run of the strobe
// -----------------------------------------------------------------------
data class TorchSelfTestResult(
   val status: TorchStatus,
   val speed: StrobeSpeed,
   val lagFrames: Int,
   val fastAgreement: Float,
   val mediumAgreement: Float,
   val contrast: Float,
   val roomLevel: Float,
   val runFrames: Int,
) {
   // True when frame-by-frame on/off alternation works on this phone.
   val cleanAlternation: Boolean
      get() = status == TorchStatus.OK && speed != StrobeSpeed.HOLD_STILL

   // --------------------------------------------------------------------
   // The recommended strobe as one on/off cycle, true = torch on. Built
   // by the camera module so its run limits apply; runFrames is clamped
   // first so a bad value still gives a playable pattern.
   // --------------------------------------------------------------------
   fun pattern(): List<Boolean> {
      val run = runFrames.coerceIn(1, CameraConstants.MAX_RUN_FRAMES)
      return StrobePattern.build(run, run)
   }

   // --------------------------------------------------------------------
   // The BLINK report for the verdict when the phone has no usable
   // torch, so the verdict says the blink check was off; else null.
   // --------------------------------------------------------------------
   fun skipReport(): CheckReport? =
      if (status != TorchStatus.NO_TORCH) null
      else CheckReport(
         Check.BLINK,
         CheckStatus.UNAVAILABLE,
         CapabilityConstants.NO_TORCH,
      )

   companion object {

      // -----------------------------------------------------------------
      // A result for a test that could not judge the torch. It still
      // recommends the safe hold-still strobe.
      // -----------------------------------------------------------------
      fun unjudged(
         status: TorchStatus,
         holdRunFrames: Int,
         contrast: Float = 0f,
         roomLevel: Float = 0f,
      ): TorchSelfTestResult =
         TorchSelfTestResult(
            status = status,
            speed = StrobeSpeed.HOLD_STILL,
            lagFrames = 0,
            fastAgreement = 0f,
            mediumAgreement = 0f,
            contrast = contrast,
            roomLevel = roomLevel,
            runFrames = holdRunFrames,
         )
   }
}
// ===== end TorchSelfTestResult =====
