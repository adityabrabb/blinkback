// =======================================================================
// DiffMap.kt
// Torch-on frame minus torch-off frame. Room light is in both and
// cancels; whatever the torch lit (a lens shining back, glare, a near
// wall) is left. Negative values are clamped to 0: only brightening
// with the torch matters.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
// Builds the clamped on-minus-off map, optionally downsampled. The only
// side effect is on the caller's scratch buffers, which back the image
// returned: it stays valid until that scratch is used again.
// -----------------------------------------------------------------------
object DiffMap {
   // --------------------------------------------------------------------
   // on - off per pixel, clamped to 0..255, then shrunk by `factor`
   // (clamped to DOWNSAMPLE_MIN..MAX). Returns null when the frames are
   // not the same size, since they cannot be subtracted.
   // --------------------------------------------------------------------
   fun compute(
      on: LumaFrame,
      off: LumaFrame,
      factor: Int,
      scratch: VisionScratch = VisionScratch(),
   ): GreyImage? {
      if (on.width != off.width || on.height != off.height) return null
      val full = scratch.ints(IntSlot.IMAGE, on.width * on.height)
      for (i in full.indices) {
         val a = on.pixels[i].toInt() and VisionConstants.MAX_LUMA
         val b = off.pixels[i].toInt() and VisionConstants.MAX_LUMA
         full[i] = (a - b).coerceAtLeast(0)
      }
      val image = GreyImage(on.width, on.height, full)
      val safe = factor.coerceIn(
         VisionConstants.DOWNSAMPLE_MIN,
         VisionConstants.DOWNSAMPLE_MAX,
      )
      return if (safe == 1) image else maxPool(image, safe, scratch)
   }

   // --------------------------------------------------------------------
   // Shrinks by keeping the largest value of each factor x factor block.
   // Max, not mean, so a one-pixel glint survives the shrink. Edge
   // blocks that run off the image use only the pixels inside it.
   // Values are expected to be >= 0, as in a clamped diff map. The
   // result lives in the scratch's POOLED buffer.
   // --------------------------------------------------------------------
   fun maxPool(
      image: GreyImage,
      factor: Int,
      scratch: VisionScratch = VisionScratch(),
   ): GreyImage {
      val f = factor.coerceAtLeast(1)
      val w = (image.width + f - 1) / f
      val h = (image.height + f - 1) / f
      val out = scratch.ints(IntSlot.POOLED, w * h)
      out.fill(0)
      for (y in 0 until image.height) {
         val row = (y / f) * w
         for (x in 0 until image.width) {
            val i = row + x / f
            val v = image.at(x, y)
            if (v > out[i]) out[i] = v
         }
      }
      return GreyImage(w, h, out)
   }
}
// ===== end DiffMap =====
