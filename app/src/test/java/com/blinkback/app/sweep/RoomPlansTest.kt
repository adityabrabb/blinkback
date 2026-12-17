// =======================================================================
// RoomPlansTest.kt
// Every room plan starts where you would be filmed: viewpoints first,
// then hiding spots, no repeats, and a reason for each.
// =======================================================================
package com.blinkback.app.sweep

import com.blinkback.app.core.RoomKind
import com.blinkback.app.core.SpotRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomPlansTest {

   // --------------------------------------------------------------------
   // Viewpoints all come before the first hiding spot, in every room.
   // --------------------------------------------------------------------
   @Test
   fun viewpointsFirst() {
      for (room in RoomKind.entries) {
         val roles = RoomPlans.forRoom(room).map { it.spot.role }
         val firstHiding = roles.indexOf(SpotRole.HIDING)
         assertTrue("$room has a viewpoint", roles[0] == SpotRole.VIEWPOINT)
         assertTrue("$room has a hiding spot", firstHiding > 0)
         assertTrue(
            "$room viewpoints first",
            roles.drop(firstHiding).all { it == SpotRole.HIDING },
         )
      }
   }

   // --------------------------------------------------------------------
   // No spot twice, and every spot says why it is in the plan.
   // --------------------------------------------------------------------
   @Test
   fun uniqueSpotsWithReasons() {
      for (room in RoomKind.entries) {
         val plan = RoomPlans.forRoom(room)
         assertEquals(plan.size, plan.map { it.spot }.toSet().size)
         assertTrue(plan.all { it.why.isNotBlank() })
      }
   }

   // --------------------------------------------------------------------
   // Viewpoint and hiding instructions ask for the right action.
   // --------------------------------------------------------------------
   @Test
   fun instructionsMatchRole() {
      for (p in RoomPlans.forRoom(RoomKind.HOTEL_ROOM)) {
         val text = SpotInstructions.forSpot(p.spot)
         val expected =
            if (p.spot.role == SpotRole.VIEWPOINT) "slow circle" else "0.5"
         assertTrue(text, text.contains(expected))
      }
   }
}
// ===== end RoomPlansTest =====
