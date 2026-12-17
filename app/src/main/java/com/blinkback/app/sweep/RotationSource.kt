// =======================================================================
// RotationSource.kt
// Android wrapper: listens to a rotation-vector sensor and feeds the
// camera direction into a CoverageTracker. It prefers the game rotation
// vector (gyro + accelerometer, no compass): one turn only needs
// directions relative to its start, and steel beds, geysers and wiring
// bend the compass enough to fake jumps and "too fast" buzzes. Phones
// without it fall back to TYPE_ROTATION_VECTOR. All maths lives in
// CameraHeading and the tracker; this file only moves numbers.
// =======================================================================
package com.blinkback.app.sweep

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.blinkback.app.sweep.SweepConstants.ROTATION_MATRIX_SIZE
import com.blinkback.app.sweep.SweepConstants.ROTATION_PERIOD_US

// -----------------------------------------------------------------------
// Feeds the tracker while started.
//   onUpdate   called on the sensor thread after every sample; keep it
//              quick (post to the UI, buzz on startedTooFast)
// -----------------------------------------------------------------------
class RotationSource(
   context: Context,
   private val tracker: CoverageTracker,
   private val onUpdate: (CoverageUpdate) -> Unit,
) : SensorEventListener {
   private val manager =
      context.applicationContext.getSystemService(SensorManager::class.java)
   private val sensor: Sensor? = manager?.let { pickSensor(it) }
   private val matrix = FloatArray(ROTATION_MATRIX_SIZE)
   private var running = false

   // --------------------------------------------------------------------
   // False on phones without a rotation-vector sensor; the caller then
   // has to say that coverage was not measured.
   // --------------------------------------------------------------------
   fun isAvailable(): Boolean = sensor != null

   // --------------------------------------------------------------------
   // Side effect: registers the sensor listener. Returns false when the
   // sensor is missing or Android refused the registration.
   // --------------------------------------------------------------------
   @Synchronized
   fun start(): Boolean {
      if (running) return true
      val m = manager ?: return false
      val s = sensor ?: return false
      running = m.registerListener(this, s, ROTATION_PERIOD_US)
      return running
   }

   // --------------------------------------------------------------------
   // Side effect: unregisters the listener. Safe to call twice.
   // --------------------------------------------------------------------
   @Synchronized
   fun stop() {
      if (!running) return
      manager?.unregisterListener(this)
      running = false
   }

   // --------------------------------------------------------------------
   // Side effect: converts one sensor event and feeds the tracker. Some
   // older Samsung builds throw on longer rotation vectors; such events
   // are dropped rather than crashing the sweep.
   // --------------------------------------------------------------------
   override fun onSensorChanged(event: SensorEvent) {
      if (event.sensor.type != sensor?.type) return
      try {
         SensorManager.getRotationMatrixFromVector(matrix, event.values)
      } catch (e: IllegalArgumentException) {
         return
      }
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
