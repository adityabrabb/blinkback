// =======================================================================
// Strobe.kt
// The torch request patterns the camera module really plays, for the
// synthetic tests: FAST [on, off] and SLOW [6 on, 6 off], each in 2 s
// bursts with a 1 s torch-off rest between them.
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// A strobe of `on` requested frames then `off` unrequested ones,
// repeated for `burst` frames, then `rest` frames with the torch off.
// burst = 0 strobes forever with no rest. The first `delay` frames are
// torch-off, as when the camera was idle before the first burst.
// -----------------------------------------------------------------------
data class Strobe(
   val on: Int,
   val off: Int,
   val burst: Int = 0,
   val rest: Int = 0,
   val delay: Int = 0,
) {
   // --------------------------------------------------------------------
   // Whether frame i asks for the torch.
   // --------------------------------------------------------------------
   fun requested(i: Int): Boolean {
      val t = i - delay
      if (t < 0) return false
      val k = if (burst > 0) t % (burst + rest) else t
      if (burst > 0 && k >= burst) return false
      return k % (on + off) < on
   }

   // --------------------------------------------------------------------
   // Whether the torch actually lit frame i when it lags by `lag`.
   // --------------------------------------------------------------------
   fun lit(i: Int, lag: Int): Boolean = i >= lag && requested(i - lag)

   companion object {
      // ----- 30 fps: 2 s bursts (60 frames), 1 s rests (30 frames).
      private const val BURST = 60
      private const val REST = 30
      val EVEN3 = Strobe(3, 3)
      val FAST = Strobe(1, 1, BURST, REST)
      val SLOW = Strobe(6, 6, BURST, REST)
   }
}
// ===== end Strobe =====
