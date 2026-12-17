// =======================================================================
// SweepState.kt
// Everything the sweep screen draws for one moment of the sweep.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.Spot

// -----------------------------------------------------------------------
//   stepIndex     0-based index of the current step
//   stepCount     steps in the plan
//   spot          where the user should be
//   instruction   what to do there, in plain words
//   coverage      0..1 share of this step done (turn or close check)
//   overlays      lock rings to draw over the preview
//   torchOn       torch is blinking right now
//   slowFlash     the gentler flash mode is on
//   lighting      what the light sensor says about the room
//   progress      places and hiding spots done so far
// -----------------------------------------------------------------------
data class SweepState(
   val stepIndex: Int,
   val stepCount: Int,
   val spot: Spot,
   val instruction: String,
   val coverage: Float,
   val overlays: List<CandidateOverlay> = emptyList(),
   val torchOn: Boolean = false,
   val slowFlash: Boolean = false,
   val lighting: LightingHint = LightingHint.NONE,
   val progress: SpotProgress = SpotProgress(0, 0, 0, 0),
)
// ===== end SweepState =====
