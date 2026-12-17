// =======================================================================
// LumaCopy.kt
// Copies the brightness (Y) plane of a YUV_420_888 image into a tight
// width * height array. Camera buffers pad each row (rowStride) and may
// space pixels apart (pixelStride); reading them as if tight would
// shear the frame and put glints in the wrong place.
// Uses java.nio only, so it runs in plain JVM tests.
// =======================================================================
package com.blinkback.app.camera

import java.nio.ByteBuffer

// -----------------------------------------------------------------------
// One image plane as raw bytes plus its layout.
//   rowStride     bytes from the start of one row to the next
//   pixelStride   bytes from one pixel to the next in a row
// -----------------------------------------------------------------------
class PlaneBytes(
   val buffer: ByteBuffer,
   val rowStride: Int,
   val pixelStride: Int,
) {
   // --------------------------------------------------------------------
   // True when a cols x rows block fits in the buffer with this layout.
   // The last row may stop right after its last pixel (no padding), as
   // real camera buffers often do.
   // --------------------------------------------------------------------
   fun holds(cols: Int, rows: Int): Boolean {
      if (cols <= 0 || rows <= 0 || pixelStride < 1) return false
      val rowSpan = (cols - 1).toLong() * pixelStride + 1
      if (rowStride < rowSpan) return false
      val needed = (rows - 1).toLong() * rowStride + rowSpan
      return needed <= buffer.limit()
   }
}

// -----------------------------------------------------------------------
// The Y plane as a new width * height array, or null when the layout
// does not fit the buffer (a bad frame is skipped, not a crash).
// -----------------------------------------------------------------------
fun copyLuma(plane: PlaneBytes, width: Int, height: Int): ByteArray? {
   if (!plane.holds(width, height)) return null
   val out = ByteArray(width * height)
   return if (copyPlaneInto(plane, width, height, out, 0)) out else null
}

// -----------------------------------------------------------------------
// Side effect: writes a cols x rows block of plane into out from offset,
// tightly packed. Returns false (out untouched) if it does not fit.
// Rows with pixelStride 1 are bulk-copied; others are read per pixel.
// The buffer's own position is never moved.
// -----------------------------------------------------------------------
fun copyPlaneInto(
   plane: PlaneBytes,
   cols: Int,
   rows: Int,
   out: ByteArray,
   offset: Int,
): Boolean {
   if (!plane.holds(cols, rows)) return false
   if (offset < 0 || offset.toLong() + cols.toLong() * rows > out.size) {
      return false
   }
   val src = plane.buffer.duplicate()
   for (r in 0 until rows) {
      val rowStart = r * plane.rowStride
      val dst = offset + r * cols
      if (plane.pixelStride == 1) {
         src.position(rowStart)
         src.get(out, dst, cols)
      } else {
         for (c in 0 until cols) {
            out[dst + c] = src.get(rowStart + c * plane.pixelStride)
         }
      }
   }
   return true
}
// ===== end LumaCopy =====
