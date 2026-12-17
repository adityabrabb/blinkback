// =======================================================================
// SessionSlotTest.kt
// The session's stale-owner guards with plain string owners: a late
// failure from a replaced camera, state moves for the wrong owner or
// state, the strobe-style transition that sets the new state first,
// and that every owner leaving the slot is released exactly once.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSlotTest {
   private val released = mutableListOf<String>()
   private val slot = SessionSlot<String> { released += it }

   // Two distinct owners (the slot compares identity).
   private val a = "a"
   private val b = "b"

   private fun state() = slot.status.value.state

   // --------------------------------------------------------------------
   // Installing a new owner releases the old one.
   // --------------------------------------------------------------------
   @Test
   fun installReleasesPrevious() {
      slot.install(a, CameraStatus(CameraState.OPENING))
      slot.install(b, CameraStatus(CameraState.OPENING))
      assertEquals(listOf(a), released)
      assertTrue(slot.current() === b)
   }

   // --------------------------------------------------------------------
   // The race from review: a's failure arrives after close + open(b).
   // It must not release b or publish ERROR.
   // --------------------------------------------------------------------
   @Test
   fun staleFailureIsIgnored() {
      slot.install(a, CameraStatus(CameraState.OPENING))
      slot.clear()
      slot.install(b, CameraStatus(CameraState.OPENING))
      assertFalse(slot.fail(a, "late"))
      assertTrue(slot.current() === b)
      assertEquals(CameraState.OPENING, state())
      assertEquals(listOf(a), released)
   }

   // --------------------------------------------------------------------
   // The current owner's failure releases it and publishes ERROR.
   // --------------------------------------------------------------------
   @Test
   fun currentFailureReleasesAndErrors() {
      slot.install(a, CameraStatus(CameraState.OPENING))
      slot.fail(a, "lost")
      assertNull(slot.current())
      assertEquals(CameraState.ERROR, state())
      assertEquals("lost", slot.status.value.message)
      assertEquals(listOf(a), released)
   }

   // --------------------------------------------------------------------
   // fail(null) reports an error while nothing is open; it is ignored
   // once something is.
   // --------------------------------------------------------------------
   @Test
   fun failWithoutOwner() {
      slot.fail(null, "no camera")
      assertEquals(CameraState.ERROR, state())
      slot.install(a, CameraStatus(CameraState.OPENING))
      slot.fail(null, "ignored")
      assertEquals(CameraState.OPENING, state())
   }

   // --------------------------------------------------------------------
   // setStateIf moves only for the current owner and the right state.
   // --------------------------------------------------------------------
   @Test
   fun setStateIfGuards() {
      slot.install(a, CameraStatus(CameraState.SETTLING))
      assertFalse(slot.setStateIf(b, CameraState.SETTLING, CameraState.READY))
      assertFalse(slot.setStateIf(a, CameraState.OPENING, CameraState.READY))
      assertTrue(
         slot.setStateIf(a, CameraState.SETTLING, CameraState.READY) {
            it.copy(settleTimedOut = true)
         },
      )
      assertEquals(CameraState.READY, state())
      assertTrue(slot.status.value.settleTimedOut)
   }

   // --------------------------------------------------------------------
   // The new state is set before the action runs, so an end event
   // fired from inside it (an early stop) returns it to READY.
   // --------------------------------------------------------------------
   @Test
   fun transitionSetsStateBeforeAction() {
      slot.install(a, CameraStatus(CameraState.READY))
      var seen: CameraState? = null
      val ready = CameraState.READY
      val took = slot.tryTransition(a, ready, CameraState.STROBING) {
         seen = state()
         slot.setStateIf(a, CameraState.STROBING, CameraState.READY)
         true
      }
      assertTrue(took)
      assertEquals(CameraState.STROBING, seen)
      assertEquals(CameraState.READY, state())
   }

   // --------------------------------------------------------------------
   // A refused action moves the state back; a wrong state skips it.
   // --------------------------------------------------------------------
   @Test
   fun transitionRevertsOrSkips() {
      slot.install(a, CameraStatus(CameraState.READY))
      val ready = CameraState.READY
      val strobing = CameraState.STROBING
      assertFalse(slot.tryTransition(a, ready, strobing) { false })
      assertEquals(ready, state())
      var ran = false
      assertFalse(slot.tryTransition(a, strobing, ready) { ran = true; true })
      assertFalse(ran)
   }

   // --------------------------------------------------------------------
   // clear releases once and publishes CLOSED; again does nothing.
   // updateIf ignores a stale owner.
   // --------------------------------------------------------------------
   @Test
   fun clearAndUpdate() {
      slot.install(a, CameraStatus(CameraState.READY))
      assertTrue(slot.updateIf(a) { it.copy(cameraId = "0") })
      assertEquals("0", slot.status.value.cameraId)
      slot.clear()
      slot.clear()
      assertEquals(listOf(a), released)
      assertEquals(CameraState.CLOSED, state())
      assertFalse(slot.updateIf(a) { it.copy(cameraId = "1") })
   }
}
// ===== end SessionSlotTest =====
