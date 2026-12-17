// =======================================================================
// SessionSlot.kt
// Holds the one open camera (its "owner", a CameraRig in the app) and
// the published CameraStatus behind a single lock. The caller's thread
// (open, close, strobe) and the camera thread (device events) both
// change them; every change names its owner and is dropped if that
// owner was replaced or closed, so a late callback can neither release
// the new camera nor revive an old state.
// Pure logic (generic owner, no Android types) so the guards are
// unit-tested with plain objects.
// =======================================================================
package com.blinkback.app.camera

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// -----------------------------------------------------------------------
//   release   frees an owner that leaves the slot; called with the lock
//             held, so it must only post work, never wait on it
// -----------------------------------------------------------------------
class SessionSlot<R : Any>(private val release: (R) -> Unit) {
   private val lock = Any()
   private var current: R? = null
   private val mutableStatus =
      MutableStateFlow(CameraStatus(CameraState.CLOSED))

   // Current state, for the controller and UI.
   val status: StateFlow<CameraStatus> = mutableStatus.asStateFlow()

   // --------------------------------------------------------------------
   // Runs block with the slot's lock held, so a multi-step change (open,
   // strobe start) is seen by other threads as one step. Reentrant.
   // --------------------------------------------------------------------
   fun <T> locked(block: () -> T): T = synchronized(lock) { block() }

   // --------------------------------------------------------------------
   // The owner in the slot, or null when closed.
   // --------------------------------------------------------------------
   fun current(): R? = synchronized(lock) { current }

   // --------------------------------------------------------------------
   // Side effect: puts owner in the slot with status, releasing any
   // owner that was there.
   // --------------------------------------------------------------------
   fun install(owner: R, newStatus: CameraStatus) = synchronized(lock) {
      val old = current
      current = owner
      mutableStatus.value = newStatus
      if (old != null && old !== owner) release(old)
   }

   // --------------------------------------------------------------------
   // Side effect: empties the slot, releases its owner and publishes
   // CLOSED. Harmless when already empty.
   // --------------------------------------------------------------------
   fun clear() = synchronized(lock) {
      val old = current ?: return@synchronized
      current = null
      mutableStatus.value = CameraStatus(CameraState.CLOSED)
      release(old)
   }

   // --------------------------------------------------------------------
   // Side effect: if owner is still the one in the slot (null = slot
   // empty), empties it, releases owner and publishes ERROR with reason.
   // A stale owner changes nothing. Always false, so callers can
   // `return fail(...)`.
   // --------------------------------------------------------------------
   fun fail(owner: R?, reason: String): Boolean = synchronized(lock) {
      if (current !== owner) return@synchronized false
      current = null
      mutableStatus.value = CameraStatus(CameraState.ERROR, message = reason)
      if (owner != null) release(owner)
      false
   }

   // --------------------------------------------------------------------
   // Side effect: moves owner's state from -> to (applying more to the
   // new status), only if owner is current and the state is still from.
   // True when it moved.
   // --------------------------------------------------------------------
   fun setStateIf(
      owner: R,
      from: CameraState,
      to: CameraState,
      more: (CameraStatus) -> CameraStatus = { it },
   ): Boolean = synchronized(lock) {
      val now = mutableStatus.value
      if (current !== owner || now.state != from) return@synchronized false
      mutableStatus.value = more(now.copy(state = to))
      true
   }

   // --------------------------------------------------------------------
   // Side effect: moves owner from -> to before running action, so an
   // end event fired by the action already sees state `to`; moves back
   // if action reports it did not take. False (action not run) when
   // owner is stale or not in state from.
   // --------------------------------------------------------------------
   fun tryTransition(
      owner: R,
      from: CameraState,
      to: CameraState,
      action: () -> Boolean,
   ): Boolean = synchronized(lock) {
      if (!setStateIf(owner, from, to)) return@synchronized false
      val took = action()
      if (!took) setStateIf(owner, to, from)
      took
   }

   // --------------------------------------------------------------------
   // Side effect: applies change to the status if owner is current.
   // --------------------------------------------------------------------
   fun updateIf(owner: R, change: (CameraStatus) -> CameraStatus): Boolean =
      synchronized(lock) {
         if (current !== owner) return@synchronized false
         mutableStatus.value = change(mutableStatus.value)
         true
      }
}
// ===== end SessionSlot =====
