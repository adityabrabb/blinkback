// =======================================================================
// OnOffSorter.kt
// Labels each frame torch-ON or torch-OFF by the light it actually
// caught. Camera2 applies a torch request 1-3 frames late on many
// phones, and a rolling shutter half-lights the frame where the torch
// switches, so the request flag alone would make false diffs.
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// What the sorter decided about one frame.
//   ON, OFF     clearly lit / clearly unlit by the torch
//   AMBIGUOUS   in between (half lit): never used for a diff
//   UNKNOWN     not enough history yet, or the torch is not visible
// -----------------------------------------------------------------------
enum class FrameLabel { ON, OFF, AMBIGUOUS, UNKNOWN }

// -----------------------------------------------------------------------
// Rolling two-cluster sorter over recent frame means, cross-checked
// with the torch requests. Stateful: keeps the last windowSize means
// and whether the torch was requested for each.
// -----------------------------------------------------------------------
class OnOffSorter(
   windowSize: Int = VisionConstants.SORT_WINDOW_FRAMES,
) {
   private val capacity = windowSize.coerceAtLeast(
      VisionConstants.SORT_MIN_FRAMES,
   )
   private val means = FloatArray(capacity)
   private val requested = BooleanArray(capacity)
   private var count = 0
   private var next = 0

   // --------------------------------------------------------------------
   // Side effect: records this frame's mean in the window, then labels
   // it against the window. A mean that is not a finite 0..255 value is
   // not recorded and reads AMBIGUOUS.
   // --------------------------------------------------------------------
   fun recordAndLabel(mean: Float, torchRequested: Boolean): FrameLabel {
      val max = VisionConstants.MAX_LUMA.toFloat()
      if (!mean.isFinite() || mean < 0f || mean > max) {
         return FrameLabel.AMBIGUOUS
      }
      record(mean, torchRequested)
      val split = currentSplit() ?: return FrameLabel.UNKNOWN
      return split.label(mean)
   }

   // --------------------------------------------------------------------
   // Side effect: forgets the window (new spot, or the torch restarted).
   // --------------------------------------------------------------------
   fun reset() {
      count = 0
      next = 0
   }

   // --------------------------------------------------------------------
   // Side effect: writes one entry into the ring buffer.
   // --------------------------------------------------------------------
   private fun record(mean: Float, torchRequested: Boolean) {
      means[next] = mean
      requested[next] = torchRequested
      next = (next + 1) % capacity
      if (count < capacity) count++
   }

   // --------------------------------------------------------------------
   // The on/off levels of the window, or null when they cannot be
   // trusted: too few frames, the two levels too close for the torch to
   // be reaching the scene, or a split the torch requests do not back
   // up (torch held on, a pause between bursts, a pan: scene drift).
   // --------------------------------------------------------------------
   private fun currentSplit(): LevelSplit? {
      if (count < VisionConstants.SORT_MIN_FRAMES) return null
      val ordered = orderedMeans()
      val split = TwoClusterSplit.split(
         ordered,
         VisionConstants.SORT_MIN_CLUSTER_FRAMES,
      ) ?: return null
      if (split.gap < VisionConstants.SORT_MIN_GAP_LEVELS) return null
      return if (TorchAgreement.agrees(ordered, orderedRequests(), split)) {
         split
      } else {
         null
      }
   }

   // --------------------------------------------------------------------
   // Window means, oldest first.
   // --------------------------------------------------------------------
   private fun orderedMeans(): FloatArray =
      FloatArray(count) { means[slotOf(it)] }

   // --------------------------------------------------------------------
   // Window torch requests, oldest first.
   // --------------------------------------------------------------------
   private fun orderedRequests(): BooleanArray =
      BooleanArray(count) { requested[slotOf(it)] }

   // --------------------------------------------------------------------
   // Ring-buffer slot of the k-th oldest entry in the window.
   // --------------------------------------------------------------------
   private fun slotOf(k: Int): Int {
      val oldest = if (count < capacity) 0 else next
      return (oldest + k) % capacity
   }
}
// ===== end OnOffSorter =====
