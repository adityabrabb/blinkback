// =======================================================================
// TorchSelfTest.kt
// The first-run torch self-test. Android does not promise when a torch
// request takes effect, so before the first sweep the camera plays
// testPattern() for about 3 s and this measures, from the light each
// frame actually caught, the torch lag and the fastest clean strobe.
// Pure logic, no Android types.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.camera.CameraConstants
import com.blinkback.app.capability.CapabilityConstants as K
import kotlin.math.roundToInt

object TorchSelfTest {

   // --------------------------------------------------------------------
   // The torch requests to play: off, on, off lead runs (they pin the
   // lag), then fast [on, off] pairs, then medium [on, on, off, off].
   // --------------------------------------------------------------------
   fun testPattern(): List<Boolean> {
      val lead = K.TEST_LEAD_FRAMES
      val run = CameraConstants.FAST_RUN_FRAMES
      val pair = List(run) { true } + List(run) { false }
      val fast = List(K.TEST_FAST_PAIRS) { pair }.flatten()
      val quad = List(K.MEDIUM_RUN_FRAMES) { true } +
         List(K.MEDIUM_RUN_FRAMES) { false }
      val medium = List(K.TEST_MEDIUM_QUADS) { quad }.flatten()
      return List(lead) { false } + List(lead) { true } +
         List(lead) { false } + fast + medium
   }

   // --------------------------------------------------------------------
   // Judges the recorded test, one sample per frame in capture order.
   // Never throws; bad input gives NOT_ENOUGH_DATA.
   // --------------------------------------------------------------------
   fun analyze(samples: List<TorchSample>): TorchSelfTestResult {
      val fps = LumaStats.fps(samples.map { it.timestampNs }) ?: K.DEFAULT_FPS
      val hold = holdRunFrames(fps)
      if (!hasEnough(samples)) {
         return TorchSelfTestResult.unjudged(TorchStatus.NOT_ENOUGH_DATA, hold)
      }
      val means = samples.map { it.meanLuma }
      val levels = TorchLevels.of(means)
      if (levels == null || levels.contrast < K.TORCH_MIN_CONTRAST) {
         val contrast = levels?.contrast ?: 0f
         return TorchSelfTestResult.unjudged(
            TorchStatus.NO_TORCH, hold, contrast, levels?.low ?: 0f,
         )
      }
      val states = means.map { levels.stateOf(it) }
      val runs = TorchLag.runs(samples.map { it.torchRequested })
      val lag = TorchLag.estimate(runs, states)
      val fastRun = CameraConstants.FAST_RUN_FRAMES
      val fast = TorchLag.score(runs, states, lag, fastRun)
      val medium = TorchLag.score(runs, states, lag, K.MEDIUM_RUN_FRAMES)
      val speed = recommend(fast, medium)
      return TorchSelfTestResult(
         status = TorchStatus.OK,
         speed = speed,
         lagFrames = lag,
         fastAgreement = fast.agreement,
         mediumAgreement = medium.agreement,
         contrast = levels.contrast,
         roomLevel = levels.low,
         runFrames = runFramesFor(speed, hold),
      )
   }

   // --------------------------------------------------------------------
   // Frames per hold-still run: HOLD_ON_SECONDS at the measured rate,
   // within what the camera module's strobe accepts.
   // --------------------------------------------------------------------
   fun holdRunFrames(fps: Int): Int {
      val rate = if (fps > 0) fps else K.DEFAULT_FPS
      return (rate * K.HOLD_ON_SECONDS).roundToInt()
         .coerceIn(1, CameraConstants.MAX_RUN_FRAMES)
   }

   // --------------------------------------------------------------------
   // The fastest speed whose settled frames came out clean often enough,
   // judged only when enough runs of that speed were played.
   // --------------------------------------------------------------------
   private fun recommend(fast: RunScore, medium: RunScore): StrobeSpeed =
      when {
         isClean(fast) -> StrobeSpeed.FAST
         isClean(medium) -> StrobeSpeed.MEDIUM
         else -> StrobeSpeed.HOLD_STILL
      }

   // --------------------------------------------------------------------
   // True when a speed was played enough and nearly always came clean.
   // --------------------------------------------------------------------
   private fun isClean(score: RunScore): Boolean =
      score.scored >= K.TORCH_MIN_RUNS &&
         score.agreement >= K.TORCH_CLEAN_AGREEMENT

   // --------------------------------------------------------------------
   // Run length for a recommended speed.
   // --------------------------------------------------------------------
   private fun runFramesFor(speed: StrobeSpeed, hold: Int): Int =
      when (speed) {
         StrobeSpeed.FAST -> CameraConstants.FAST_RUN_FRAMES
         StrobeSpeed.MEDIUM -> K.MEDIUM_RUN_FRAMES
         StrobeSpeed.HOLD_STILL -> hold
      }

   // --------------------------------------------------------------------
   // Enough frames, with the torch requested both on and off.
   // --------------------------------------------------------------------
   private fun hasEnough(samples: List<TorchSample>): Boolean =
      samples.size >= K.TORCH_MIN_SAMPLES &&
         samples.any { it.torchRequested } &&
         samples.any { !it.torchRequested }
}
// ===== end TorchSelfTest =====
