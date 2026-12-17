// =======================================================================
// FramePairer.kt
// Matches each torch-on frame with the nearest torch-off frame in time,
// so the diff cancels room light while the phone has barely moved.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import kotlin.math.abs

// -----------------------------------------------------------------------
// A torch-on frame and the torch-off frame it is compared against.
// -----------------------------------------------------------------------
data class FramePair(val on: LumaFrame, val off: LumaFrame)

// -----------------------------------------------------------------------
// Stateful pairer. Every ON frame yields at most one pair: with the
// latest OFF frame if there is a fresh one, otherwise with the next OFF
// frame that arrives. AMBIGUOUS and UNKNOWN frames are skipped.
// -----------------------------------------------------------------------
class FramePairer {
   private var lastOn: LumaFrame? = null
   private var lastOnPaired = false
   private var lastOff: LumaFrame? = null

   // --------------------------------------------------------------------
   // Side effect: remembers the frame by its label. Returns a new pair
   // when this frame completes one, else null.
   // --------------------------------------------------------------------
   fun offer(frame: LumaFrame, label: FrameLabel): FramePair? =
      when (label) {
         FrameLabel.ON -> offerOn(frame)
         FrameLabel.OFF -> offerOff(frame)
         FrameLabel.AMBIGUOUS, FrameLabel.UNKNOWN -> null
      }

   // --------------------------------------------------------------------
   // The newest frame labelled ON, for the step-aside "before" frame.
   // --------------------------------------------------------------------
   fun latestOn(): LumaFrame? = lastOn

   // --------------------------------------------------------------------
   // Side effect: forgets both remembered frames.
   // --------------------------------------------------------------------
   fun reset() {
      lastOn = null
      lastOnPaired = false
      lastOff = null
   }

   // --------------------------------------------------------------------
   // Side effect: stores the ON frame; pairs it with a fresh OFF frame.
   // --------------------------------------------------------------------
   private fun offerOn(frame: LumaFrame): FramePair? {
      lastOn = frame
      val off = lastOff
      val pair = if (off != null && canPair(frame, off)) {
         FramePair(frame, off)
      } else {
         null
      }
      lastOnPaired = pair != null
      return pair
   }

   // --------------------------------------------------------------------
   // Side effect: stores the OFF frame; completes a waiting ON frame.
   // --------------------------------------------------------------------
   private fun offerOff(frame: LumaFrame): FramePair? {
      lastOff = frame
      val on = lastOn
      if (on == null || lastOnPaired || !canPair(on, frame)) return null
      lastOnPaired = true
      return FramePair(on, frame)
   }

   // --------------------------------------------------------------------
   // Two frames can be subtracted only if they are the same size and
   // close enough in time that the scene has not moved much.
   // --------------------------------------------------------------------
   private fun canPair(a: LumaFrame, b: LumaFrame): Boolean =
      a.width == b.width && a.height == b.height &&
         abs(a.timestampNs - b.timestampNs) <=
         VisionConstants.PAIR_MAX_GAP_NS
}
// ===== end FramePairer =====
