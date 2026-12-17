// =======================================================================
// BlinkTracker.kt
// The GlintDetector the sweep feeds every frame into: sort by measured
// light, pair each torch-on frame with a torch-off one, diff, find
// glints and follow them. Spots that keep shining back only when the
// torch is on become Candidates.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.GlintDetector
import com.blinkback.app.core.LumaFrame
import kotlin.math.PI
import kotlin.math.sqrt

// -----------------------------------------------------------------------
// Stateful detector. `downsample` shrinks the diff map (max-pooled) to
// save time on large frames; candidates are always in frame pixels.
// -----------------------------------------------------------------------
class BlinkTracker(
   downsample: Int = VisionConstants.DEFAULT_DOWNSAMPLE,
) : GlintDetector {
   private val factor = downsample.coerceIn(
      VisionConstants.DOWNSAMPLE_MIN,
      VisionConstants.DOWNSAMPLE_MAX,
   )
   private val sorter = OnOffSorter()
   private val pairer = FramePairer()
   private val table = TrackTable()

   // --------------------------------------------------------------------
   // Side effect: feeds one frame through sorter, pairer and tracks.
   // Returns the current candidates whether or not this frame made a
   // new pair.
   // --------------------------------------------------------------------
   override fun push(frame: LumaFrame): List<Candidate> {
      val mean = FrameMean.of(frame)
      val label = sorter.recordAndLabel(mean, frame.torchRequested)
      val pair = pairer.offer(frame, label) ?: return table.candidates()
      val diff = DiffMap.compute(pair.on, pair.off, factor)
         ?: return table.candidates()
      table.update(BlobFinder.find(diff).map { place(it) })
      return table.candidates()
   }

   // --------------------------------------------------------------------
   // Side effect: forgets every track and the on/off history.
   // --------------------------------------------------------------------
   override fun reset() {
      sorter.reset()
      pairer.reset()
      table.reset()
   }

   // --------------------------------------------------------------------
   // Newest frame measured as torch-on: the "before" frame the
   // step-aside test needs. Null until one has been seen.
   // --------------------------------------------------------------------
   fun latestOnFrame(): LumaFrame? = pairer.latestOn()

   // --------------------------------------------------------------------
   // Converts a glint from diff-map pixels to frame pixels: the centre
   // of a max-pooled cell, and a radius from the blob's area.
   // --------------------------------------------------------------------
   private fun place(glint: Glint): PlacedGlint {
      val offset = (factor - 1) / 2f
      val radius = sqrt(glint.blob.area / PI).toFloat() * factor
      return PlacedGlint(
         x = glint.blob.x * factor + offset,
         y = glint.blob.y * factor + offset,
         radiusPx = radius,
         pointLike = glint.pointLike,
      )
   }
}
// ===== end BlinkTracker =====
