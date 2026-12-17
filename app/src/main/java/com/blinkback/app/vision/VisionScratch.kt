// =======================================================================
// VisionScratch.kt
// Reusable work buffers for the per-pair image steps. At 640x480 one
// pair needs about 7 MB of arrays; allocating them afresh at 15 pairs a
// second makes enough garbage for GC pauses that drop camera frames and
// break on/off pairing. One scratch per detector keeps them alive.
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// Named int buffers, one per use, so two steps never share one.
// -----------------------------------------------------------------------
enum class IntSlot { IMAGE, POOLED, RESIDUAL, STACK, HISTOGRAM }

// -----------------------------------------------------------------------
// Named boolean buffers.
// -----------------------------------------------------------------------
enum class BoolSlot { MASK, SEEN }

// -----------------------------------------------------------------------
// Hands out buffers by slot at an exact size. A buffer is reallocated
// only when the size asked for changes (a new frame size). Contents are
// whatever the previous user left: callers that need zeros clear them.
// Not thread-safe: one owner on one thread.
// -----------------------------------------------------------------------
class VisionScratch {
   private val ints = arrayOfNulls<IntArray>(IntSlot.entries.size)
   private val bools = arrayOfNulls<BooleanArray>(BoolSlot.entries.size)
   private var longs = LongArray(0)

   // --------------------------------------------------------------------
   // Side effect: may replace the slot's buffer. Returns an int buffer
   // of exactly `size` entries (negative sizes read as 0).
   // --------------------------------------------------------------------
   fun ints(slot: IntSlot, size: Int): IntArray {
      val safe = size.coerceAtLeast(0)
      val held = ints[slot.ordinal]
      if (held != null && held.size == safe) return held
      return IntArray(safe).also { ints[slot.ordinal] = it }
   }

   // --------------------------------------------------------------------
   // Side effect: may replace the slot's buffer. Returns a boolean
   // buffer of exactly `size` entries.
   // --------------------------------------------------------------------
   fun bools(slot: BoolSlot, size: Int): BooleanArray {
      val safe = size.coerceAtLeast(0)
      val held = bools[slot.ordinal]
      if (held != null && held.size == safe) return held
      return BooleanArray(safe).also { bools[slot.ordinal] = it }
   }

   // --------------------------------------------------------------------
   // Side effect: may replace the buffer. The one long buffer (the
   // integral image), exactly `size` entries.
   // --------------------------------------------------------------------
   fun longs(size: Int): LongArray {
      val safe = size.coerceAtLeast(0)
      if (longs.size != safe) longs = LongArray(safe)
      return longs
   }
}
// ===== end VisionScratch =====
