// =======================================================================
// PowerParsingTest.kt
// Battery percent, temperature and thermal level from raw Android
// values, including missing extras and sensor nonsense.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.telemetry.TelemetryConstants.MISSING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerParsingTest {

   // --------------------------------------------------------------------
   // Level out of scale, rounded, clamped to 0..100.
   // --------------------------------------------------------------------
   @Test
   fun batteryPercent() {
      assertEquals(50, PowerParsing.batteryPercent(50, 100))
      assertEquals(50, PowerParsing.batteryPercent(128, 255))
      assertEquals(100, PowerParsing.batteryPercent(120, 100))
      assertEquals(0, PowerParsing.batteryPercent(0, 100))
   }

   // --------------------------------------------------------------------
   // Missing or impossible values give null, never a fake number.
   // --------------------------------------------------------------------
   @Test
   fun batteryPercentInvalid() {
      assertNull(PowerParsing.batteryPercent(MISSING, 100))
      assertNull(PowerParsing.batteryPercent(50, MISSING))
      assertNull(PowerParsing.batteryPercent(50, 0))
      assertNull(PowerParsing.batteryPercent(-1, 100))
   }

   // --------------------------------------------------------------------
   // Tenths of a degree; out-of-range readings are faults.
   // --------------------------------------------------------------------
   @Test
   fun temperature() {
      assertEquals(31.5f, PowerParsing.temperatureC(315)!!, 1e-4f)
      assertEquals(-5f, PowerParsing.temperatureC(-50)!!, 1e-4f)
      assertNull(PowerParsing.temperatureC(MISSING))
      assertNull(PowerParsing.temperatureC(2000))
      assertNull(PowerParsing.temperatureC(-500))
   }

   // --------------------------------------------------------------------
   // PowerManager codes map to levels; anything else is UNKNOWN.
   // --------------------------------------------------------------------
   @Test
   fun thermalCodes() {
      assertEquals(ThermalLevel.NONE, ThermalLevel.fromCode(0))
      assertEquals(ThermalLevel.SEVERE, ThermalLevel.fromCode(3))
      assertEquals(ThermalLevel.SHUTDOWN, ThermalLevel.fromCode(6))
      assertEquals(ThermalLevel.UNKNOWN, ThermalLevel.fromCode(-1))
      assertEquals(ThermalLevel.UNKNOWN, ThermalLevel.fromCode(42))
   }

   // --------------------------------------------------------------------
   // Too hot from SEVERE up; UNKNOWN is not treated as hot.
   // --------------------------------------------------------------------
   @Test
   fun tooHot() {
      fun snap(level: ThermalLevel) =
         PerfSnapshot(0L, 30.0, PowerReading(80, 35f, level))
      assertFalse(snap(ThermalLevel.MODERATE).tooHot())
      assertTrue(snap(ThermalLevel.SEVERE).tooHot())
      assertTrue(snap(ThermalLevel.SHUTDOWN).tooHot())
      assertFalse(snap(ThermalLevel.UNKNOWN).tooHot())
   }
}
// ===== end PowerParsingTest =====
