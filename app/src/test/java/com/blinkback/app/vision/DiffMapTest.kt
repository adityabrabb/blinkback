// =======================================================================
// DiffMapTest.kt
// on - off, clamped at zero, max-pooled without losing a point.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// -----------------------------------------------------------------------
// Subtraction, clamping and max-pool on tiny frames.
// -----------------------------------------------------------------------
class DiffMapTest {
   // --------------------------------------------------------------------
   // Frame from explicit pixel levels.
   // --------------------------------------------------------------------
   private fun frame(w: Int, h: Int, vararg v: Int): LumaFrame =
      LumaFrame(w, h, ByteArray(v.size) { v[it].toByte() }, 0L, false)

   @Test
   fun subtractsAndClampsNegativeToZero() {
      val on = frame(2, 1, 200, 10)
      val off = frame(2, 1, 50, 90)
      val diff = DiffMap.compute(on, off, 1)!!
      assertEquals(150, diff.at(0, 0))
      assertEquals(0, diff.at(1, 0))
   }

   @Test
   fun readsBytesAsUnsigned() {
      val diff = DiffMap.compute(frame(1, 1, 255), frame(1, 1, 0), 1)!!
      assertEquals(255, diff.at(0, 0))
   }

   @Test
   fun sizeMismatchGivesNull() {
      assertNull(DiffMap.compute(frame(2, 1, 1, 1), frame(1, 2, 1, 1), 1))
   }

   @Test
   fun maxPoolKeepsALonePixel() {
      val values = IntArray(25)
      values[3 * 5 + 4] = 99
      val pooled = DiffMap.maxPool(GreyImage(5, 5, values), 2)
      assertEquals(3, pooled.width)
      assertEquals(3, pooled.height)
      assertEquals(99, pooled.at(2, 1))
   }

   @Test
   fun factorIsClampedToTheAllowedRange() {
      val on = LumaFrame(16, 16, ByteArray(256) { 9 }, 0L, true)
      val off = LumaFrame(16, 16, ByteArray(256), 0L, false)
      assertEquals(16, DiffMap.compute(on, off, 0)!!.width)
      assertEquals(2, DiffMap.compute(on, off, 100)!!.width)
   }
}
// ===== end DiffMapTest =====
