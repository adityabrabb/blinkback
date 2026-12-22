// =======================================================================
// RotationSource.kt
// Android wrapper: listens to a rotation-vector sensor and feeds the
// camera direction into a CoverageTracker. It prefers the game rotation
// vector (gyro + accelerometer, no compass): one turn only needs
// directions relative to its start, and steel beds, geysers and wiring
// bend the compass enough to fake jumps and "too fast" buzzes. Phones
// without it fall back to TYPE_ROTATION_VECTOR. All maths lives in
// CameraHeading and the tracker; this file only moves numbers.
// Samples arrive on a private HandlerThread, not the main thread, so
// 50 Hz tracker work never competes with drawing the sweep screen.
// =======================================================================
package com.blinkback.app.sweep

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import com.blinkback.app.sweep.SweepConstants.ROTATION_MATRIX_SIZE
import com.blinkback.app.sweep.SweepConstants.ROTATION_PERIOD_US
import com.blinkback.app.sweep.SweepConstants.ROTATION_THREAD_NAME

// -----------------------------------------------------------------------
// Feeds the tracker while started.
//   history    keeps each rotation for the step-aside test
//   onUpdate   called on this source's own background thread after
//              every sample; keep it quick, and post anything that
//              touches views or Compose state to the main thread
// -----------------------------------------------------------------------
class RotationSource(
   context: Context,
   private val tracker: CoverageTracker,
   private val history: RotationHistory,
   private val onUpdate: (CoverageUpdate) -> Unit,
) : SensorEventListener {
   private val manager =
      context.applicationContext.getSystemService(SensorManager::class.java)
   private val sensor: Sensor? = manager?.let { pickSensor(it) }
   private var thread: HandlerThread? = null

   // --------------------------------------------------------------------
   // False on phones without a rotation-vector sensor; the caller then
   // sends PlanEvent.NO_SENSOR so viewpoints read "not checked".
   // --------------------------------------------------------------------
   fun isAvailable(): Boolean = sensor != null

   // --------------------------------------------------------------------
   // Side effect: starts the callback thread and registers the sensor
   // listener on it. Returns false when the sensor is missing or Android
   // refused the registration; the thread is then stopped again.
   // --------------------------------------------------------------------
   @Synchronized
   fun start(): Boolean {
      if (thread != null) return true
      val m = manager ?: return false
      val s = sensor ?: return false
      val t = HandlerThread(ROTATION_THREAD_NAME).apply { start() }
      val handler = Handler(t.looper)
      val ok = m.registerListener(this, s, ROTATION_PERIOD_US, handler)
      if (ok) thread = t else t.quitSafely()
      return ok
   }

   // --------------------------------------------------------------------
   // Side effect: unregisters the listener and ends the callback
   // thread. Safe to call twice.
   // --------------------------------------------------------------------
   @Synchronized
   fun stop() {
      val t = thread ?: return
      manager?.unregisterListener(this)
      t.quitSafely()
      thread = null
   }

   // --------------------------------------------------------------------
   // Side effect: converts one sensor event and feeds the tracker. Some
   // older Samsung builds throw on longer rotation vectors; such events
   // are dropped rather than crashing the sweep. The matrix is per call,
   // so an event still queued on a stopped thread cannot race a new one.
   // --------------------------------------------------------------------
   override fun onSensorChanged(event: SensorEvent) {
      if (event.sensor.type != sensor?.type) return
      val matrix = FloatArray(ROTATION_MATRIX_SIZE)
      try {
         SensorManager.getRotationMatrixFromVector(matrix, event.values)
      } catch (e: IllegalArgumentException) {
         return
      }
      history.add(event.timestamp, matrix)
      val sample = CameraHeading.fromMatrix(matrix, event.timestamp) ?: return
      onUpdate(tracker.add(sample))
   }

   // --------------------------------------------------------------------
   // Accuracy changes need no action: coverage bins are 15 degrees wide,
   // far coarser than the compass error that matters here.
   // --------------------------------------------------------------------
   override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

   // --------------------------------------------------------------------
   // The compass-free game rotation vector when present, else the
   // standard one; null when the phone has neither.
   // --------------------------------------------------------------------
   private fun pickSensor(m: SensorManager): Sensor? =
      m.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
         ?: m.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
}
// ===== end RotationSource =====
