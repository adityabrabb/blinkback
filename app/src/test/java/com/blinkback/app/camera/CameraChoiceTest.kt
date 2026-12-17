// =======================================================================
// CameraChoiceTest.kt
// Default camera choice and the frame size picker.
// =======================================================================
package com.blinkback.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraChoiceTest {

   private fun cam(id: String, facing: Facing, flash: Boolean) = CameraInfo(
      id = id, facing = facing, hasFlash = flash,
      hardwareLevel = HardwareLevel.LIMITED, manualSensor = false,
      exposureRangeNs = null, isoRange = null, minFocusDiopters = 0f,
      hasAutoFocus = false, aeCompensationRange = 0..0,
      aeCompensationStepEv = 0f, yuvSizes = emptyList(),
   )

   // --------------------------------------------------------------------
   // Default is the back camera that has a torch.
   // --------------------------------------------------------------------
   @Test
   fun prefersBackCameraWithTorch() {
      val list = listOf(
         cam("1", Facing.FRONT, true),
         cam("2", Facing.BACK, false),
         cam("3", Facing.BACK, true),
      )
      assertEquals("3", CameraChoice.defaultBack(list)?.id)
   }

   // --------------------------------------------------------------------
   // Without a torch any back camera; no back camera is null.
   // --------------------------------------------------------------------
   @Test
   fun fallsBackToAnyBackThenNull() {
      val noTorch = listOf(cam("2", Facing.BACK, false))
      assertEquals("2", CameraChoice.defaultBack(noTorch)?.id)
      val frontOnly = listOf(cam("1", Facing.FRONT, true))
      assertNull(CameraChoice.defaultBack(frontOnly))
      assertNull(CameraChoice.defaultBack(emptyList()))
   }

   // --------------------------------------------------------------------
   // pick() by id, default on null, null for an unknown id.
   // --------------------------------------------------------------------
   @Test
   fun pickByIdOrDefault() {
      val list = listOf(
         cam("0", Facing.BACK, true),
         cam("1", Facing.FRONT, false),
      )
      assertEquals("1", CameraChoice.pick(list, "1")?.id)
      assertEquals("0", CameraChoice.pick(list, null)?.id)
      assertNull(CameraChoice.pick(list, "9"))
   }

   // --------------------------------------------------------------------
   // 640 x 480 is taken when offered.
   // --------------------------------------------------------------------
   @Test
   fun exactSizeWins() {
      val sizes = listOf(
         FrameSize(1920, 1080), FrameSize(640, 480), FrameSize(320, 240),
      )
      assertEquals(FrameSize(640, 480), CameraChoice.frameSize(sizes))
   }

   // --------------------------------------------------------------------
   // A 4:3 size beats a closer-area 16:9 one (no crop).
   // --------------------------------------------------------------------
   @Test
   fun sameShapeBeatsCloserArea() {
      val sizes = listOf(FrameSize(640, 360), FrameSize(800, 600))
      assertEquals(FrameSize(800, 600), CameraChoice.frameSize(sizes))
   }

   // --------------------------------------------------------------------
   // With no 4:3 size, the nearest area wins.
   // --------------------------------------------------------------------
   @Test
   fun otherShapeUsedWhenNoFourByThree() {
      val sizes = listOf(FrameSize(1280, 720), FrameSize(640, 360))
      assertEquals(FrameSize(640, 360), CameraChoice.frameSize(sizes))
   }

   // --------------------------------------------------------------------
   // Odd, empty and zero sizes give null.
   // --------------------------------------------------------------------
   @Test
   fun oddAndEmptySizesRejected() {
      assertNull(CameraChoice.frameSize(listOf(FrameSize(641, 481))))
      assertNull(CameraChoice.frameSize(emptyList()))
      assertNull(CameraChoice.frameSize(listOf(FrameSize(0, 480))))
      val vga = listOf(FrameSize(640, 480))
      assertNull(CameraChoice.frameSize(vga, FrameSize(0, 0)))
   }
}
// ===== end CameraChoiceTest =====
