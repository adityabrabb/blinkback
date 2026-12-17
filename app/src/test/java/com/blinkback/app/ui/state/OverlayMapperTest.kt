// =======================================================================
// OverlayMapperTest.kt
// Frame pixels to preview 0..1: rotation, mirroring, dropping off-frame
// points, filtering, preview shape and bad frame sizes.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayMapperTest {

   private val eps = 1e-5f

   // --------------------------------------------------------------------
   // A lock result at frame pixel (x, y) with the given level.
   // --------------------------------------------------------------------
   private fun result(id: Int, x: Float, y: Float, level: LockLevel) =
      LockResult(
         Candidate(id, x, y, 3f, 0.9f, 6, true),
         level, emptySet(), emptySet(), emptySet(), "",
      )

   // --------------------------------------------------------------------
   // No rotation: pixel position divided by frame size.
   // --------------------------------------------------------------------
   @Test
   fun unrotatedIsNormalised() {
      val out = OverlayMapper.map(
         listOf(result(1, 160f, 60f, LockLevel.LOCKED)), 640, 480, 0, false,
      )
      assertEquals(0.25f, out.single().x, eps)
      assertEquals(0.125f, out.single().y, eps)
   }

   // --------------------------------------------------------------------
   // The four quarter turns move the sensor's top-left corner clockwise
   // round the screen.
   // --------------------------------------------------------------------
   @Test
   fun rotationMovesTopLeftClockwise() {
      assertEquals(Pair(0f, 0f), OverlayMapper.rotate(0f, 0f, 0))
      assertEquals(Pair(1f, 0f), OverlayMapper.rotate(0f, 0f, 90))
      assertEquals(Pair(1f, 1f), OverlayMapper.rotate(0f, 0f, 180))
      assertEquals(Pair(0f, 1f), OverlayMapper.rotate(0f, 0f, 270))
   }

   // --------------------------------------------------------------------
   // Odd angles wrap and snap to the nearest quarter turn.
   // --------------------------------------------------------------------
   @Test
   fun anglesWrapAndSnap() {
      assertEquals(1, OverlayMapper.quarterTurns(-270))
      assertEquals(0, OverlayMapper.quarterTurns(720))
      assertEquals(1, OverlayMapper.quarterTurns(80))
      assertEquals(0, OverlayMapper.quarterTurns(350))
      assertEquals(3, OverlayMapper.quarterTurns(-90))
   }

   // --------------------------------------------------------------------
   // Mirroring flips across. NaN, infinite and off-frame points are
   // dropped, not pinned to an edge; a point within the 1 px edge
   // tolerance is kept and clamped onto the edge.
   // --------------------------------------------------------------------
   @Test
   fun mirrorAndDropOffFrame() {
      val out = OverlayMapper.map(
         listOf(
            result(1, 160f, 240f, LockLevel.LOCKED),
            result(2, 9999f, 10f, LockLevel.CONFIRMED),
            result(3, 10f, Float.NaN, LockLevel.LOCKED),
            result(4, -5f, 10f, LockLevel.LOCKED),
            result(5, Float.POSITIVE_INFINITY, 10f, LockLevel.LOCKED),
            result(6, 640.5f, 480f, LockLevel.LOCKED),
         ),
         640, 480, 0, true,
      )
      assertEquals(listOf(1, 6), out.map { it.id })
      assertEquals(0.75f, out[0].x, eps)
      assertEquals(0f, out[1].x, eps)
      assertEquals(1f, out[1].y, eps)
   }

   // --------------------------------------------------------------------
   // The preview shape swaps sides for a sideways sensor, and a bad
   // frame or aspect falls back to the default upright 4:3 shape.
   // --------------------------------------------------------------------
   @Test
   fun previewAspectFollowsRotation() {
      assertEquals(0.75f, OverlayMapper.previewAspect(640, 480, 90), eps)
      assertEquals(4f / 3f, OverlayMapper.previewAspect(640, 480, 180), eps)
      assertEquals(9f / 16f, OverlayMapper.previewAspect(1920, 1080, 270),
         eps)
      assertEquals(0.75f, OverlayMapper.previewAspect(0, 480, 90), eps)
      assertEquals(0.75f, OverlayMapper.safeAspect(Float.NaN), eps)
      assertEquals(0.75f, OverlayMapper.safeAspect(-1f), eps)
      assertEquals(0.5f, OverlayMapper.safeAspect(0.5f), eps)
   }

   // --------------------------------------------------------------------
   // NONE is dropped; the rest come weakest first so the strongest ring
   // is drawn last, on top.
   // --------------------------------------------------------------------
   @Test
   fun filtersNoneAndOrdersByLevel() {
      val out = OverlayMapper.map(
         listOf(
            result(1, 1f, 1f, LockLevel.CONFIRMED),
            result(2, 1f, 1f, LockLevel.NONE),
            result(3, 1f, 1f, LockLevel.LENS_LIKE),
         ),
         10, 10, 0, false,
      )
      assertEquals(listOf(3, 1), out.map { it.id })
   }

   // --------------------------------------------------------------------
   // A zero or negative frame size gives nothing instead of crashing.
   // --------------------------------------------------------------------
   @Test
   fun badFrameSizeGivesNoOverlays() {
      val r = listOf(result(1, 1f, 1f, LockLevel.LOCKED))
      assertTrue(OverlayMapper.map(r, 0, 480, 0, false).isEmpty())
      assertTrue(OverlayMapper.map(r, 640, -1, 0, false).isEmpty())
   }
}
// ===== end OverlayMapperTest =====
