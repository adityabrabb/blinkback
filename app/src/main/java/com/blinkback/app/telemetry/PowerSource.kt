// =======================================================================
// PowerSource.kt
// The seam between PerfMeter and the phone's battery and heat readings,
// so the meter stays pure and tests can feed it made-up readings.
// =======================================================================
package com.blinkback.app.telemetry

// -----------------------------------------------------------------------
// Where a PerfMeter gets battery and heat. read() must not throw;
// values the phone does not give come back as null or UNKNOWN.
// -----------------------------------------------------------------------
fun interface PowerSource {
   fun read(): PowerReading
}
// ===== end PowerSource =====
