// =======================================================================
// TorchTagMatcherTest.kt
// Pairing images with capture results in either order, and the bound
// on unmatched entries.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TorchTagMatcherTest {

   // --------------------------------------------------------------------
   // Result first, image second: matched, nothing left pending.
   // --------------------------------------------------------------------
   @Test
   fun tagThenFrameMatches() {
      val m = TorchTagMatcher<String>()
      assertNull(m.onTag(10L, true))
      assertEquals(TaggedFrame("a", 10L, true), m.onFrame(10L, "a"))
      assertEquals(0, m.pendingCount())
   }

   // --------------------------------------------------------------------
   // Image first, result second: matched, nothing left pending.
   // --------------------------------------------------------------------
   @Test
   fun frameThenTagMatches() {
      val m = TorchTagMatcher<String>()
      assertNull(m.onFrame(20L, "b"))
      assertEquals(TaggedFrame("b", 20L, false), m.onTag(20L, false))
      assertEquals(0, m.pendingCount())
   }

   // --------------------------------------------------------------------
   // Different timestamps never pair.
   // --------------------------------------------------------------------
   @Test
   fun differentTimestampsDoNotMatch() {
      val m = TorchTagMatcher<String>()
      m.onTag(1L, true)
      assertNull(m.onFrame(2L, "x"))
      assertEquals(2, m.pendingCount())
   }

   // --------------------------------------------------------------------
   // Past capacity the oldest unmatched tag is dropped.
   // --------------------------------------------------------------------
   @Test
   fun oldestUnmatchedIsEvicted() {
      val m = TorchTagMatcher<String>(capacity = 2)
      m.onTag(1L, true)
      m.onTag(2L, false)
      m.onTag(3L, true)
      assertEquals(2, m.pendingCount())
      assertNull(m.onFrame(1L, "gone"))          // tag 1 was evicted
      assertEquals(TaggedFrame("c", 3L, true), m.onFrame(3L, "c"))
   }

   // --------------------------------------------------------------------
   // A zero capacity is raised to one, so matching still works.
   // --------------------------------------------------------------------
   @Test
   fun zeroCapacityStillHoldsOne() {
      val m = TorchTagMatcher<String>(capacity = 0)
      m.onTag(5L, true)
      assertEquals(TaggedFrame("d", 5L, true), m.onFrame(5L, "d"))
   }

   // --------------------------------------------------------------------
   // clear() drops every pending entry.
   // --------------------------------------------------------------------
   @Test
   fun clearForgetsAll() {
      val m = TorchTagMatcher<String>()
      m.onTag(1L, true)
      m.onFrame(2L, "x")
      m.clear()
      assertEquals(0, m.pendingCount())
      assertNull(m.onFrame(1L, "y"))
   }
}
// ===== end TorchTagMatcherTest =====
