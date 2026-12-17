// =======================================================================
// LumaCopyTest.kt
// Y plane copy with padded rows, spaced pixels, short last rows and
// buffers that are too small.
// =======================================================================
package com.blinkback.app.camera

import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class LumaCopyTest {

   // --------------------------------------------------------------------
   // A strided buffer where pixel (x, y) holds y * 16 + x and every
   // padding byte holds PAD, so any padding leak is visible.
   // --------------------------------------------------------------------
   private fun strided(
      w: Int,
      h: Int,
      rowStride: Int,
      pixelStride: Int,
      trimLastRow: Boolean = false,
   ): PlaneBytes {
      val full = h * rowStride
      val size = if (trimLastRow) {
         (h - 1) * rowStride + (w - 1) * pixelStride + 1
      } else full
      val bytes = ByteArray(size) { PAD }
      for (y in 0 until h) for (x in 0 until w) {
         bytes[y * rowStride + x * pixelStride] = (y * 16 + x).toByte()
      }
      return PlaneBytes(ByteBuffer.wrap(bytes), rowStride, pixelStride)
   }

   // --------------------------------------------------------------------
   // The tight frame strided() encodes.
   // --------------------------------------------------------------------
   private fun expected(w: Int, h: Int) =
      ByteArray(w * h) { i -> ((i / w) * 16 + i % w).toByte() }

   // --------------------------------------------------------------------
   // A plane with no padding copies byte for byte.
   // --------------------------------------------------------------------
   @Test
   fun tightPlaneCopiesAsIs() {
      val out = copyLuma(strided(4, 3, 4, 1), 4, 3)
      assertArrayEquals(expected(4, 3), out)
   }

   // --------------------------------------------------------------------
   // An odd row stride: padding bytes never reach the frame.
   // --------------------------------------------------------------------
   @Test
   fun oddRowStrideDropsPadding() {
      val out = copyLuma(strided(5, 3, 7, 1), 5, 3)
      assertArrayEquals(expected(5, 3), out)
   }

   // --------------------------------------------------------------------
   // pixelStride 2 (interleaved buffer): only real pixels copied.
   // --------------------------------------------------------------------
   @Test
   fun pixelStrideTwoSkipsGaps() {
      val out = copyLuma(strided(3, 4, 9, 2), 3, 4)
      assertArrayEquals(expected(3, 4), out)
   }

   // --------------------------------------------------------------------
   // Real buffers end right after the last pixel; still copied.
   // --------------------------------------------------------------------
   @Test
   fun shortLastRowIsAccepted() {
      val out = copyLuma(strided(5, 3, 7, 1, trimLastRow = true), 5, 3)
      assertArrayEquals(expected(5, 3), out)
      val spaced = copyLuma(strided(3, 3, 11, 3, trimLastRow = true), 3, 3)
      assertArrayEquals(expected(3, 3), spaced)
   }

   // --------------------------------------------------------------------
   // A frame bigger than the buffer is refused, not over-read.
   // --------------------------------------------------------------------
   @Test
   fun bufferTooSmallGivesNull() {
      val plane = strided(4, 3, 4, 1)
      assertNull(copyLuma(plane, 4, 4))
      assertNull(copyLuma(plane, 5, 3))
   }

   // --------------------------------------------------------------------
   // Impossible layouts (row wider than stride, zero sizes) refused.
   // --------------------------------------------------------------------
   @Test
   fun badLayoutGivesNull() {
      val bytes = PlaneBytes(ByteBuffer.wrap(ByteArray(64)), 2, 1)
      assertNull(copyLuma(bytes, 4, 2))           // row longer than stride
      assertNull(copyLuma(bytes, 0, 2))
      assertNull(copyLuma(PlaneBytes(bytes.buffer, 8, 0), 2, 2))
   }

   // --------------------------------------------------------------------
   // The camera buffer position is left alone.
   // --------------------------------------------------------------------
   @Test
   fun bufferPositionIsUntouched() {
      val plane = strided(5, 3, 7, 1)
      plane.buffer.position(3)
      copyLuma(plane, 5, 3)
      assertEquals(3, plane.buffer.position())
   }

   // --------------------------------------------------------------------
   // copyPlaneInto writes at the offset and refuses overflow.
   // --------------------------------------------------------------------
   @Test
   fun copyIntoRespectsOffsetAndBounds() {
      val plane = strided(2, 2, 3, 1)
      val out = ByteArray(6)
      assertFalse(copyPlaneInto(plane, 2, 2, out, 3))
      val ok = copyPlaneInto(plane, 2, 2, out, 2)
      assertEquals(true, ok)
      assertArrayEquals(byteArrayOf(0, 0, 0, 1, 16, 17), out)
      assertFalse(copyPlaneInto(plane, 2, 2, out, -1))
   }

   private companion object {
      const val PAD: Byte = 0x7F
   }
}
// ===== end LumaCopyTest =====
