// =======================================================================
// PerfSnapshot.kt
// What the phone's body is doing during a sweep: frame rate, battery
// and heat. The final round logs these per sweep, and heat matters to
// detection: several phones cut the torch when hot, and a sweep must
// then mark spots as not checked instead of clear.
// =======================================================================
package com.blinkback.app.telemetry

// -----------------------------------------------------------------------
// Android's thermal status ladder (PowerManager.THERMAL_STATUS_*),
// mirrored here so pure code can use it.
//   code   the PowerManager constant value
// -----------------------------------------------------------------------
enum class ThermalLevel(val code: Int) {
   NONE(0),
   LIGHT(1),
   MODERATE(2),
   SEVERE(3),
   CRITICAL(4),
   EMERGENCY(5),
   SHUTDOWN(6),
   UNKNOWN(-1);

   companion object {
      // -----------------------------------------------------------------
      // The level for a PowerManager code; UNKNOWN for anything else.
      // -----------------------------------------------------------------
      fun fromCode(code: Int): ThermalLevel =
         entries.firstOrNull { it.code == code && it != UNKNOWN } ?: UNKNOWN
   }
}

// -----------------------------------------------------------------------
// Battery and heat at one moment. Null means the phone did not say.
//   batteryPct   0..100
//   tempC        battery temperature, degrees Celsius
//   thermal      the system's thermal status
// -----------------------------------------------------------------------
data class PowerReading(
   val batteryPct: Int?,
   val tempC: Float?,
   val thermal: ThermalLevel,
)

// -----------------------------------------------------------------------
// One full performance reading.
//   atMs    phone clock time of the reading
//   fps     camera frames per second actually delivered
// -----------------------------------------------------------------------
data class PerfSnapshot(
   val atMs: Long,
   val fps: Double,
   val power: PowerReading,
) {
   // --------------------------------------------------------------------
   // True at SEVERE or worse, where phones start throttling and may cut
   // the torch; the sweep should warn and stop trusting "clear".
   // --------------------------------------------------------------------
   fun tooHot(): Boolean {
      val level = power.thermal
      return level != ThermalLevel.UNKNOWN && level >= ThermalLevel.SEVERE
   }
}
// ===== end PerfSnapshot =====
