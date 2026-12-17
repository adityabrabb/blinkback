// =======================================================================
// CameraRig.kt
// Everything one open camera owns: its threads, frame grabber, device,
// capture loop and torch strobe. Built on open, wired up when the
// device is ready, and released in one place so nothing is leaked or
// closed twice.
// =======================================================================
package com.blinkback.app.camera

import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.os.SystemClock
import android.view.Surface
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
//   info            the camera being opened
//   thread          camera callback thread
//   frameExecutor   single thread that runs the vision sink
// -----------------------------------------------------------------------
class CameraRig private constructor(
   val info: CameraInfo,
   val grabber: FrameGrabber,
   val thread: CameraThread,
   private val frameExecutor: ExecutorService,
) {
   @Volatile
   private var device: CameraDevice? = null

   @Volatile
   private var released = false

   // Set once the device is ready; null before.
   @Volatile
   var loop: CaptureLoop? = null
      private set

   // Set once the device is ready; null before.
   @Volatile
   var strobe: TorchStrobe? = null
      private set

   // --------------------------------------------------------------------
   // Side effect: wires the ready device into a capture loop and strobe
   // and starts settling. Runs on the camera thread. Returns false (and
   // closes the device) if the rig was released meanwhile or the
   // session refused the first request.
   // --------------------------------------------------------------------
   fun attach(
      device: CameraDevice,
      session: CameraCaptureSession,
      preview: Surface?,
      settings: ExposureSettings,
      onLocked: (Boolean) -> Unit,
   ): Boolean {
      if (released) {
         device.close()
         return false
      }
      this.device = device
      val factory = CaptureRequestFactory(device, grabber.surface, preview)
      val newLoop = CaptureLoop(
         session, factory, grabber, thread.handler, settings, onLocked,
      )
      loop = newLoop
      strobe = TorchStrobe(
         newLoop, thread.delayer, SystemClock::elapsedRealtime,
      )
      grabber.start(thread.handler)
      return newLoop.startSettling()
   }

   // --------------------------------------------------------------------
   // Side effect: stops the torch, closes the device and frees every
   // resource, on the camera thread so no callback runs mid-close.
   // Safe to call more than once.
   // --------------------------------------------------------------------
   fun release() {
      if (released) return
      released = true
      thread.handler.post { closeAll() }
      thread.quit()
   }

   // --------------------------------------------------------------------
   // Frame rate for the strobe pattern: measured if known, else target.
   // --------------------------------------------------------------------
   fun patternFps(): Int {
      val fps = grabber.stats().fps.roundToInt()
      return if (fps > 0) fps else CameraConstants.TARGET_FPS
   }

   // --------------------------------------------------------------------
   // Side effect: the actual close, in dependency order.
   // --------------------------------------------------------------------
   private fun closeAll() {
      strobe?.stop()
      loop?.stop()
      device?.close()
      device = null
      grabber.close()
      frameExecutor.shutdown()
   }

   companion object {
      // -----------------------------------------------------------------
      // Side effect: a rig for info with its own camera and frame
      // threads. Null when no frame size fits or the reader cannot be
      // made; nothing is left running then.
      // -----------------------------------------------------------------
      fun create(info: CameraInfo): CameraRig? {
         val size = CameraChoice.frameSize(info.yuvSizes) ?: return null
         val frames = Executors.newSingleThreadExecutor { r ->
            Thread(r, CameraConstants.FRAME_THREAD_NAME)
         }
         val grabber = FrameGrabber.create(size, frames) ?: run {
            frames.shutdown()
            return null
         }
         return CameraRig(info, grabber, CameraThread(), frames)
      }
   }
}
// ===== end CameraRig =====
