// =======================================================================
// BlinkTracker.kt
// The GlintDetector the sweep feeds every frame into: sort by measured
// light, pair torch-on frames with torch-off ones, diff, find glints
// and follow them as the phone turns. Spots that keep shining back
// only when the torch is on become Candidates.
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
// Work buffers are kept between pairs so a sweep makes no per-pair
// garbage. One camera thread only.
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
   private val motion = SceneMotion()
   private val scratch = VisionScratch()

   // --------------------------------------------------------------------
   // Side effect: feeds one frame through sorter, pairer, motion and
   // tracks. Returns the current candidates whether or not this frame
   // made a new pair.
   // --------------------------------------------------------------------
   override fun push(frame: LumaFrame): List<Candidate> {
      val mean = FrameMean.of(frame)
      val label = sorter.recordAndLabel(mean, frame.torchRequested)
      val pair = pairer.offer(frame, label) ?: return table.candidates()
      val shift = motion.predict(pair)
      val diff = DiffMap.compute(pair.on, pair.off, factor, scratch)
         ?: return table.candidates()
      val glints = BlobFinder.find(diff, scratch).map { place(it) }
      table.update(glints, shift)
      return table.candidates()
   }

   // --------------------------------------------------------------------
   // Side effect: forgets every track and the on/off history.
   // --------------------------------------------------------------------
   override fun reset() {
      sorter.reset()
      pairer.reset()
      motion.reset()
      table.reset()
   }

   // --------------------------------------------------------------------
   // Newest frame measured as torch-on: the "before" frame the
   // step-aside test needs. Null until one has been seen.
   // --------------------------------------------------------------------
   override fun latestOnFrame(): LumaFrame? = pairer.latestOn()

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
