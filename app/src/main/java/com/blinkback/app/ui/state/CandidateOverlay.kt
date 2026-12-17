// =======================================================================
// CandidateOverlay.kt
// One lock ring to draw over the camera preview, in 0..1 screen
// coordinates so the UI never needs to know the camera's frame size.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.LockLevel

// -----------------------------------------------------------------------
//   id      candidate id, stable while the tracker follows the glint
//   x, y    ring centre, 0..1 across and down the preview
//   level   how sure the app is; NONE overlays are never drawn
// -----------------------------------------------------------------------
data class CandidateOverlay(
   val id: Int,
   val x: Float,
   val y: Float,
   val level: LockLevel,
)
// ===== end CandidateOverlay =====
