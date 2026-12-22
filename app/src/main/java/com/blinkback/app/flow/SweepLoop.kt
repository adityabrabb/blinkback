// =====================================================================
// SweepLoop.kt
// One tick of a running sweep (every TICK_MS, on the main thread):
// coverage, the lock flow, spot changes, the torch strobe and the
// SweepState the screen draws.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.camera.CameraConstants
import com.blinkback.app.camera.CameraSession
import com.blinkback.app.camera.CameraState
import com.blinkback.app.camera.StrobeMode
import com.blinkback.app.capability.LightingAdvice
import com.blinkback.app.capability.LightingAdvisor
import com.blinkback.app.capability.TorchSample
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.SpotRole
import com.blinkback.app.sweep.CoverageTracker
import com.blinkback.app.sweep.CoverageUpdate
import com.blinkback.app.sweep.PlanEvent
import com.blinkback.app.sweep.SpotPlanner
import com.blinkback.app.ui.state.LightingHint
import com.blinkback.app.ui.state.OverlayMapper
import com.blinkback.app.ui.state.RoomMarks
import com.blinkback.app.ui.state.SpotProgress
import com.blinkback.app.ui.state.SweepState
import kotlin.math.abs

class SweepLoop(
   private val camera: CameraSession,
   private val hub: FrameHub,
   private val coverage: CoverageTracker,
   private val sensorDeg: () -> Int,
) {
   @Volatile var latest: CoverageUpdate? = null

   // -----------------------------------------------------------------
   // Advances the sweep by one tick. Returns false once it is over.
   fun tick(run: SweepRun, nowMs: Long, slowFlash: Boolean): Boolean {
      run.ticks++
      if (run.stopAsked || run.planner.currentSpot() == null) return false
      val cov = coverageNow(run, nowMs)
      run.planner = SpotPlanner.withCoverage(run.planner, cov)
      if (latest?.tooFast == true && !run.warnedFast) {
         run.planner = SpotPlanner.advance(run.planner, PlanEvent.TOO_FAST)
         run.warnedFast = true
      }
      lockStep(run, nowMs)
      run.crops?.offer(run.planner.current, hub.candidates,
         hub.lastOn, hub.lastOff, nowMs)
      if (run.planner.finished) return false
      if (cov >= 1f && !run.lock.busy) {
         advance(run, PlanEvent.COVERAGE_REACHED, nowMs)
      }
      val mode = if (slowFlash) StrobeMode.SLOW else StrobeMode.FAST
      camera.startStrobe(mode)   // ignored while a burst runs or cools
      return run.planner.currentSpot() != null
   }

   // -----------------------------------------------------------------
   // Moves the planner with an event; a new spot starts clean.
   fun advance(run: SweepRun, event: PlanEvent, nowMs: Long) {
      val before = run.planner.current
      run.planner = SpotPlanner.advance(run.planner, event)
      if (run.planner.current != before) {
         coverage.reset()
         latest = null
         hub.clear()
         run.lock.reset()
         run.spotStartMs = nowMs
         run.warnedFast = false
      }
   }

   // -----------------------------------------------------------------
   // Viewpoints are covered by turning (rotation sensor); close-up
   // spots, and phones without the sensor, are covered by time.
   private fun coverageNow(run: SweepRun, nowMs: Long): Float {
      val role = run.planner.currentSpot()?.spot?.role
      if (role == SpotRole.VIEWPOINT && !run.timedCoverage) {
         return latest?.turnCoverage ?: 0f
      }
      val secs = (nowMs - run.spotStartMs) / FlowConstants.MS_PER_S
      return (secs / FlowConstants.HIDING_SPOT_SECONDS).coerceIn(0f, 1f)
   }

   // -----------------------------------------------------------------
   // Starts or finishes the step-aside test and acts on the result.
   private fun lockStep(run: SweepRun, nowMs: Long) {
      val lock = run.lock
      if (!lock.busy) {
         lock.maybeStart(hub.candidates, hub.lit, nowMs, hub.lastOff)
         return
      }
      if (!lock.due(nowMs)) return
      val after = hub.lit ?: return
      val r = lock.finish(
         after, hub.candidates, hub.lastOff, run.radioNearby(), nowMs,
      ) ?: return
      run.crops?.result(run.planner.current, r)
      when (r.level) {
         LockLevel.NONE -> Unit
         LockLevel.LENS_LIKE -> {
            run.finds += r
            advance(run, PlanEvent.LENS_LIKE, nowMs)
         }
         LockLevel.LOCKED, LockLevel.CONFIRMED -> {
            run.finds += r
            if (run.lockAtMs == null) run.lockAtMs = nowMs
            val on = camera.snapshotJpeg(true)?.payload
            val off = camera.snapshotJpeg(false)?.payload
            run.photos = listOfNotNull(on)
            run.blink = listOfNotNull(on, off)
            run.planner = SpotPlanner.advance(run.planner, PlanEvent.FOUND)
         }
      }
   }

   // -----------------------------------------------------------------
   // What the sweep screen shows this tick.
   fun state(run: SweepRun, slowFlash: Boolean): SweepState? {
      val spot = run.planner.currentSpot() ?: return null
      val step = run.planner.currentStep()
      val size = camera.status.value.frameSize
      val w = size?.width ?: CameraConstants.TARGET_WIDTH
      val h = size?.height ?: CameraConstants.TARGET_HEIGHT
      val live = hub.candidates.filter { it.blinkPairs > 0 }.map {
         LockResult(it, LockLevel.NONE, emptySet(), emptySet(), emptySet(), "")
      }
      return SweepState(
         stepIndex = run.planner.current,
         stepCount = run.planner.plan.size,
         spot = spot.spot,
         instruction = if (run.lock.busy) movePrompt(run.lock)
            else step?.instruction ?: "",
         coverage = step?.coverage ?: 0f,
         overlays = OverlayMapper.map(live, w, h, sensorDeg(), false),
         torchOn = camera.status.value.state == CameraState.STROBING,
         slowFlash = slowFlash,
         lighting = lighting(run),
         progress = SpotProgress.from(run.planner.steps),
         marks = RoomMarks.from(
            run.planner.steps, run.planner.current,
         ),
         previewAspect = OverlayMapper.previewAspect(w, h, sensorDeg()),
      )
   }

   // -----------------------------------------------------------------
   // Which move to ask for: aside first, then the other direction. The
   // first move is in frame axes, which lie sideways on most phones.
   private fun movePrompt(lock: LockFlow): String {
      val first = lock.firstMove ?: return STEP_ASIDE
      val sideways = OverlayMapper.quarterTurns(sensorDeg()) % 2 == 1
      val across = abs(if (sideways) first.dy else first.dx)
      val upDown = abs(if (sideways) first.dx else first.dy)
      return if (across >= upDown) RAISE else STEP_ASIDE_AGAIN
   }

   // -----------------------------------------------------------------
   // Room light from the newest torch-on and torch-off frames.
   private fun lighting(run: SweepRun): LightingHint {
      val on = hub.lastOn ?: return LightingHint.NONE
      val off = hub.lastOff ?: return LightingHint.NONE
      run.light = LightingAdvisor.advise(
         TorchSample.of(off).meanLuma, TorchSample.of(on).meanLuma, run.light,
      )
      return if (run.light == LightingAdvice.TOO_BRIGHT) {
         LightingHint.TOO_BRIGHT
      } else {
         LightingHint.NONE
      }
   }

   companion object {
      const val STEP_ASIDE =
         "Hold on: step one hand-width to the side, keep the spot in view"
      const val RAISE =
         "Good. Now raise the phone one hand-width, keep the spot in view"
      const val STEP_ASIDE_AGAIN =
         "Good. Now step one hand-width to the side, keep the spot in view"
   }
}
// ===== end SweepLoop =====
