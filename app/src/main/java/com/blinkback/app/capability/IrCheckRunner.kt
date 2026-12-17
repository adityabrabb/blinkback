// =======================================================================
// IrCheckRunner.kt
// Runs the TV-remote test on each candidate camera in turn (usually
// back, then front, since phones filter IR differently per camera) and
// picks the one that sees the remote best. Recording frames is the
// caller's job, through IrFrameSource, so this stays testable.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.core.LumaFrame
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// -----------------------------------------------------------------------
// Records the remote test on one camera: opens it with the torch off,
// collects about 3 s of frames while the user presses the remote, and
// closes it. May throw; the runner treats a throw as "camera failed".
// -----------------------------------------------------------------------
fun interface IrFrameSource {
   suspend fun record(cameraId: String): List<LumaFrame>
}

// -----------------------------------------------------------------------
// Drives the test across cameras. Holds no state between runs.
//   source       records each camera's frames
//   dispatcher   where the pixel scan runs; off the main thread by
//                default, since it reads every pixel of ~90 frames
// -----------------------------------------------------------------------
class IrCheckRunner(
   private val source: IrFrameSource,
   private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {

   // --------------------------------------------------------------------
   // Tests each distinct, non-blank camera id in order and returns the
   // best one, or a capability whose skipReport says why IR is off.
   // Safe to call from the main thread: analysis runs on dispatcher.
   // Side effect: calls the frame source, which opens cameras.
   // --------------------------------------------------------------------
   suspend fun run(cameraIds: List<String>): IrCapability {
      val sightings = LinkedHashMap<String, IrSighting>()
      val failed = mutableListOf<String>()
      for (id in cameraIds.filter { it.isNotBlank() }.distinct()) {
         val frames = recordOrNull(id)
         if (frames == null) failed += id
         else sightings[id] = withContext(dispatcher) {
            IrCheck.analyze(frames)
         }
      }
      return IrCapability.choose(sightings, failed)
   }

   // --------------------------------------------------------------------
   // The camera's frames, or null when recording threw, so one broken
   // camera does not stop the other from being tried. Cancellation is
   // passed on so leaving the screen still stops the test.
   // --------------------------------------------------------------------
   private suspend fun recordOrNull(id: String): List<LumaFrame>? =
      try {
         source.record(id)
      } catch (e: CancellationException) {
         throw e
      } catch (e: Exception) {
         null
      }
}
// ===== end IrCheckRunner =====
