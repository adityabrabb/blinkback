// =======================================================================
// CameraRig.kt
// Everything one open camera owns: its threads, frame grabber, device,
// capture loop and torch strobe. Takes the device the moment it opens,
// wires it up when the session is ready, and releases it all in one
// place. The camera thread lives until the device reports closed, so
// a release during opening still closes the device (RigLifecycle).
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
   private val life = RigLifecycle()

   // Touched only on the camera thread.
   private var device: CameraDevice? = null

   // Set once the session is ready; null before.
   @Volatile
   var loop: CaptureLoop? = null
      private set

   // Set once the session is ready; null before.
   @Volatile
   var strobe: TorchStrobe? = null
      private set

   // --------------------------------------------------------------------
   // Side effect: runs open (which hands the request to Camera2) and
   // records that a device may arrive. Returns what open returned.
   // --------------------------------------------------------------------
   fun startOpen(open: () -> Boolean): Boolean {
      life.onOpenStarted()
      val started = open()
      if (!started) life.onOpenRefused()
      return started
   }

   // --------------------------------------------------------------------
   // Side effect: keeps the newly opened device. False when the rig was
   // released meanwhile; the caller must then close the device.
   // Camera thread only.
   // --------------------------------------------------------------------
   fun adoptDevice(opened: CameraDevice): Boolean {
      if (!life.onDeviceOpened()) return false
      device = opened
      return true
   }

   // --------------------------------------------------------------------
   // Side effect: forgets the closed device and ends the camera thread
   // if the rig was released. Camera thread only.
   // --------------------------------------------------------------------
   fun onDeviceClosed() {
      device = null
      if (life.onDeviceClosed()) thread.quit()
   }

   // --------------------------------------------------------------------
   // Side effect: wires the ready session into a capture loop and strobe
   // and starts settling. Camera thread only. False if the rig was
   // released, has no device, or the session refused the first request;
   // the release step closes the device in every case.
   // --------------------------------------------------------------------
   fun attach(
      session: CameraCaptureSession,
      preview: Surface?,
      settings: ExposureSettings,
      onLocked: (Boolean) -> Unit,
   ): Boolean {
      val open = device ?: return false
      if (life.isReleased) return false
      val factory = CaptureRequestFactory(open, grabber.surface, preview)
      val target = SessionCaptureTarget(
         session, factory, grabber, thread.handler,
      )
      val newLoop = CaptureLoop(target, settings, onLocked)
      target.listener = newLoop
      loop = newLoop
      strobe = TorchStrobe(
         newLoop, thread.delayer, SystemClock::elapsedRealtime,
      )
      grabber.start(thread.handler)
      return newLoop.startSettling()
   }

   // --------------------------------------------------------------------
   // Side effect: stops the torch, closes the device and frees every
   // resource on the camera thread, so no callback runs mid-close. The
   // thread quits once the device reports closed, or after
   // RELEASE_TIMEOUT_MS if Camera2 never says so. Safe to call twice.
   // --------------------------------------------------------------------
   fun release() {
      if (!life.release()) return
      thread.handler.post { closeAll() }
      thread.handler.postDelayed(
         { thread.quit() }, CameraConstants.RELEASE_TIMEOUT_MS,
      )
   }

   // --------------------------------------------------------------------
   // Frame rate for the strobe pattern: measured if known, else target.
   // --------------------------------------------------------------------
   fun patternFps(): Int {
      val fps = grabber.stats().fps.roundToInt()
      return if (fps > 0) fps else CameraConstants.TARGET_FPS
   }

   // --------------------------------------------------------------------
   // Side effect: the actual close, in dependency order: torch, repeat,
   // device, then the surfaces and threads it was writing to.
   // --------------------------------------------------------------------
   private fun closeAll() {
      strobe?.stop()
      loop?.stop()
      val step = life.closeStep()
      if (step == CloseStep.CLOSE_DEVICE) device?.close()
      grabber.close()
      frameExecutor.shutdown()
      if (step == CloseStep.QUIT_THREAD) thread.quit()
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
