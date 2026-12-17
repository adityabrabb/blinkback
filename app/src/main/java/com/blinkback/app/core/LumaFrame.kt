// =======================================================================
// LumaFrame.kt
// One grey (brightness) camera frame, as the vision code sees it.
// Plain Kotlin, no Android types, so every check can be unit-tested on
// the computer with made-up frames.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
// A row-major brightness frame, one unsigned byte per pixel (0..255).
//   width, height    size in pixels
//   pixels           width * height bytes, row after row
//   timestampNs      sensor capture time, nanoseconds
//   torchRequested   whether the capture request asked for the torch on;
//                    the real on/off label comes from measured brightness
// -----------------------------------------------------------------------
class LumaFrame(
   val width: Int,
   val height: Int,
   val pixels: ByteArray,
   val timestampNs: Long,
   val torchRequested: Boolean,
) {
   init {
      require(width > 0 && height > 0) { "frame size must be positive" }
      require(pixels.size == width * height) {
         "pixels has ${pixels.size} bytes, expected ${width * height}"
      }
   }

   // --------------------------------------------------------------------
   // Brightness of pixel (x, y) as 0..255. Caller keeps x, y in bounds.
   // --------------------------------------------------------------------
   fun at(x: Int, y: Int): Int = pixels[y * width + x].toInt() and 0xFF

   // --------------------------------------------------------------------
   // True when (x, y) lies inside the frame.
   // --------------------------------------------------------------------
   fun contains(x: Int, y: Int): Boolean =
      x in 0 until width && y in 0 until height
}
// ===== end LumaFrame =====
