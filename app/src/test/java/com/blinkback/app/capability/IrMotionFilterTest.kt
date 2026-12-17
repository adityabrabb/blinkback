// =======================================================================
// IrMotionFilterTest.kt
// Hand-shake rejection pieces: the correlation of two cells' peaks,
// dropping cells that move against a neighbour, and the one-small-spot
// shape test.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants as K
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IrMotionFilterTest {
   private val shape = SpotGridShape(cols = 4, rows = 3, cellPx = 16)

   // --------------------------------------------------------------------
   // Grids where cell 5 and cell 6 follow these peak series.
   // --------------------------------------------------------------------
   private fun grids(a: List<Int>, b: List<Int>): List<IntArray> =
      a.indices.map { i ->
         IntArray(shape.cells).also { it[5] = a[i]; it[6] = b[i] }
      }

   private val flash = List(12) { if (it % 2 == 0) 200 else 20 }
   private val opposite = flash.map { 220 - it }

   // --------------------------------------------------------------------
   // In-phase cells correlate +1, opposite cells -1, a still cell 0.
   // --------------------------------------------------------------------
   @Test
   fun correlation() {
      assertEquals(1f, IrMotionFilter.correlation(grids(flash, flash), 5, 6),
         1e-6f)
      assertEquals(-1f,
         IrMotionFilter.correlation(grids(flash, opposite), 5, 6), 1e-6f)
      val still = List(12) { 90 }
      assertEquals(0f, IrMotionFilter.correlation(grids(flash, still), 5, 6),
         0f)
      assertEquals(0f, IrMotionFilter.correlation(emptyList(), 0, 1), 0f)
   }

   // --------------------------------------------------------------------
   // Cells that trade light are dropped; cells flashing together stay.
   // --------------------------------------------------------------------
   @Test
   fun dropMovingKeepsOnlyInPhaseCells() {
      val swings = IntArray(shape.cells).also { it[5] = 180; it[6] = 180 }
      val moved = IrMotionFilter.dropMoving(grids(flash, opposite), shape,
         swings)
      assertArrayEquals(IntArray(shape.cells), moved)
      val bloom = IrMotionFilter.dropMoving(grids(flash, flash), shape,
         swings)
      assertArrayEquals(swings, bloom)
   }

   // --------------------------------------------------------------------
   // A cluster within the span is one spot; a wider spread or no cells
   // left is not.
   // --------------------------------------------------------------------
   @Test
   fun oneSpotShape() {
      val wide = SpotGridShape(cols = 20, rows = 20, cellPx = 16)
      val span = K.IR_MAX_SPOT_SPAN_CELLS
      val ok = IntArray(wide.cells).also { it[0] = 1; it[span - 1] = 1 }
      assertTrue(IrMotionFilter.isOneSpot(ok, wide))
      val far = IntArray(wide.cells).also { it[0] = 1; it[span] = 1 }
      assertFalse(IrMotionFilter.isOneSpot(far, wide))
      val tall = IntArray(wide.cells).also { it[0] = 1; it[span * 20] = 1 }
      assertFalse(IrMotionFilter.isOneSpot(tall, wide))
      assertFalse(IrMotionFilter.isOneSpot(IntArray(wide.cells), wide))
   }
}
// ===== end IrMotionFilterTest =====
