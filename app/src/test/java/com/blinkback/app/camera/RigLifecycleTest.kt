// =======================================================================
// RigLifecycleTest.kt
// When a rig closes its device and quits its camera thread: release
// before, during and after the open, refused opens, device errors, and
// that the thread is quit exactly once and never before the device is
// closed.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RigLifecycleTest {
   private val life = RigLifecycle()

   // --------------------------------------------------------------------
   // Released with no open ever started: quit at once, only once.
   // --------------------------------------------------------------------
   @Test
   fun releaseBeforeOpenQuitsOnce() {
      assertTrue(life.release())
      assertEquals(CloseStep.QUIT_THREAD, life.closeStep())
      assertEquals(CloseStep.WAIT, life.closeStep())
   }

   // --------------------------------------------------------------------
   // The leak case: open() then close() at once. The release lands
   // while the device is still opening, so the thread waits; the late
   // device is refused (closed by the opener), and only its onClosed
   // quits the thread.
   // --------------------------------------------------------------------
   @Test
   fun releaseWhileOpeningWaitsForDevice() {
      life.onOpenStarted()
      life.release()
      assertEquals(CloseStep.WAIT, life.closeStep())
      assertFalse(life.onDeviceOpened())
      assertTrue(life.onDeviceClosed())
      assertFalse(life.onDeviceClosed())
   }

   // --------------------------------------------------------------------
   // Released after the device opened but before the session was
   // configured: the stored device is closed, then the thread quits.
   // --------------------------------------------------------------------
   @Test
   fun releaseAfterOpenClosesDevice() {
      life.onOpenStarted()
      assertTrue(life.onDeviceOpened())
      life.release()
      assertEquals(CloseStep.CLOSE_DEVICE, life.closeStep())
      assertTrue(life.onDeviceClosed())
   }

   // --------------------------------------------------------------------
   // An open refused at once leaves nothing pending: quit on release.
   // --------------------------------------------------------------------
   @Test
   fun refusedOpenQuitsOnRelease() {
      life.onOpenStarted()
      life.onOpenRefused()
      life.release()
      assertEquals(CloseStep.QUIT_THREAD, life.closeStep())
   }

   // --------------------------------------------------------------------
   // A device that errored and closed before release: no quit then
   // (still in use), but release quits at once afterwards.
   // --------------------------------------------------------------------
   @Test
   fun deviceClosedBeforeReleaseQuitsOnRelease() {
      life.onOpenStarted()
      life.onDeviceOpened()
      assertFalse(life.onDeviceClosed())
      life.release()
      assertEquals(CloseStep.QUIT_THREAD, life.closeStep())
   }

   // --------------------------------------------------------------------
   // An open that fails with an error while released still quits once
   // its onClosed arrives.
   // --------------------------------------------------------------------
   @Test
   fun openErrorWhileReleasedQuitsOnClose() {
      life.onOpenStarted()
      life.release()
      assertEquals(CloseStep.WAIT, life.closeStep())
      assertTrue(life.onDeviceClosed())
      assertEquals(CloseStep.WAIT, life.closeStep())
   }

   // --------------------------------------------------------------------
   // A second release is refused so the close work runs once.
   // --------------------------------------------------------------------
   @Test
   fun secondReleaseIsRefused() {
      assertFalse(life.isReleased)
      assertTrue(life.release())
      assertFalse(life.release())
      assertTrue(life.isReleased)
   }
}
// ===== end RigLifecycleTest =====
