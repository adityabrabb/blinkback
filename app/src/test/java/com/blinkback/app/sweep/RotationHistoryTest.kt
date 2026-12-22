// =======================================================================
// RotationHistoryTest.kt
// Looks up the nearest rotation, and none when it is too far in time.
// =======================================================================
package com.blinkback.app.sweep

import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class RotationHistoryTest {
   private val a = FloatArray(9)
   private val b = FloatArray(9)
   private val gap = SweepConstants.ROTATION_MATCH_NS

   @Test
   fun findsTheNearestOnlyWhenCloseInTime() {
      val h = RotationHistory()
      h.add(0L, a)
      h.add(gap, b)
      assertSame(a, h.at(gap / 4))
      assertSame(b, h.at(gap * 2))
      assertNull(h.at(gap * 2 + 1))
   }

   @Test
   fun dropsOldAndBrokenSamples() {
      val h = RotationHistory(capacity = 1)
      h.add(0L, a)
      h.add(gap * 3, b)
      assertNull(h.at(0L))
      h.add(gap * 6, FloatArray(9) { Float.NaN })
      assertNull(h.at(gap * 6))
   }
}
// ===== end RotationHistoryTest =====
