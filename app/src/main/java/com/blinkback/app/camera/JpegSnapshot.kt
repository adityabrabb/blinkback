// =======================================================================
// JpegSnapshot.kt
// Turns an NV21 frame into a colour JPEG for the evidence pack, using
// Android's YuvImage. Thin wrapper; the NV21 itself is built by the
// pure packNv21().
// =======================================================================
package com.blinkback.app.camera

import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import java.io.ByteArrayOutputStream

object JpegSnapshot {

   // --------------------------------------------------------------------
   // JPEG bytes of an NV21 frame, or null when the size does not match
   // the data or the encoder fails.
   // --------------------------------------------------------------------
   fun encode(
      nv21: ByteArray,
      width: Int,
      height: Int,
      quality: Int = CameraConstants.JPEG_QUALITY,
   ): ByteArray? {
      val size = nv21Size(width, height)
      if (size == 0 || nv21.size != size) return null
      return try {
         val image = YuvImage(nv21, ImageFormat.NV21, width, height, null)
         val out = ByteArrayOutputStream()
         val ok = image.compressToJpeg(
            Rect(0, 0, width, height),
            quality.coerceIn(
               CameraConstants.JPEG_QUALITY_MIN,
               CameraConstants.JPEG_QUALITY_MAX,
            ),
            out,
         )
         if (ok) out.toByteArray() else null
      } catch (e: IllegalArgumentException) {
         null
      }
   }
}
// ===== end JpegSnapshot =====
