// =======================================================================
// Nv21Pack.kt
// Packs a YUV_420_888 image into NV21 (Y plane, then V/U pairs at half
// size), the layout Android's YuvImage turns into a colour JPEG for
// the evidence pack. Pure java.nio, tested on the computer.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// Bytes an NV21 image of width x height needs; 0 for odd or bad sizes,
// since NV21 shares one colour pair between each 2 x 2 block.
// -----------------------------------------------------------------------
fun nv21Size(width: Int, height: Int): Int {
   if (width <= 0 || height <= 0) return 0
   if (width % 2 != 0 || height % 2 != 0) return 0
   return width * height + width * height / 2
}

// -----------------------------------------------------------------------
// Side effect: writes the three planes into out as NV21. Returns false,
// leaving out partly written at worst, when any plane is too small or
// out is not nv21Size(width, height) bytes.
//   y, u, v   Image planes 0, 1, 2 (U = Cb, V = Cr)
// -----------------------------------------------------------------------
fun packNv21(
   y: PlaneBytes,
   u: PlaneBytes,
   v: PlaneBytes,
   width: Int,
   height: Int,
   out: ByteArray,
): Boolean {
   val size = nv21Size(width, height)
   if (size == 0 || out.size != size) return false
   val cw = width / 2
   val ch = height / 2
   if (!u.holds(cw, ch) || !v.holds(cw, ch)) return false
   if (!copyPlaneInto(y, width, height, out, 0)) return false
   interleaveChroma(u, v, cw, ch, out, width * height)
   return true
}

// -----------------------------------------------------------------------
// Side effect: writes V then U for each chroma pixel into out from
// offset. Caller has checked both planes hold cw x ch and out fits.
// -----------------------------------------------------------------------
private fun interleaveChroma(
   u: PlaneBytes,
   v: PlaneBytes,
   cw: Int,
   ch: Int,
   out: ByteArray,
   offset: Int,
) {
   var dst = offset
   for (r in 0 until ch) {
      val uRow = r * u.rowStride
      val vRow = r * v.rowStride
      for (c in 0 until cw) {
         out[dst++] = v.buffer.get(vRow + c * v.pixelStride)
         out[dst++] = u.buffer.get(uRow + c * u.pixelStride)
      }
   }
}
// ===== end Nv21Pack =====
