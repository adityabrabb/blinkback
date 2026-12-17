// =======================================================================
// Nv21PackTest.kt
// NV21 packing from planar and semi-planar (pixelStride 2) chroma.
// =======================================================================
package com.blinkback.app.camera

import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Nv21PackTest {

   // --------------------------------------------------------------------
   // A plane filling w x h with base + index, padded to rowStride.
   // --------------------------------------------------------------------
   private fun plane(w: Int, h: Int, rowStride: Int, ps: Int, base: Int) =
      PlaneBytes(
         ByteBuffer.wrap(
            ByteArray(h * rowStride).also { b ->
               for (y in 0 until h) for (x in 0 until w) {
                  b[y * rowStride + x * ps] = (base + y * w + x).toByte()
               }
            },
         ),
         rowStride,
         ps,
      )

   // --------------------------------------------------------------------
   // NV21 size is 1.5 bytes per pixel, and only for even sides.
   // --------------------------------------------------------------------
   @Test
   fun sizeNeedsEvenSides() {
      assertEquals(640 * 480 * 3 / 2, nv21Size(640, 480))
      assertEquals(0, nv21Size(5, 4))
      assertEquals(0, nv21Size(4, 0))
   }

   // --------------------------------------------------------------------
   // Planar chroma: Y rows (padding dropped), then V,U pairs.
   // --------------------------------------------------------------------
   @Test
   fun packsYThenVuPairs() {
      val y = plane(4, 2, 6, 1, 0)
      val u = plane(2, 1, 3, 1, 100)
      val v = plane(2, 1, 3, 1, 50)
      val out = ByteArray(nv21Size(4, 2))
      assertTrue(packNv21(y, u, v, 4, 2, out))
      val want = byteArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 50, 100, 51, 101)
      assertArrayEquals(want, out)
   }

   // --------------------------------------------------------------------
   // Semi-planar chroma (pixelStride 2, as most phones give).
   // --------------------------------------------------------------------
   @Test
   fun packsSemiPlanarChroma() {
      val y = plane(4, 4, 4, 1, 0)
      val u = plane(2, 2, 4, 2, 100)
      val v = plane(2, 2, 4, 2, 50)
      val out = ByteArray(nv21Size(4, 4))
      assertTrue(packNv21(y, u, v, 4, 4, out))
      val chroma = out.copyOfRange(16, 24)
      assertArrayEquals(
         byteArrayOf(50, 100, 51, 101, 52, 102, 53, 103),
         chroma,
      )
   }

   // --------------------------------------------------------------------
   // Wrong output size, short chroma or odd width refused.
   // --------------------------------------------------------------------
   @Test
   fun rejectsWrongOutputOrSmallChroma() {
      val y = plane(4, 2, 4, 1, 0)
      val u = plane(2, 1, 2, 1, 0)
      val v = plane(2, 1, 2, 1, 0)
      assertFalse(packNv21(y, u, v, 4, 2, ByteArray(5)))
      val tiny = PlaneBytes(ByteBuffer.wrap(ByteArray(1)), 2, 1)
      assertFalse(packNv21(y, tiny, v, 4, 2, ByteArray(nv21Size(4, 2))))
      assertFalse(packNv21(y, u, v, 3, 2, ByteArray(9)))
   }
}
// ===== end Nv21PackTest =====
