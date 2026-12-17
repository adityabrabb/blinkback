// =======================================================================
// TorchLag.kt
// Measures how many frames the torch trails its requests, and how well
// each strobe speed holds up. Only the last frame of each requested run
// is scored: that is the frame a strobe relies on, and it is the one
// that has had the most time for the torch to settle.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.capability.CapabilityConstants as K

// -----------------------------------------------------------------------
// One run of equal torch requests.
//   end      index of the run's last frame
//   length   frames in the run
//   on       torch requested on for the run
// -----------------------------------------------------------------------
data class TorchRun(val end: Int, val length: Int, val on: Boolean)

// -----------------------------------------------------------------------
// How many scored runs matched, out of how many were scored.
// -----------------------------------------------------------------------
data class RunScore(val scored: Int, val matched: Int) {
   val agreement: Float
      get() = if (scored == 0) 0f else matched.toFloat() / scored
}

object TorchLag {

   // --------------------------------------------------------------------
   // Splits the requests into runs. The final run is dropped because
   // the test may have stopped part-way through it.
   // --------------------------------------------------------------------
   fun runs(requested: List<Boolean>): List<TorchRun> {
      val out = mutableListOf<TorchRun>()
      var start = 0
      for (i in 1..requested.size) {
         if (i == requested.size || requested[i] != requested[start]) {
            out += TorchRun(i - 1, i - start, requested[start])
            start = i
         }
      }
      return out.dropLast(1)
   }

   // --------------------------------------------------------------------
   // Scores runs whose settled frame, shifted by lag, lies inside the
   // test. lengthOnly limits scoring to runs of that length; null
   // scores every run.
   // --------------------------------------------------------------------
   fun score(
      runs: List<TorchRun>,
      states: List<LightState>,
      lag: Int,
      lengthOnly: Int? = null,
   ): RunScore {
      var scored = 0
      var matched = 0
      for (run in runs) {
         val at = run.end + lag
         if (lag < 0 || at >= states.size) continue
         if (lengthOnly != null && run.length != lengthOnly) continue
         scored++
         val want = if (run.on) LightState.ON else LightState.OFF
         if (states[at] == want) matched++
      }
      return RunScore(scored, matched)
   }

   // --------------------------------------------------------------------
   // The lag, 0..TORCH_MAX_LAG_FRAMES, at which the most settled frames
   // match. Ties go to the shorter lag. Lags that leave fewer than
   // TORCH_MIN_RUNS runs to score are not considered.
   // --------------------------------------------------------------------
   fun estimate(runs: List<TorchRun>, states: List<LightState>): Int {
      var best = 0
      var bestAgreement = -1f
      for (lag in 0..K.TORCH_MAX_LAG_FRAMES) {
         val s = score(runs, states, lag)
         if (s.scored < K.TORCH_MIN_RUNS) continue
         if (s.agreement > bestAgreement) {
            best = lag
            bestAgreement = s.agreement
         }
      }
      return best
   }
}
// ===== end TorchLag =====
