// =======================================================================
// Profiles.kt
// Column and row brightness profiles of a frame. When the phone turns,
// the whole scene slides and so do these profiles; matching two of
// them gives the slide in x and y for a fraction of the cost of
// matching whole frames.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.LumaFrame

// -----------------------------------------------------------------------
// Profile builders. Side effects only on the output arrays passed in.
// -----------------------------------------------------------------------
object Profiles {
   // --------------------------------------------------------------------
   // Writes the mean of each column into colsOut (frame.width entries)
   // and of each row into rowsOut (frame.height entries). Returns false
   // and writes nothing when either array is the wrong size.
   // --------------------------------------------------------------------
   fun fill(
      frame: LumaFrame,
      colsOut: FloatArray,
      rowsOut: FloatArray,
   ): Boolean {
      if (colsOut.size != frame.width || rowsOut.size != frame.height) {
         return false
      }
      colsOut.fill(0f)
      for (y in 0 until frame.height) {
         var rowSum = 0L
         for (x in 0 until frame.width) {
            val v = frame.at(x, y)
            rowSum += v
            colsOut[x] += v.toFloat()
         }
         rowsOut[y] = rowSum.toFloat() / frame.width
      }
      for (x in colsOut.indices) colsOut[x] /= frame.height.toFloat()
      return true
   }
}
// ===== end Profiles =====
