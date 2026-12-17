// =======================================================================
// IrGlow.kt
// A cluster of night-vision LED glows seen in a dark (torch-off) frame.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
//   x, y        cluster centre in frame pixels
//   ledCount    how many separate glowing points form the cluster
//   radiusPx    radius of the cluster
// -----------------------------------------------------------------------
data class IrGlow(
   val x: Float,
   val y: Float,
   val ledCount: Int,
   val radiusPx: Float,
)
// ===== end IrGlow =====
