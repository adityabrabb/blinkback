// =====================================================================
// TestLabelTest.kt
// The kill-test label parses what the tester typed over adb and drops
// anything it cannot trust.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.telemetry.Lighting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestLabelTest {

   @Test
   fun noTargetIsAnOrdinarySweep() {
      val l = TestLabel.parse(null, "1.0", "DIMMED")
      assertEquals(TestLabel.NONE, l)
      assertFalse(l.isTest)
      assertFalse(l.hasCamera)
   }

   @Test
   fun cameraRunKeepsDistanceAndLight() {
      val l = TestLabel.parse(" Charger-Cam ", "1.5", "dimmed")
      assertEquals("charger-cam", l.target)
      assertEquals(1.5f, l.distanceM)
      assertEquals(Lighting.DIMMED, l.lighting)
      assertTrue(l.hasCamera)
   }

   @Test
   fun emptyRoomHasNoCameraAndNoDistance() {
      val l = TestLabel.parse("none", "2", "LIGHTS_ON")
      assertTrue(l.isTest)
      assertFalse(l.hasCamera)
      assertNull(l.distanceM)
   }

   @Test
   fun badDistanceAndLightAreDropped() {
      val l = TestLabel.parse("old-phone", "far", "bright")
      assertNull(l.distanceM)
      assertNull(l.lighting)
      assertNull(TestLabel.parse("old-phone", "-1", null).distanceM)
   }
}
// ===== end TestLabelTest =====
