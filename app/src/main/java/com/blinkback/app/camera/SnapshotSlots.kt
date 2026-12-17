// =======================================================================
// SnapshotSlots.kt
// Keeps the newest torch-on frame and the newest torch-off frame (as
// NV21 bytes) for the evidence pack, each with its timestamp. A frame
// is packed into a staging buffer as soon as its image arrives, and
// only moves into a slot once its torch tag is known, so a snapshot
// always says truthfully whether the torch was asked for.
// Pure logic, no Android types; buffers are reused, never reallocated.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// Thread-safe: the camera thread writes, any thread reads.
//   byteCount   size of one frame's bytes; 0 or less stores nothing
// -----------------------------------------------------------------------
class SnapshotSlots(byteCount: Int) {
   private val size = byteCount.coerceAtLeast(0)
   private val staged = Slot(size)
   private val lit = Slot(size)
   private val dark = Slot(size)

   // --------------------------------------------------------------------
   // One reusable buffer and the timestamp of what it holds; null
   // timestamp means it holds nothing valid.
   // --------------------------------------------------------------------
   private class Slot(size: Int) {
      val bytes = ByteArray(size)
      var timestampNs: Long? = null
   }

   // --------------------------------------------------------------------
   // Side effect: lets fill write the frame at timestampNs into the
   // staging buffer. fill returns false when it could not; the staged
   // frame is then dropped. Returns what fill returned.
   // --------------------------------------------------------------------
   @Synchronized
   fun stage(timestampNs: Long, fill: (ByteArray) -> Boolean): Boolean {
      staged.timestampNs = null
      if (size == 0 || !fill(staged.bytes)) return false
      staged.timestampNs = timestampNs
      return true
   }

   // --------------------------------------------------------------------
   // Side effect: the staged frame, if it is the one at timestampNs,
   // becomes the newest torch-on or torch-off snapshot. False when the
   // staged frame is a different one (it was already replaced).
   // --------------------------------------------------------------------
   @Synchronized
   fun commit(timestampNs: Long, torchRequested: Boolean): Boolean {
      if (staged.timestampNs != timestampNs) return false
      val slot = if (torchRequested) lit else dark
      staged.bytes.copyInto(slot.bytes)
      slot.timestampNs = timestampNs
      return true
   }

   // --------------------------------------------------------------------
   // A copy of the newest snapshot: torch-on (true), torch-off (false)
   // or whichever is newer (null). Null when there is none yet.
   // --------------------------------------------------------------------
   @Synchronized
   fun latest(torchOn: Boolean? = null): TaggedFrame<ByteArray>? {
      val slot = when (torchOn) {
         true -> lit
         false -> dark
         null -> newer()
      }
      val ts = slot.timestampNs ?: return null
      return TaggedFrame(slot.bytes.copyOf(), ts, slot === lit)
   }

   // --------------------------------------------------------------------
   // Side effect: forgets every frame (new session).
   // --------------------------------------------------------------------
   @Synchronized
   fun clear() {
      staged.timestampNs = null
      lit.timestampNs = null
      dark.timestampNs = null
   }

   // --------------------------------------------------------------------
   // The slot holding the newer frame; an empty slot counts as oldest.
   // --------------------------------------------------------------------
   private fun newer(): Slot {
      val litTs = lit.timestampNs ?: return dark
      val darkTs = dark.timestampNs ?: return lit
      return if (litTs >= darkTs) lit else dark
   }
}
// ===== end SnapshotSlots =====
