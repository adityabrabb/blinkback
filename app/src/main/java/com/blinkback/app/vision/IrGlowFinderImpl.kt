// =======================================================================
// IrGlowFinderImpl.kt
// Laal: in a lights-off frame, night-vision LEDs show as a few small
// glowing dots close together around the lens. This finds such groups.
// It can only add evidence: many cameras have no IR, and 940 nm LEDs
// are nearly invisible to phone cameras, so finding nothing proves
// nothing.
//
// One luma frame cannot tell 850 nm LEDs from visible ones: router or
// charger lights, a TV standby LED, a smoke-detector LED all match.
// So a glow is not "infrared" by itself. The controller should pass
// irGlowNearby = true to the lock rules only when this ran on a camera
// the TV-remote self-test showed can see IR, AND the glow is gone in a
// lights-on frame (night-vision LEDs switch off in light; status LEDs
// stay lit). Otherwise it should pass null (not run).
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.IrGlow
import com.blinkback.app.core.IrGlowFinder
import com.blinkback.app.core.LumaFrame
import kotlin.math.hypot

// -----------------------------------------------------------------------
// IrGlowFinder over one dark frame. Keeps only reusable work buffers
// between calls, so results never depend on earlier frames; one
// instance per thread.
// -----------------------------------------------------------------------
class IrGlowFinderImpl : IrGlowFinder {
   private val scratch = VisionScratch()

   // --------------------------------------------------------------------
   // Small bright points that stand out from their surroundings,
   // clustered; clusters of at least IR_MIN_LED_COUNT points are glows,
   // most LEDs first. Side effect only on the reused work buffers.
   // --------------------------------------------------------------------
   override fun find(dark: LumaFrame): List<IrGlow> {
      val image = GreyImage.fromFrame(dark, scratch)
      val contrast = LocalContrast.of(
         image, VisionConstants.IR_BOX_RADIUS, scratch,
      )
      val mask = contrast.mask(
         VisionConstants.IR_MIN_CONTRAST,
         VisionConstants.IR_NOISE_SIGMAS,
         scratch,
      )
      val leds = Components.find(
         mask,
         contrast.residual,
         image.width,
         image.height,
         VisionConstants.IR_LED_MAX_AREA,
         VisionConstants.BLOB_MAX_COUNT,
         scratch,
      ).filter { it.area >= VisionConstants.IR_LED_MIN_AREA }
      val points = leds.map { Point2(it.x, it.y) }
      return PointClusters.cluster(points, VisionConstants.IR_CLUSTER_LINK_PX)
         .filter { it.size >= VisionConstants.IR_MIN_LED_COUNT }
         .map { toGlow(it) }
         .sortedByDescending { it.ledCount }
   }

   // --------------------------------------------------------------------
   // Cluster centre is the mean of its LEDs; radius is the furthest LED.
   // --------------------------------------------------------------------
   private fun toGlow(cluster: List<Point2>): IrGlow {
      val cx = cluster.map { it.x }.average().toFloat()
      val cy = cluster.map { it.y }.average().toFloat()
      val radius = cluster.maxOf { hypot(it.x - cx, it.y - cy) }
      return IrGlow(cx, cy, cluster.size, radius)
   }
}
// ===== end IrGlowFinderImpl =====
