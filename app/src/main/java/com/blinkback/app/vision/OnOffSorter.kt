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
// Rolling two-cluster sorter over recent frame means. Stateful: keeps
// the last windowSize means and whether the torch was requested.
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
      return labelAgainst(mean, split)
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
   // trusted: too few frames, no torch request in the whole window (a
   // pause between bursts, where any split is just scene drift), or the
   // two levels too close for the torch to be reaching the scene.
   // --------------------------------------------------------------------
   private fun currentSplit(): LevelSplit? {
      if (count < VisionConstants.SORT_MIN_FRAMES) return null
      if (!anyRequestedInWindow()) return null
      val split = TwoClusterSplit.split(
         means.copyOf(count),
         VisionConstants.SORT_MIN_CLUSTER_FRAMES,
      ) ?: return null
      return if (split.gap < VisionConstants.SORT_MIN_GAP_LEVELS) null
      else split
   }

   // --------------------------------------------------------------------
   // True when at least one frame in the window asked for the torch.
   // --------------------------------------------------------------------
   private fun anyRequestedInWindow(): Boolean {
      for (i in 0 until count) if (requested[i]) return true
      return false
   }

   // --------------------------------------------------------------------
   // Places the mean on the off..on scale (0..1) and keeps only frames
   // near one end; the middle band is a half-lit frame.
   // --------------------------------------------------------------------
   private fun labelAgainst(mean: Float, split: LevelSplit): FrameLabel {
      val position = (mean - split.offLevel) / split.gap
      val band = VisionConstants.SORT_EDGE_BAND
      return when {
         position >= 1f - band -> FrameLabel.ON
         position <= band -> FrameLabel.OFF
         else -> FrameLabel.AMBIGUOUS
      }
   }
}
// ===== end OnOffSorter =====
