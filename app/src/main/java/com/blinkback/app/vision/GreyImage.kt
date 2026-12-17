// =======================================================================
// GreyImage.kt
// A plain integer image the vision steps pass between them: a diff map,
// a dark frame, or a downsampled copy. Values are usually 0..255.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
// Row-major integer image. Kept separate from LumaFrame because diff
// and contrast maps are not camera frames and carry no timestamp.
// -----------------------------------------------------------------------
class GreyImage(val width: Int, val height: Int, val values: IntArray) {
   init {
      require(width > 0 && height > 0) { "image size must be positive" }
      require(values.size == width * height) {
         "values has ${values.size} entries, expected ${width * height}"
      }
   }

   // --------------------------------------------------------------------
   // Value at (x, y). Caller keeps x, y in bounds.
   // --------------------------------------------------------------------
   fun at(x: Int, y: Int): Int = values[y * width + x]

   companion object {
      // -----------------------------------------------------------------
      // Copies a camera frame's bytes into an image as 0..255 ints, so
      // the same component code can run on dark frames and diff maps.
      // The image lives in the scratch's IMAGE buffer.
      // -----------------------------------------------------------------
      fun fromFrame(
         frame: LumaFrame,
         scratch: VisionScratch = VisionScratch(),
      ): GreyImage {
         val out = scratch.ints(IntSlot.IMAGE, frame.width * frame.height)
         for (i in out.indices) {
            out[i] = frame.pixels[i].toInt() and VisionConstants.MAX_LUMA
         }
         return GreyImage(frame.width, frame.height, out)
      }
   }
}
// ===== end GreyImage =====
