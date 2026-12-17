// =====================================================================
// SweepController.kt
// Owns the modules and the screen flow: Setup -> Sweep -> Verdict ->
// After-find, plus the test table. Screens read `screen`; buttons call
// the on* functions. Runs on the main thread (lifecycle scope).
// =====================================================================
package com.blinkback.app.flow

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.view.Surface
import com.blinkback.app.camera.CameraSession
import com.blinkback.app.capability.IrCapability
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.Verdict
import com.blinkback.app.evidence.EvidenceWriterFactory
import com.blinkback.app.evidence.StoreResult
import com.blinkback.app.radio.RadioScannerFactory
import com.blinkback.app.sweep.CoverageTracker
import com.blinkback.app.sweep.PlanEvent
import com.blinkback.app.sweep.RotationSource
import com.blinkback.app.sweep.SpotPlanner
import com.blinkback.app.telemetry.AndroidPowerSource
import com.blinkback.app.telemetry.PerfMeter
import com.blinkback.app.telemetry.RunLogger
import com.blinkback.app.ui.state.AppScreen
import com.blinkback.app.ui.state.SetupState
import com.blinkback.app.ui.state.TestTableState
import com.blinkback.app.ui.state.VerdictStateBuilder
import com.blinkback.app.vision.BlinkTracker
import com.blinkback.app.vision.IrGlowFinderImpl
import com.blinkback.app.vision.LockRules
import com.blinkback.app.vision.StepAsideTest
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class SweepController(context: Context, private val scope: CoroutineScope) {
   private val app = context.applicationContext
   private val camera = CameraSession(app)
   private val perf = PerfMeter(AndroidPowerSource(app))
   private val hub = FrameHub(BlinkTracker(), perf)
   private val checks = SetupChecks(camera, hub)
   private val radio = RadioScannerFactory.create(app)
   private val evidence = EvidenceWriterFactory.create(app)
   private val runs = RunLogger(app.filesDir)
   private val coverage = CoverageTracker()
   private val lens = LiteRtLens(app)
   private var sensorDeg = FlowConstants.DEFAULT_SENSOR_DEG
   private val loop = SweepLoop(camera, hub, coverage) { sensorDeg }
   private val rotation = RotationSource(app, coverage) { loop.latest = it }
   private val preview = MutableStateFlow<Surface?>(null)
   private val _screen =
      MutableStateFlow<AppScreen>(AppScreen.Setup(SetupState()))
   val screen: StateFlow<AppScreen> = _screen

   val setupActions = SetupFlow(this)
   internal var setup = SetupState()
      set(value) { field = value; _screen.value = AppScreen.Setup(value) }
   internal var ir: IrCapability? = null
   var label = TestLabel.NONE   // kill-test ground truth, set over adb
   private var run: SweepRun? = null
   private var job: Job? = null
   private var verdict: Verdict? = null
   private var saved: StoreResult? = null

   init { camera.setSink(hub) }
   internal fun checks(): SetupChecks = checks
   // -----------------------------------------------------------------
   // The preview surface came or went (SurfaceView callbacks).
   fun setPreview(surface: Surface?) { preview.value = surface }

   // -----------------------------------------------------------------
   // Starts a sweep: open the back camera with the preview, scan radio
   // once, then tick until the plan ends, a camera is found or Finish.
   fun startSweep() {
      if (job?.isActive == true) return
      val started = System.currentTimeMillis()
      val glow = if (ir?.canSeeIr == true) IrGlowFinderImpl() else null
      perf.startRun()
      val r = SweepRun(
         SpotPlanner.start(FlowConstants.DEFAULT_ROOM),
         LockFlow(LockRules(), StepAsideTest(), glow, lens),
         started, perf.snapshot(), timedCoverage = !rotation.start(),
      )
      run = r
      if (label.isTest) r.crops = CropLog(app.filesDir, label, started)
      showSweep(r)
      scope.launch {
         r.radioStart = runCatching { radio.snapshot() }.getOrNull()
      }
      job = scope.launch {
         val surface = withTimeoutOrNull(FlowConstants.PREVIEW_WAIT_MS) {
            preview.filterNotNull().first()
         }
         camera.close()
         if (camera.open(null, surface) && SetupChecks.waitReady(camera)) {
            sensorDeg = sensorDegrees(camera.status.value.cameraId)
            hub.clear()
            hub.detecting = true
            while (loop.tick(r, System.currentTimeMillis(), setup.slowFlash)) {
               showSweep(r)
               delay(FlowConstants.TICK_MS)
            }
         }
         finishSweep(r)
      }
   }

   private fun showSweep(r: SweepRun) {
      val state = loop.state(r, setup.slowFlash) ?: return
      _screen.value = AppScreen.Sweep(state)
   }

   fun skipSpot() {
      val r = run ?: return
      loop.advance(r, PlanEvent.USER_SKIPPED, System.currentTimeMillis())
   }

   fun finishEarly() { run?.stopAsked = true }

   // -----------------------------------------------------------------
   // Stops the camera, saves evidence for a real find, logs the run and
   // shows the verdict.
   private suspend fun finishSweep(r: SweepRun) {
      hub.detecting = false
      r.crops?.close()
      camera.stopStrobe()
      camera.close()
      rotation.stop()
      val end = System.currentTimeMillis()
      val v = VerdictMaker.verdict(r, ir, lens.info, end)
      val top = v.finds.maxByOrNull { it.level }
      saved = top?.takeIf { it.level >= LockLevel.LOCKED }?.let { f ->
         withContext(Dispatchers.IO) {
            evidence.save(f, r.photos, r.blink, v)
         }
      }
      val endPerf = perf.snapshot()
      withContext(Dispatchers.IO) {
         runs.append(VerdictMaker.record(
            runs.nextRunId(), v, label, VerdictMaker.lighting(r.light),
            r.perfStart to endPerf, perf.meanFps(), r.lockAtMs,
         ))
      }
      verdict = v
      run = null
      _screen.value = AppScreen.Verdict(VerdictStateBuilder.build(v))
   }

   fun showAfterFind() {
      val v = verdict ?: return
      _screen.value = AppScreen.AfterFind(VerdictMaker.afterFind(v, saved))
   }

   fun showVerdict() {
      val v = verdict ?: return
      _screen.value = AppScreen.Verdict(VerdictStateBuilder.build(v))
   }

   fun showSetup() { _screen.value = AppScreen.Setup(setup) }

   fun showTestTable() {
      val rows = VerdictMaker.testRuns(runs.readAll())
      _screen.value = AppScreen.TestTable(TestTableState(rows))
   }

   // -----------------------------------------------------------------
   // Files of the saved evidence folder, for the share sheet.
   fun evidenceFiles(): List<File> =
      EvidenceFiles.of(app.filesDir, saved as? StoreResult.Saved)

   fun complaintFile(): File? = EvidenceFiles.complaint(evidenceFiles())

   fun stop() {
      job?.cancel()
      camera.stopStrobe()
      camera.close()
      rotation.stop()
   }

   // -----------------------------------------------------------------
   // Sensor rotation of the open camera, for mapping rings to screen.
   private fun sensorDegrees(id: String): Int = runCatching {
      val cm = app.getSystemService(CameraManager::class.java)
      cm.getCameraCharacteristics(id)
         .get(CameraCharacteristics.SENSOR_ORIENTATION)
   }.getOrNull() ?: FlowConstants.DEFAULT_SENSOR_DEG
}
// ===== end SweepController =====
