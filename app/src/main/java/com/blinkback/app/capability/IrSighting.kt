// =======================================================================
// IrSighting.kt
// What one camera saw during the TV-remote test: whether a small spot
// flickered like a remote LED, how strongly, and where.
// =======================================================================
package com.blinkback.app.capability

// -----------------------------------------------------------------------
// How the remote test on one camera turned out.
//   SEEN             a small spot flickered: this camera sees infrared
//   NO_FLICKER       nothing flickered (IR-cut filter, or no press)
//   TOO_BROAD        much of the frame flickered: room light or exposure
//                    changing, not a remote LED
//   MOVING           the flicker slid between cells or spread out like
//                    an edge: hand shake against a steady light
//   TOO_FEW_FRAMES   not enough usable frames to judge
// -----------------------------------------------------------------------
enum class IrOutcome { SEEN, NO_FLICKER, TOO_BROAD, MOVING, TOO_FEW_FRAMES }

// -----------------------------------------------------------------------
//   outcome      see IrOutcome
//   strength     0..1, how hard the spot flickered; 0 unless SEEN
//   x, y         spot centre in frame pixels; -1 unless SEEN
//   framesUsed   frames that matched the first frame's size
// -----------------------------------------------------------------------
data class IrSighting(
   val outcome: IrOutcome,
   val strength: Float,
   val x: Float,
   val y: Float,
   val framesUsed: Int,
) {
   val seen: Boolean get() = outcome == IrOutcome.SEEN

   companion object {
      private const val NO_POSITION = -1f

      // -----------------------------------------------------------------
      // A sighting with no spot, for every outcome except SEEN.
      // -----------------------------------------------------------------
      fun none(outcome: IrOutcome, framesUsed: Int): IrSighting =
         IrSighting(outcome, 0f, NO_POSITION, NO_POSITION, framesUsed)
   }
}
// ===== end IrSighting =====
