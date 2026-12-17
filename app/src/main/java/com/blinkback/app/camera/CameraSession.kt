// =======================================================================
// CameraSession.kt
// The camera module's front door for the sweep controller and the UI:
// open a camera with locked exposure, stream LumaFrames to a FrameSink,
// run short torch strobe bursts, and save a colour JPEG for evidence.
// State is published as a StateFlow; errors become ERROR, never a crash.
// All state changes go through one SessionSlot lock, so calls from the
// UI and callbacks from the camera thread cannot interleave.
// =======================================================================
package com.blinkback.app.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.view.Surface
import androidx.core.content.ContextCompat
import com.blinkback.app.core.FrameSink
import kotlinx.coroutines.flow.StateFlow

class CameraSession(context: Context) {
   private val appContext = context.applicationContext
   private val manager: CameraManager? =
      appContext.getSystemService(CameraManager::class.java)
   private val slot = SessionSlot<CameraRig> { it.release() }

   @Volatile
   private var sink: FrameSink? = null

   // Current state; collect it to follow open, lock, strobe and errors.
   val status: StateFlow<CameraStatus> = slot.status

   // --------------------------------------------------------------------
   // Every camera on the phone (for the IR check's front/back choice).
   // --------------------------------------------------------------------
   fun cameras(): List<CameraInfo> =
      manager?.let { CameraCatalog(it).list() } ?: emptyList()

   // --------------------------------------------------------------------
   // Side effect: opens cameraId (null = default back camera) and starts
   // settling. preview is an optional UI surface, its buffer sized to
   // status.frameSize. Closes any open camera first. Returns false and
   // sets ERROR if it could not even start.
   // --------------------------------------------------------------------
   fun open(cameraId: String? = null, preview: Surface? = null): Boolean =
      slot.locked {
         slot.clear()
         val cm = manager ?: return@locked fail("No camera service")
         if (!hasPermission()) return@locked fail("Camera permission denied")
         val info = CameraChoice.pick(CameraCatalog(cm).list(), cameraId)
            ?: return@locked fail("No usable camera found")
         val rig = CameraRig.create(info)
            ?: return@locked fail("Camera offers no usable frame size")
         start(cm, rig, preview)
      }

   // --------------------------------------------------------------------
   // Side effect: stops any burst, closes the camera, frees threads.
   // --------------------------------------------------------------------
   fun close() = slot.clear()

   // --------------------------------------------------------------------
   // Side effect: sets where frames go (null stops delivery). Kept
   // across open() calls.
   // --------------------------------------------------------------------
   fun setSink(newSink: FrameSink?) = slot.locked {
      sink = newSink
      slot.current()?.grabber?.sink = newSink
   }

   // --------------------------------------------------------------------
   // Side effect: starts one torch burst. It stops by itself after
   // BURST_MS; onDone then runs on the thread that ended it. Only
   // allowed when READY; any other state reports CAMERA_REFUSED. The
   // state turns STROBING before the burst starts, so an early stop
   // from another thread always finds it and returns it to READY.
   // --------------------------------------------------------------------
   fun startStrobe(mode: StrobeMode, onDone: () -> Unit = {}): StrobeStart =
      slot.locked {
         val rig = slot.current()
         val strobe = rig?.strobe
         if (strobe == null || !rig.info.hasFlash) {
            return@locked StrobeStart.CAMERA_REFUSED
         }
         var result = StrobeStart.CAMERA_REFUSED
         slot.tryTransition(rig, CameraState.READY, CameraState.STROBING) {
            result = strobe.start(mode, rig.patternFps()) {
               slot.setStateIf(rig, CameraState.STROBING, CameraState.READY)
               onDone()
            }
            result == StrobeStart.STARTED
         }
         result
      }

   // --------------------------------------------------------------------
   // Side effect: ends a burst early. False when none was running.
   // Takes no session lock itself; the burst's end callback does.
   // --------------------------------------------------------------------
   fun stopStrobe(): Boolean = slot.current()?.strobe?.stop() ?: false

   // --------------------------------------------------------------------
   // Side effect: changes manual exposure (clamped to the sensor). False
   // when the camera has no manual control or is not running.
   // --------------------------------------------------------------------
   fun setManualExposure(exposureNs: Long, iso: Int): Boolean = slot.locked {
      val rig = slot.current() ?: return@locked false
      val loop = rig.loop ?: return@locked false
      val plan = ExposurePlanner.plan(rig.info, exposureNs, iso)
      if (!plan.manual) return@locked false
      val strobing = rig.strobe?.isRunning ?: false
      loop.apply(plan, strobing) &&
         slot.updateIf(rig) { it.copy(settings = plan) }
   }

   // --------------------------------------------------------------------
   // Colour JPEG (payload) of the newest torch-on (true), torch-off
   // (false) or any (null) frame, with its timestamp and torch tag, or
   // null when there is none yet. Encodes on the calling thread; call
   // it off the UI thread.
   // --------------------------------------------------------------------
   fun snapshotJpeg(torchOn: Boolean? = null): TaggedFrame<ByteArray>? =
      slot.current()?.grabber?.snapshotJpeg(torchOn)

   // --------------------------------------------------------------------
   // Measured fps and frame delivery counts.
   // --------------------------------------------------------------------
   fun frameStats(): FrameStats =
      slot.current()?.grabber?.stats() ?: FrameStats(0.0, 0L, 0L)

   // --------------------------------------------------------------------
   // Side effect: installs rig as OPENING and asks Camera2 to open it.
   // Caller holds the slot lock. False (and ERROR) if refused at once.
   // --------------------------------------------------------------------
   private fun start(
      cm: CameraManager,
      rig: CameraRig,
      preview: Surface?,
   ): Boolean {
      rig.grabber.sink = sink
      val settings = ExposurePlanner.plan(rig.info)
      slot.install(
         rig,
         CameraStatus(
            CameraState.OPENING, rig.info.id, rig.grabber.size, settings,
         ),
      )
      val outputs = listOfNotNull(rig.grabber.surface, preview)
      val events = SessionEvents(slot, rig, preview, settings)
      val opener = DeviceOpener(cm, rig.thread)
      val opened = rig.startOpen { opener.open(rig.info.id, outputs, events) }
      return opened || slot.fail(rig, "Camera ${rig.info.id} would not open")
   }

   // --------------------------------------------------------------------
   // Side effect: publishes ERROR with reason while nothing is open.
   // Always false.
   // --------------------------------------------------------------------
   private fun fail(reason: String): Boolean = slot.fail(null, reason)

   // --------------------------------------------------------------------
   // True when the CAMERA permission is granted.
   // --------------------------------------------------------------------
   private fun hasPermission(): Boolean =
      ContextCompat.checkSelfPermission(
         appContext, Manifest.permission.CAMERA,
      ) == PackageManager.PERMISSION_GRANTED
}
// ===== end CameraSession =====
