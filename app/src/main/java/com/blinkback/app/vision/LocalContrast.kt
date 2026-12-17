// =======================================================================
// LocalContrast.kt
// How far each pixel stands above its own neighbourhood. A lens glint
// or an IR LED is a point brighter than what surrounds it; a wall the
// torch lit evenly is not, however bright it is. This also absorbs the
// torch's uneven hotspot, which a single global threshold cannot.
// =======================================================================
package com.blinkback.app.vision

import kotlin.math.abs

// -----------------------------------------------------------------------
// Per-pixel residual (value minus local box mean, may be negative) and
// a robust noise sigma for the whole map.
// -----------------------------------------------------------------------
class ContrastMap(
   val width: Int,
   val height: Int,
   val residual: IntArray,
   val noiseSigma: Float,
) {
   // --------------------------------------------------------------------
   // Pixels whose residual reaches max(minLevel, sigmas * noiseSigma).
   // --------------------------------------------------------------------
   fun mask(minLevel: Int, sigmas: Float): BooleanArray {
      val level = maxOf(minLevel.toFloat(), sigmas * noiseSigma)
      return BooleanArray(residual.size) { residual[it] >= level }
   }
}

// -----------------------------------------------------------------------
// Box-mean background via an integral image, so the cost does not grow
// with the box size. Pure.
// -----------------------------------------------------------------------
object LocalContrast {
   // --------------------------------------------------------------------
   // Residual of every pixel against the mean of the (2r+1)^2 box around
   // it (clipped at the edges), plus the MAD-based noise sigma.
   // --------------------------------------------------------------------
   fun of(image: GreyImage, radius: Int): ContrastMap {
      val r = radius.coerceAtLeast(1)
      val sums = integral(image)
      val stride = image.width + 1
      val out = IntArray(image.values.size)
      for (y in 0 until image.height) {
         val y0 = (y - r).coerceAtLeast(0)
         val y1 = (y + r + 1).coerceAtMost(image.height)
         for (x in 0 until image.width) {
            val x0 = (x - r).coerceAtLeast(0)
            val x1 = (x + r + 1).coerceAtMost(image.width)
            val box = sums[y1 * stride + x1] - sums[y0 * stride + x1] -
               sums[y1 * stride + x0] + sums[y0 * stride + x0]
            val area = (x1 - x0) * (y1 - y0)
            out[y * image.width + x] = image.at(x, y) - (box / area).toInt()
         }
      }
      return ContrastMap(image.width, image.height, out, madSigma(out))
   }

   // --------------------------------------------------------------------
   // Summed-area table with a zero first row and column.
   // --------------------------------------------------------------------
   private fun integral(image: GreyImage): LongArray {
      val stride = image.width + 1
      val sums = LongArray(stride * (image.height + 1))
      for (y in 0 until image.height) {
         var rowSum = 0L
         for (x in 0 until image.width) {
            rowSum += image.at(x, y)
            sums[(y + 1) * stride + x + 1] = sums[y * stride + x + 1] + rowSum
         }
      }
      return sums
   }

   // --------------------------------------------------------------------
   // Median absolute residual scaled to a Gaussian sigma. Uses a
   // histogram (residuals are small integers), so it costs one pass.
   // Huge residuals are counted in the top bin; they only matter to the
   // median if most of the map is huge, and then the sigma is high.
   // --------------------------------------------------------------------
   private fun madSigma(residual: IntArray): Float {
      if (residual.isEmpty()) return 0f
      val top = 2 * VisionConstants.MAX_LUMA
      val histogram = IntArray(top + 1)
      for (r in residual) histogram[abs(r).coerceAtMost(top)]++
      val half = (residual.size + 1) / 2
      var seen = 0
      for (level in 0..top) {
         seen += histogram[level]
         if (seen >= half) return level * VisionConstants.MAD_TO_SIGMA
      }
      return top * VisionConstants.MAD_TO_SIGMA
   }
}
// ===== end LocalContrast =====
