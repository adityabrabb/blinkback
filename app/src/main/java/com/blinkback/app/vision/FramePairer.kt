// =======================================================================
// FramePairer.kt
// Matches torch-on frames with torch-off frames next to them in time,
// so the diff cancels room light while the phone has barely moved.
// Each on/off transition gives one pair, never one pair per on frame:
// in a 6-on/6-off strobe, six on frames against one off frame would
// count a single flash (or a single stray brightening) six times.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import kotlin.math.abs

// -----------------------------------------------------------------------
// A torch-on frame and the torch-off frame it is compared against.
// -----------------------------------------------------------------------
data class FramePair(val on: LumaFrame, val off: LumaFrame)

// -----------------------------------------------------------------------
// Stateful pairer. Every frame is used in at most one pair:
//   off -> on   the first ON after an unused OFF pairs with that OFF
//   on -> off   the last ON of a run waits and pairs with the next OFF
// So FAST [on, off] gives one pair per cycle and SLOW 6/6 gives two,
// each from adjacent frames. AMBIGUOUS and UNKNOWN frames are skipped.
// -----------------------------------------------------------------------
class FramePairer {
   private var lastOn: LumaFrame? = null
   private var pendingOn: LumaFrame? = null
   private var lastOff: LumaFrame? = null
   private var lastOffUsed = false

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
   // Side effect: forgets every remembered frame.
   // --------------------------------------------------------------------
   fun reset() {
      lastOn = null
      pendingOn = null
      lastOff = null
      lastOffUsed = false
   }

   // --------------------------------------------------------------------
   // Side effect: pairs the ON frame with a fresh, unused OFF frame, or
   // holds it (replacing any older one held) for the next OFF frame.
   // --------------------------------------------------------------------
   private fun offerOn(frame: LumaFrame): FramePair? {
      lastOn = frame
      val off = lastOff
      if (off != null && !lastOffUsed && canPair(frame, off)) {
         lastOffUsed = true
         pendingOn = null
         return FramePair(frame, off)
      }
      pendingOn = frame
      return null
   }

   // --------------------------------------------------------------------
   // Side effect: stores the OFF frame; completes the ON frame held,
   // which is the ON frame nearest to it. A held frame too old to pair
   // is dropped.
   // --------------------------------------------------------------------
   private fun offerOff(frame: LumaFrame): FramePair? {
      lastOff = frame
      lastOffUsed = false
      val on = pendingOn ?: return null
      pendingOn = null
      if (!canPair(on, frame)) return null
      lastOffUsed = true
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
