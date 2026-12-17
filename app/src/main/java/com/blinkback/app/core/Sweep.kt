// =======================================================================
// Sweep.kt
// The guided sweep: a hidden camera has to face where you would be
// filmed, so BlinkBack starts from those places, then checks the likely
// hiding spots up close.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
// The kind of room being checked; it decides the spot list.
// -----------------------------------------------------------------------
enum class RoomKind { HOTEL_ROOM, PG_OR_HOSTEL, WASHROOM, TRIAL_ROOM }

// -----------------------------------------------------------------------
// A place in the room the sweep visits.
//   VIEWPOINT spots: stand there and turn one slow circle
//   HIDING spots: check up close at 0.5 to 1.5 m
// -----------------------------------------------------------------------
enum class SpotRole { VIEWPOINT, HIDING }

enum class Spot(val role: SpotRole, val label: String) {
   BED(SpotRole.VIEWPOINT, "Bed"),
   SHOWER(SpotRole.VIEWPOINT, "Shower"),
   TOILET(SpotRole.VIEWPOINT, "Toilet"),
   MIRROR(SpotRole.VIEWPOINT, "Mirror"),
   CHANGING_SPOT(SpotRole.VIEWPOINT, "Where you change"),
   SOCKETS(SpotRole.HIDING, "Sockets and switch boards"),
   CHARGERS(SpotRole.HIDING, "Chargers and adapters"),
   SMOKE_DETECTOR(SpotRole.HIDING, "Smoke detector"),
   CLOCK_OR_DECOR(SpotRole.HIDING, "Clocks, frames, decor"),
   GEYSER_OR_VENT(SpotRole.HIDING, "Geyser, vents, bins"),
}

// -----------------------------------------------------------------------
// What happened at one step of the sweep (logged as an agent step).
// -----------------------------------------------------------------------
enum class StepOutcome { PENDING, CLEAR, LENS_LIKE, FOUND, SKIPPED }

// -----------------------------------------------------------------------
//   index         order in the sweep, from 0
//   spot          the place
//   instruction   what the guide told the user, in plain words
//   coverage      0..1 share of the turn or close check completed
//   outcome       result once the step ends
//   note          why skipped, or what was found
// -----------------------------------------------------------------------
data class SweepStep(
   val index: Int,
   val spot: Spot,
   val instruction: String,
   val coverage: Float,
   val outcome: StepOutcome,
   val note: String,
)
// ===== end Sweep =====
