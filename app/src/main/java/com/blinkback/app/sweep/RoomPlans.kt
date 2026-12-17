// =======================================================================
// RoomPlans.kt
// The spot order for each kind of room. A hidden lens only shines back
// toward where it points (about 10 degrees around its axis), and a
// camera that films you has to point where you stand. So each plan
// starts at the places you would be seen from, then checks the likely
// hiding spots up close.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.RoomKind
import com.blinkback.app.core.Spot

// -----------------------------------------------------------------------
// One spot in a plan, with why it is there (said in the agent log).
// -----------------------------------------------------------------------
data class PlannedSpot(val spot: Spot, val why: String)

// -----------------------------------------------------------------------
// Fixed, reviewed plans. Viewpoints always come before hiding spots.
// -----------------------------------------------------------------------
object RoomPlans {

   // --------------------------------------------------------------------
   // The ordered plan for a room. Never empty.
   // --------------------------------------------------------------------
   fun forRoom(room: RoomKind): List<PlannedSpot> = when (room) {
      RoomKind.HOTEL_ROOM -> HOTEL
      RoomKind.PG_OR_HOSTEL -> PG
      RoomKind.WASHROOM -> WASHROOM
      RoomKind.TRIAL_ROOM -> TRIAL
   }

   // ----- Hotel: bed and bathroom first, then the usual plants.
   private val HOTEL = listOf(
      PlannedSpot(Spot.BED, "you sleep and change there"),
      PlannedSpot(Spot.SHOWER, "you undress there"),
      PlannedSpot(Spot.TOILET, "a camera there films you up close"),
      PlannedSpot(Spot.MIRROR, "you dress in front of it"),
      PlannedSpot(Spot.SMOKE_DETECTOR, "it looks down on the whole bed"),
      PlannedSpot(Spot.SOCKETS, "a socket camera runs on mains power"),
      PlannedSpot(Spot.CHARGERS, "a charger camera never needs a battery"),
      PlannedSpot(Spot.CLOCK_OR_DECOR, "clocks and frames face the bed"),
      PlannedSpot(Spot.GEYSER_OR_VENT, "vents and geysers face the shower"),
   )

   // ----- PG or hostel room: shared spaces, so chargers matter.
   private val PG = listOf(
      PlannedSpot(Spot.BED, "you sleep and change there"),
      PlannedSpot(Spot.CHANGING_SPOT, "you undress there"),
      PlannedSpot(Spot.MIRROR, "you dress in front of it"),
      PlannedSpot(Spot.SOCKETS, "a socket camera runs on mains power"),
      PlannedSpot(Spot.CHARGERS, "a shared charger is easy to plant"),
      PlannedSpot(Spot.CLOCK_OR_DECOR, "clocks and frames face the bed"),
      PlannedSpot(Spot.SMOKE_DETECTOR, "it looks down on the whole room"),
   )

   // ----- Washroom: shower and toilet, then vents above them.
   private val WASHROOM = listOf(
      PlannedSpot(Spot.SHOWER, "you undress there"),
      PlannedSpot(Spot.TOILET, "a camera there films you up close"),
      PlannedSpot(Spot.MIRROR, "it faces the shower"),
      PlannedSpot(Spot.GEYSER_OR_VENT, "vents and geysers face the shower"),
      PlannedSpot(Spot.SOCKETS, "a socket camera runs on mains power"),
      PlannedSpot(Spot.CLOCK_OR_DECOR, "hooks and bins face the toilet"),
   )

   // ----- Trial room: one changing spot, then hooks and vents.
   private val TRIAL = listOf(
      PlannedSpot(Spot.CHANGING_SPOT, "you undress there"),
      PlannedSpot(Spot.MIRROR, "you face it while you change"),
      PlannedSpot(Spot.CLOCK_OR_DECOR, "hooks and frames face the bench"),
      PlannedSpot(Spot.GEYSER_OR_VENT, "ceiling vents look into the cubicle"),
      PlannedSpot(Spot.SOCKETS, "a socket camera runs on mains power"),
   )
}
// ===== end RoomPlans =====
