// =======================================================================
// TorchAgreement.kt
// Cross-checks a brightness split against what the torch was asked to
// do. Brightness alone also splits a pan into a lighter part of the
// room, or a dark pause between bursts; only a split whose bright
// frames follow torch-on requests (and dim frames torch-off requests)
// within the torch's lag is the torch.
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// Agreement test over a window of frames. Pure.
// -----------------------------------------------------------------------
object TorchAgreement {
   // --------------------------------------------------------------------
   // True when both clusters of `split` agree with the requests. Inputs
   // are in time order, oldest first, and the same length. A frame is
   // checked only once SORT_MAX_TORCH_LAG_FRAMES of request history lie
   // before it in the window; half-lit frames are not checked.
   // --------------------------------------------------------------------
   fun agrees(
      means: FloatArray,
      requested: BooleanArray,
      split: LevelSplit,
   ): Boolean {
      if (means.size != requested.size) return false
      val on = Tally()
      val off = Tally()
      val lag = VisionConstants.SORT_MAX_TORCH_LAG_FRAMES
      for (j in lag until means.size) {
         when (split.label(means[j])) {
            FrameLabel.ON -> on.add(recently(requested, j, true))
            FrameLabel.OFF -> off.add(recently(requested, j, false))
            FrameLabel.AMBIGUOUS, FrameLabel.UNKNOWN -> Unit
         }
      }
      return on.holds() && off.holds()
   }

   // --------------------------------------------------------------------
   // True when the torch was asked to be in `state` in frame j or in one
   // of the SORT_MAX_TORCH_LAG_FRAMES frames before it.
   // --------------------------------------------------------------------
   private fun recently(
      requested: BooleanArray,
      j: Int,
      state: Boolean,
   ): Boolean {
      val from = (j - VisionConstants.SORT_MAX_TORCH_LAG_FRAMES)
         .coerceAtLeast(0)
      for (k in from..j) if (requested[k] == state) return true
      return false
   }

   // --------------------------------------------------------------------
   // Checked and agreeing frame counts for one cluster.
   // --------------------------------------------------------------------
   private class Tally {
      private var checked = 0
      private var agreeing = 0

      // -----------------------------------------------------------------
      // Side effect: counts one checked frame.
      // -----------------------------------------------------------------
      fun add(agrees: Boolean) {
         checked++
         if (agrees) agreeing++
      }

      // -----------------------------------------------------------------
      // Enough agreeing frames, and few enough that disagree.
      // -----------------------------------------------------------------
      fun holds(): Boolean =
         agreeing >= VisionConstants.SORT_MIN_CLUSTER_FRAMES &&
            agreeing >= VisionConstants.SORT_MIN_AGREEMENT * checked
   }
}
// ===== end TorchAgreement =====
