// =====================================================================
// SetupChecks.kt
// The two first-run checks: the TV-remote IR test (which camera sees
// infrared) and the torch self-test (how fast this torch can blink).
// Both record a few seconds of frames through the shared CameraSession.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.camera.CameraSession
import com.blinkback.app.camera.CameraState
import com.blinkback.app.camera.StrobeMode
import com.blinkback.app.capability.IrCameraIds
import com.blinkback.app.capability.IrCapability
import com.blinkback.app.capability.IrCheckRunner
import com.blinkback.app.capability.TorchSample
import com.blinkback.app.capability.TorchSelfTest
import com.blinkback.app.capability.TorchSelfTestResult
import com.blinkback.app.core.LumaFrame
import java.util.Collections
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class SetupChecks(
   private val camera: CameraSession,
   private val hub: FrameHub,
) {
   // -----------------------------------------------------------------
   // Point a TV remote at the phone and press a button: finds the
   // camera that sees the remote's IR LED, if any.
   suspend fun irCheck(): IrCapability {
      val ids = IrCameraIds.candidates(camera.cameras())
      val runner = IrCheckRunner({ id ->
         record(id, FlowConstants.IR_RECORD_MS, strobe = false)
      })
      return runner.run(ids)
   }

   // -----------------------------------------------------------------
   // Blinks the torch for a few seconds and measures how cleanly the
   // camera sees on and off frames alternate.
   suspend fun torchTest(): TorchSelfTestResult {
      val frames = record(null, FlowConstants.TORCH_TEST_MS, strobe = true)
      return TorchSelfTest.analyze(frames.map { TorchSample.of(it) })
   }

   // -----------------------------------------------------------------
   // Opens the camera, records frames for ms milliseconds (optionally
   // with the torch strobing), then closes it again.
   private suspend fun record(
      cameraId: String?,
      ms: Long,
      strobe: Boolean,
   ): List<LumaFrame> {
      val frames = Collections.synchronizedList(ArrayList<LumaFrame>())
      camera.close()
      if (!camera.open(cameraId)) return emptyList()
      try {
         if (!waitReady(camera)) return emptyList()
         hub.tap = { frames.add(it) }
         if (strobe) camera.startStrobe(StrobeMode.FAST)
         delay(ms)
      } finally {
         hub.tap = null
         camera.stopStrobe()
         camera.close()
      }
      return synchronized(frames) { frames.toList() }
   }

   companion object {
      // ----------------------------------------------------------------
      // Waits until the camera is ready (or failed). False on timeout.
      suspend fun waitReady(camera: CameraSession): Boolean {
         val s = withTimeoutOrNull(FlowConstants.CAMERA_READY_WAIT_MS) {
            camera.status.first {
               it.state == CameraState.READY || it.state == CameraState.ERROR
            }
         }
         return s?.state == CameraState.READY
      }
   }
}
// ===== end SetupChecks =====
