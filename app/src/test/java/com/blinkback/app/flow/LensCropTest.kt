// =====================================================================
// LensCropTest.kt
// The model's input patch: right place, on before off, and no patch
// that runs off the frame.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LensCropTest {
   private val w = 64
   private val h = 48

   // A frame where pixel value = x + y, so positions can be checked.
   private fun frame(add: Int, torch: Boolean): LumaFrame {
      val px = ByteArray(w * h) { ((it % w) + (it / w) + add).toByte() }
      return LumaFrame(w, h, px, 0L, torch)
   }

   @Test
   fun cropIsCentredWithOnBeforeOff() {
      val crop = LensCrop.cut(frame(0, true), frame(100, false), 30f, 20f)
      assertNotNull(crop)
      crop!!
      assertEquals(LensCrop.BYTES, crop.size)
      val left = 30 - LensCrop.SIZE / 2
      val top = 20 - LensCrop.SIZE / 2
      assertEquals(left + top, crop[0].toInt() and 0xFF)
      val offStart = LensCrop.SIZE * LensCrop.SIZE
      assertEquals(left + top + 100, crop[offStart].toInt() and 0xFF)
   }

   @Test
   fun edgeOrMissingFramesGiveNoCrop() {
      val on = frame(0, true)
      val off = frame(0, false)
      assertNull(LensCrop.cut(on, off, 3f, 20f))
      assertNull(LensCrop.cut(on, off, 30f, 46f))
      assertNull(LensCrop.cut(on, null, 30f, 20f))
   }

   @Test
   fun floatsAreScaledToOne() {
      val f = LensCrop.toFloats(byteArrayOf(0, 255.toByte()))
      assertEquals(0f, f[0])
      assertEquals(1f, f[1])
   }
}
// ===== end LensCropTest =====
