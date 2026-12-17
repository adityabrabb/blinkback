// =======================================================================
// SceneMotionTest.kt
// The scene slide between torch-off frames is measured from brightness
// profiles and scaled to the time between the torch-on frames; plain
// or far-apart frames give no estimate rather than a wrong one.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

// -----------------------------------------------------------------------
// ProfileShift and SceneMotion on a textured room turning 6 px a frame.
// -----------------------------------------------------------------------
class SceneMotionTest {
   private val w = 240
   private val h = Synth.H
   private val px = 6
   private val room = Texture(seed = 3, cell = 16)
   private val rng = Random(9)

   // ----- Noise may move the best whole-pixel shift by one; far inside
   // ----- the tracker's association radius.
   private val tolerancePx = 1.5f

   // --------------------------------------------------------------------
   // Frame `index` of the turning room (dim, torch off).
   // --------------------------------------------------------------------
   private fun frame(index: Int, textured: Boolean = true): LumaFrame {
      val scene = Synth.flat(Synth.ROOM_OFF, w, h)
      if (textured) Synth.addTexture(scene, w, room, index * px)
      return Synth.frame(scene, w, h, index, false, rng)
   }

   // --------------------------------------------------------------------
   // The pair of an ON frame and an OFF frame by index.
   // --------------------------------------------------------------------
   private fun pair(on: Int, off: Int, textured: Boolean = true) =
      FramePair(frame(on, textured), frame(off, textured))

   @Test
   fun profileShiftFindsAKnownSlide() {
      val before = FloatArray(100) { ((it * 37) % 23).toFloat() }
      val after = FloatArray(100) { i -> before[(i + 7).coerceAtMost(99)] }
      assertEquals(-7, ProfileShift.best(before, after, 20))
   }

   @Test
   fun profileShiftRefusesFlatOrMismatchedProfiles() {
      val flat = FloatArray(50) { 20f }
      val ramp = FloatArray(50) { it.toFloat() }
      assertNull(ProfileShift.best(flat, flat, 10))
      assertNull(ProfileShift.best(ramp, FloatArray(49), 10))
      assertNull(ProfileShift.best(FloatArray(0), FloatArray(0), 10))
   }

   @Test
   fun fastPairsTwoFramesApartMoveTwelvePixels() {
      val motion = SceneMotion()
      assertEquals(Shift.NONE, motion.predict(pair(10, 11)))
      val shift = motion.predict(pair(12, 13))
      assertEquals(-2f * px, shift.dx, tolerancePx)
      assertEquals(0f, shift.dy, tolerancePx)
   }

   @Test
   fun slowPairsScaleTheSlideToTheOnFrameGap() {
      // ----- Off frames 7 apart, on frames 5 apart: 42 px * 5 / 7.
      val motion = SceneMotion()
      motion.predict(pair(12, 11))
      val shift = motion.predict(pair(17, 18))
      assertEquals(-5f * px, shift.dx, tolerancePx)
   }

   @Test
   fun plainRoomGivesNoMotion() {
      val motion = SceneMotion()
      motion.predict(pair(10, 11, textured = false))
      assertEquals(Shift.NONE, motion.predict(pair(12, 13, textured = false)))
   }

   @Test
   fun pauseBetweenBurstsGivesNoMotion() {
      val motion = SceneMotion()
      motion.predict(pair(10, 11))
      assertEquals(Shift.NONE, motion.predict(pair(40, 41)))
   }

   @Test
   fun resetAndSizeChangeForgetThePreviousPair() {
      val motion = SceneMotion()
      motion.predict(pair(10, 11))
      motion.reset()
      assertEquals(Shift.NONE, motion.predict(pair(12, 13)))
      val small = LumaFrame(4, 4, ByteArray(16), 14 * Synth.FRAME_NS, false)
      assertEquals(Shift.NONE, motion.predict(FramePair(small, small)))
   }
}
// ===== end SceneMotionTest =====
