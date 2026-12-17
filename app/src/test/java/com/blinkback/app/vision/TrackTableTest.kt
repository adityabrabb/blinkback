// =======================================================================
// TrackTableTest.kt
// Tracks follow the scene motion they are given, and a full table
// makes room for a new lens instead of starving it.
// =======================================================================
package com.blinkback.app.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

// -----------------------------------------------------------------------
// Association, motion and capacity rules.
// -----------------------------------------------------------------------
class TrackTableTest {
   // --------------------------------------------------------------------
   // A glint at (x, y); lens-shaped unless said otherwise.
   // --------------------------------------------------------------------
   private fun glint(x: Float, y: Float, point: Boolean = true) =
      PlacedGlint(x, y, 1.5f, point)

   // --------------------------------------------------------------------
   // 40 motion-edge blobs scattered over a 640x480 frame.
   // --------------------------------------------------------------------
   private fun junk(rng: Random): List<PlacedGlint> = List(40) {
      glint(rng.nextFloat() * 640f, rng.nextFloat() * 480f, point = false)
   }

   @Test
   fun floodOfJunkDoesNotLockTheLensOut() {
      val table = TrackTable()
      val rng = Random(1)
      repeat(3) { table.update(junk(rng)) }
      repeat(5) { table.update(listOf(glint(300f, 200f)) + junk(rng)) }
      val lenses = table.candidates().filter { it.pointLike }
      assertEquals(1, lenses.size)
      assertEquals(300f, lenses[0].x, 0.5f)
      assertEquals(5, lenses[0].blinkPairs)
   }

   @Test
   fun tracksSeenInThisPairAreNeverEvicted() {
      val table = TrackTable()
      val max = VisionConstants.TRACK_MAX_COUNT
      val steady = List(max) { glint(20f * it, 10f) }
      val extra = List(10) { glint(20f * it, 300f) }
      repeat(4) { table.update(steady + extra) }
      val found = table.candidates()
      assertEquals(max, found.size)
      assertTrue(found.all { it.y == 10f })
   }

   @Test
   fun tracksMoveWithTheSceneBeforeMatching() {
      val table = TrackTable()
      val step = 20f
      for (k in 0 until 4) {
         table.update(listOf(glint(100f + step * k, 50f)), Shift(step, 0f))
      }
      val found = table.candidates()
      assertEquals(1, found.size)
      assertEquals(160f, found[0].x, 0.5f)
      assertEquals(4, found[0].blinkPairs)
   }

   @Test
   fun withoutMotionAFastMoverStartsNewTracks() {
      val table = TrackTable()
      for (k in 0 until 4) table.update(listOf(glint(100f + 20f * k, 50f)))
      assertTrue(table.candidates().isEmpty())
   }

   @Test
   fun badMotionIsIgnored() {
      val table = TrackTable()
      val nan = Shift(Float.NaN, Float.POSITIVE_INFINITY)
      repeat(3) { table.update(listOf(glint(40f, 40f)), nan) }
      assertEquals(40f, table.candidates().single().x, 0.01f)
   }
}
// ===== end TrackTableTest =====
