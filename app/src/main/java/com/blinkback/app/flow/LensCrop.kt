// =====================================================================
// LensCrop.kt
// The small patch around a glint that the lens model looks at: the
// same square cut from the newest torch-on frame and the newest
// torch-off frame, stacked. Training crops and live crops both come
// from here, so the model sees on the phone exactly what it was
// trained on. Pure, no Android.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.LumaFrame
import kotlin.math.roundToInt

object LensCrop {
   const val SIZE = 24                     // patch side in pixels
   const val CHANNELS = 2                  // torch on, torch off
   const val BYTES = SIZE * SIZE * CHANNELS
   private const val HALF = SIZE / 2
   private const val MAX_LUMA = 255f

   // -----------------------------------------------------------------
   // The on patch then the off patch, row after row, one byte per
   // pixel. Null when either frame is missing, the frames differ in
   // size, or the patch would run off the edge.
   fun cut(on: LumaFrame?, off: LumaFrame?, x: Float, y: Float)
      : ByteArray? {
      if (on == null || off == null) return null
      if (on.width != off.width || on.height != off.height) return null
      val left = x.roundToInt() - HALF
      val top = y.roundToInt() - HALF
      if (!on.contains(left, top)) return null
      if (!on.contains(left + SIZE - 1, top + SIZE - 1)) return null
      val out = ByteArray(BYTES)
      copy(on, left, top, out, 0)
      copy(off, left, top, out, SIZE * SIZE)
      return out
   }

   // -----------------------------------------------------------------
   // Bytes as 0..1 floats in the same order, for the model input.
   fun toFloats(crop: ByteArray): FloatArray =
      FloatArray(crop.size) { (crop[it].toInt() and 0xFF) / MAX_LUMA }

   // -----------------------------------------------------------------
   // One SIZE x SIZE square of a frame into out, from offset `at`.
   private fun copy(
      f: LumaFrame, left: Int, top: Int, out: ByteArray, at: Int,
   ) {
      for (row in 0 until SIZE) {
         System.arraycopy(
            f.pixels, (top + row) * f.width + left,
            out, at + row * SIZE, SIZE,
         )
      }
   }
}
// ===== end LensCrop =====
