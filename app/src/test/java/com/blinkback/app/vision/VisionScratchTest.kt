// =======================================================================
// VisionScratchTest.kt
// Work buffers are reused while the frame size holds, replaced when it
// changes, and reuse never leaks one pair's result into the next.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

// -----------------------------------------------------------------------
// Buffer reuse and stale-content safety.
// -----------------------------------------------------------------------
class VisionScratchTest {
   @Test
   fun sameSizeReusesAndNewSizeReplaces() {
      val scratch = VisionScratch()
      val a = scratch.ints(IntSlot.IMAGE, 100)
      assertSame(a, scratch.ints(IntSlot.IMAGE, 100))
      assertNotSame(a, scratch.ints(IntSlot.RESIDUAL, 100))
      assertEquals(50, scratch.ints(IntSlot.IMAGE, 50).size)
      assertEquals(0, scratch.bools(BoolSlot.MASK, -3).size)
      assertSame(scratch.longs(9), scratch.longs(9))
   }

   @Test
   fun reusedBuffersGiveTheSameBlobsEveryPair() {
      val scratch = VisionScratch()
      val off = LumaFrame(40, 30, ByteArray(1200) { 20 }, 0L, false)
      val lit = ByteArray(1200) { 50 }
      for (y in 10..12) for (x in 10..12) lit[y * 40 + x] = 250.toByte()
      val on = LumaFrame(40, 30, lit, 1L, true)
      val first = BlobFinder.find(DiffMap.compute(on, off, 2, scratch)!!)
      val blank = DiffMap.compute(off, off, 2, scratch)!!
      assertEquals(0, BlobFinder.find(blank, scratch).size)
      val diff = DiffMap.compute(on, off, 2, scratch)!!
      val again = BlobFinder.find(diff, scratch)
      assertEquals(1, first.size)
      assertEquals(first, again)
   }
}
// ===== end VisionScratchTest =====
