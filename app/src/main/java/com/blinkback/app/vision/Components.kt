// =======================================================================
// Components.kt
// Groups marked pixels into 8-connected blobs and measures each one.
// Shared by the glint finder (diff maps) and the IR finder (dark
// frames). Iterative flood fill, so a big patch cannot overflow a stack.
// =======================================================================
package com.blinkback.app.vision

import kotlin.math.sqrt

// -----------------------------------------------------------------------
// Connected-component labelling. Side effects only on the caller's
// scratch (SEEN and STACK buffers).
// -----------------------------------------------------------------------
object Components {
   // --------------------------------------------------------------------
   // Blobs of `mask` (width x height), measured with `weights` (values
   // below 1 count as 1). Blobs over maxArea are labelled but dropped;
   // at most maxCount blobs are returned, brightest peak first. A mask
   // or weights of the wrong size gives no blobs.
   // --------------------------------------------------------------------
   fun find(
      mask: BooleanArray,
      weights: IntArray,
      width: Int,
      height: Int,
      maxArea: Int,
      maxCount: Int,
      scratch: VisionScratch = VisionScratch(),
   ): List<Blob> {
      val size = width * height
      if (width <= 0 || height <= 0) return emptyList()
      if (mask.size != size || weights.size != size) return emptyList()
      val seen = scratch.bools(BoolSlot.SEEN, size)
      seen.fill(false)
      val stack = scratch.ints(IntSlot.STACK, size)
      val blobs = ArrayList<Blob>()
      for (start in 0 until size) {
         if (!mask[start] || seen[start]) continue
         val stats = fill(start, mask, weights, width, height, seen, stack)
         if (stats.area <= maxArea) blobs.add(stats.toBlob())
      }
      blobs.sortByDescending { it.peak }
      return blobs.take(maxCount.coerceAtLeast(0))
   }

   // --------------------------------------------------------------------
   // Side effect on `seen` and `stack` (scratch arrays owned by find):
   // floods one component from `start` and returns its statistics.
   // --------------------------------------------------------------------
   private fun fill(
      start: Int,
      mask: BooleanArray,
      weights: IntArray,
      width: Int,
      height: Int,
      seen: BooleanArray,
      stack: IntArray,
   ): BlobStats {
      val stats = BlobStats()
      var top = 0
      stack[top++] = start
      seen[start] = true
      while (top > 0) {
         val i = stack[--top]
         val x = i % width
         val y = i / width
         stats.add(x, y, weights[i])
         for (dy in -1..1) for (dx in -1..1) {
            val nx = x + dx
            val ny = y + dy
            if (nx !in 0 until width || ny !in 0 until height) continue
            val n = ny * width + nx
            if (mask[n] && !seen[n]) {
               seen[n] = true
               stack[top++] = n
            }
         }
      }
      return stats
   }
}

// -----------------------------------------------------------------------
// Running sums for one component: weighted centroid, peak, bounding
// box and unweighted second moments for the elongation.
// -----------------------------------------------------------------------
private class BlobStats {
   var area = 0
   private var peak = 0
   private var wSum = 0.0
   private var wx = 0.0
   private var wy = 0.0
   private var sx = 0.0
   private var sy = 0.0
   private var sxx = 0.0
   private var syy = 0.0
   private var sxy = 0.0
   private var minX = Int.MAX_VALUE
   private var minY = Int.MAX_VALUE
   private var maxX = Int.MIN_VALUE
   private var maxY = Int.MIN_VALUE

   // --------------------------------------------------------------------
   // Side effect: adds one pixel to the sums.
   // --------------------------------------------------------------------
   fun add(x: Int, y: Int, weight: Int) {
      val w = weight.coerceAtLeast(1).toDouble()
      area++
      if (weight > peak) peak = weight
      wSum += w
      wx += w * x
      wy += w * y
      sx += x.toDouble()
      sy += y.toDouble()
      sxx += x.toDouble() * x
      syy += y.toDouble() * y
      sxy += x.toDouble() * y
      minX = minOf(minX, x)
      minY = minOf(minY, y)
      maxX = maxOf(maxX, x)
      maxY = maxOf(maxY, y)
   }

   // --------------------------------------------------------------------
   // The finished measurements. Each axis gets a pixel's own variance
   // added, so a one-pixel blob reads round rather than undefined.
   // --------------------------------------------------------------------
   fun toBlob(): Blob {
      val n = area.toDouble()
      val mx = sx / n
      val my = sy / n
      val a = sxx / n - mx * mx + VisionConstants.PIXEL_VARIANCE
      val c = syy / n - my * my + VisionConstants.PIXEL_VARIANCE
      val b = sxy / n - mx * my
      val half = (a + c) / 2.0
      val root = sqrt(((a - c) / 2.0) * ((a - c) / 2.0) + b * b)
      val floor = VisionConstants.PIXEL_VARIANCE.toDouble()
      val small = (half - root).coerceAtLeast(floor)
      val elongation = sqrt((half + root) / small).toFloat()
      val boxArea = (maxX - minX + 1) * (maxY - minY + 1)
      return Blob(
         x = (wx / wSum).toFloat(),
         y = (wy / wSum).toFloat(),
         area = area,
         peak = peak,
         elongation = elongation,
         fill = area.toFloat() / boxArea,
      )
   }
}
// ===== end Components =====
