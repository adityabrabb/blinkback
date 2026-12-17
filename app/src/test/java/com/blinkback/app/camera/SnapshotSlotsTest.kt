// =======================================================================
// SnapshotSlotsTest.kt
// Torch-tagged snapshots: empty start, filing by torch tag, newest of
// the two, mismatched or failed frames, copies independent of later
// frames, and a zero-size store.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotSlotsTest {
   private val slots = SnapshotSlots(BYTES)

   // --------------------------------------------------------------------
   // Side effect: stages a frame filled with value at ts.
   // --------------------------------------------------------------------
   private fun stage(ts: Long, value: Byte) =
      slots.stage(ts) { it.fill(value); true }

   // --------------------------------------------------------------------
   // Nothing staged or committed yet: no snapshot of any kind.
   // --------------------------------------------------------------------
   @Test
   fun emptyGivesNull() {
      assertNull(slots.latest())
      assertNull(slots.latest(true))
      assertNull(slots.latest(false))
   }

   // --------------------------------------------------------------------
   // A committed torch-on frame is found as torch-on with its timestamp,
   // and not as torch-off.
   // --------------------------------------------------------------------
   @Test
   fun commitFilesByTorchTag() {
      stage(100L, 7)
      assertTrue(slots.commit(100L, torchRequested = true))
      val lit = slots.latest(true)!!
      assertEquals(100L, lit.timestampNs)
      assertTrue(lit.torchRequested)
      assertArrayEquals(ByteArray(BYTES) { 7 }, lit.payload)
      assertNull(slots.latest(false))
   }

   // --------------------------------------------------------------------
   // latest(null) is whichever of the two is newer.
   // --------------------------------------------------------------------
   @Test
   fun anyGivesNewer() {
      stage(100L, 1)
      slots.commit(100L, torchRequested = true)
      stage(200L, 2)
      slots.commit(200L, torchRequested = false)
      val newest = slots.latest()!!
      assertEquals(200L, newest.timestampNs)
      assertFalse(newest.torchRequested)
      assertEquals(100L, slots.latest(true)!!.timestampNs)
   }

   // --------------------------------------------------------------------
   // A tag for a frame no longer staged, or a failed fill, files
   // nothing.
   // --------------------------------------------------------------------
   @Test
   fun mismatchedOrFailedFramesAreDropped() {
      stage(100L, 1)
      stage(200L, 2)
      assertFalse(slots.commit(100L, torchRequested = true))
      assertFalse(slots.stage(300L) { false })
      assertFalse(slots.commit(300L, torchRequested = true))
      assertNull(slots.latest(true))
   }

   // --------------------------------------------------------------------
   // A returned snapshot is a copy: later frames do not change it.
   // --------------------------------------------------------------------
   @Test
   fun snapshotIsACopy() {
      stage(100L, 1)
      slots.commit(100L, torchRequested = false)
      val first = slots.latest(false)!!
      stage(200L, 9)
      slots.commit(200L, torchRequested = false)
      assertArrayEquals(ByteArray(BYTES) { 1 }, first.payload)
   }

   // --------------------------------------------------------------------
   // clear forgets everything; a zero-size store never holds a frame.
   // --------------------------------------------------------------------
   @Test
   fun clearAndZeroSize() {
      stage(100L, 1)
      slots.commit(100L, torchRequested = true)
      slots.clear()
      assertNull(slots.latest())
      val none = SnapshotSlots(0)
      assertFalse(none.stage(1L) { true })
      assertFalse(none.commit(1L, torchRequested = true))
      assertNull(none.latest())
   }

   private companion object {
      const val BYTES = 6
   }
}
// ===== end SnapshotSlotsTest =====
