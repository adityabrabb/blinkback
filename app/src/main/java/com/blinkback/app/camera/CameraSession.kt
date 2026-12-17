// =======================================================================
// CameraSession.kt
// The camera module's front door for the sweep controller and the UI:
// open a camera with locked exposure, stream LumaFrames to a FrameSink,
// run short torch strobe bursts, and save a colour JPEG for evidence.
// State is published as a StateFlow; errors become ERROR, never a crash.
// =======================================================================
package com.blinkback.app.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.view.Surface
import androidx.core.content.ContextCompat
import com.blinkback.app.core.FrameSink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CameraSession(context: Context) {
   private val appContext = context.applicationContext
   private val manager: CameraManager? =
      appContext.getSystemService(CameraManager::class.java)
   private val mutableStatus =
      MutableStateFlow(CameraStatus(CameraState.CLOSED))

   @Volatile
   private var rig: CameraRig? = null

   @Volatile
   private var sink: FrameSink? = null

   // Current state; collect it to follow open, lock, strobe and errors.
   val status: StateFlow<CameraStatus> = mutableStatus.asStateFlow()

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
   fun open(cameraId: String? = null, preview: Surface? = null): Boolean {
      close()
      val cm = manager ?: return fail("No camera service on this phone")
      if (!hasPermission()) return fail("Camera permission not granted")
      val info = CameraChoice.pick(CameraCatalog(cm).list(), cameraId)
         ?: return fail("No usable camera found")
      val newRig = CameraRig.create(info)
         ?: return fail("Camera offers no usable frame size")
      newRig.grabber.sink = sink
      rig = newRig
      val settings = ExposurePlanner.plan(info)
      mutableStatus.value = CameraStatus(
         CameraState.OPENING, info.id, newRig.grabber.size, settings,
      )
      val outputs = listOfNotNull(newRig.grabber.surface, preview)
      val listener = listenerFor(newRig, preview, settings)
      val opener = DeviceOpener(cm, newRig.thread)
      return opener.open(info.id, outputs, listener) ||
         fail("Camera ${info.id} could not be opened")
   }

   // --------------------------------------------------------------------
   // Side effect: stops any burst, closes the camera, frees threads.
   // --------------------------------------------------------------------
   fun close() {
      val old = rig ?: return
      rig = null
      mutableStatus.value = CameraStatus(CameraState.CLOSED)
      old.release()
   }

   // --------------------------------------------------------------------
   // Side effect: sets where frames go (null stops delivery). Kept
   // across open() calls.
   // --------------------------------------------------------------------
   fun setSink(newSink: FrameSink?) {
      sink = newSink
      rig?.grabber?.sink = newSink
   }

   // --------------------------------------------------------------------
   // Side effect: starts one torch burst. It stops by itself after
   // BURST_MS; onDone then runs on the camera thread. Only allowed
   // when READY; any other state reports CAMERA_REFUSED.
   // --------------------------------------------------------------------
   fun startStrobe(mode: StrobeMode, onDone: () -> Unit = {}): StrobeStart {
      val current = rig
      val strobe = current?.strobe
      if (strobe == null || status.value.state != CameraState.READY) {
         return StrobeStart.CAMERA_REFUSED
      }
      if (!current.info.hasFlash) return StrobeStart.CAMERA_REFUSED
      val result = strobe.start(mode, current.patternFps()) {
         setStateIf(current, CameraState.STROBING, CameraState.READY)
         onDone()
      }
      if (result == StrobeStart.STARTED) {
         setStateIf(current, CameraState.READY, CameraState.STROBING)
      }
      return result
   }

   // --------------------------------------------------------------------
   // Side effect: ends a burst early. False when none was running.
   // --------------------------------------------------------------------
   fun stopStrobe(): Boolean = rig?.strobe?.stop() ?: false

   // --------------------------------------------------------------------
   // Side effect: changes manual exposure (clamped to the sensor). False
   // when the camera has no manual control or is not running.
   // --------------------------------------------------------------------
   fun setManualExposure(exposureNs: Long, iso: Int): Boolean {
      val current = rig ?: return false
      val loop = current.loop ?: return false
      val plan = ExposurePlanner.plan(current.info, exposureNs, iso)
      if (!plan.manual) return false
      val strobing = current.strobe?.isRunning ?: false
      if (!loop.apply(plan, strobing)) return false
      mutableStatus.update { it.copy(settings = plan) }
      return true
   }

   // --------------------------------------------------------------------
   // Colour JPEG of the latest frame, or null when none yet. Encodes on
   // the calling thread; call it off the UI thread.
   // --------------------------------------------------------------------
   fun snapshotJpeg(): ByteArray? = rig?.grabber?.snapshotJpeg()

   // --------------------------------------------------------------------
   // Measured fps and frame delivery counts.
   // --------------------------------------------------------------------
   fun frameStats(): FrameStats =
      rig?.grabber?.stats() ?: FrameStats(0.0, 0L, 0L)

   // --------------------------------------------------------------------
   // Device events for one rig. Events from a rig that was replaced or
   // closed are ignored, so a late callback cannot revive old state.
   // --------------------------------------------------------------------
   private fun listenerFor(
      owner: CameraRig,
      preview: Surface?,
      settings: ExposureSettings,
   ) = object : DeviceListener {
      override fun onReady(
         device: CameraDevice,
         session: CameraCaptureSession,
      ) {
         val started = owner.attach(device, session, preview, settings) {
            timedOut ->
            setStateIf(owner, CameraState.SETTLING, CameraState.READY) {
               it.copy(settleTimedOut = timedOut)
            }
         }
         if (started) {
            setStateIf(owner, CameraState.OPENING, CameraState.SETTLING)
         } else if (rig === owner) {
            fail("Camera stream did not start")
         }
      }

      override fun onFailed(reason: String) {
         if (rig === owner) fail(reason)
      }
   }

   // --------------------------------------------------------------------
   // Side effect: moves owner's state from -> to (applying more to the
   // new status), only if owner is still the open rig and the state is
   // still from, so a late callback cannot revive an old state.
   // --------------------------------------------------------------------
   private fun setStateIf(
      owner: CameraRig,
      from: CameraState,
      to: CameraState,
      more: (CameraStatus) -> CameraStatus = { it },
   ) {
      if (rig !== owner) return
      mutableStatus.update {
         if (it.state == from) more(it.copy(state = to)) else it
      }
   }

   // --------------------------------------------------------------------
   // Side effect: frees any rig and publishes ERROR. Always false, so
   // callers can `return fail(...)`.
   // --------------------------------------------------------------------
   private fun fail(reason: String): Boolean {
      val old = rig
      rig = null
      old?.release()
      mutableStatus.value = CameraStatus(CameraState.ERROR, message = reason)
      return false
   }

   // --------------------------------------------------------------------
   // True when the CAMERA permission is granted.
   // --------------------------------------------------------------------
   private fun hasPermission(): Boolean =
      ContextCompat.checkSelfPermission(
         appContext, Manifest.permission.CAMERA,
      ) == PackageManager.PERMISSION_GRANTED
}
// ===== end CameraSession =====
