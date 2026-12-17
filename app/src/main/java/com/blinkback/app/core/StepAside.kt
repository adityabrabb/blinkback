// =======================================================================
// StepAside.kt
// Result of the step-aside test: the user shifts the phone about a
// hand's width. A lens keeps shining from the same point on its object;
// glare on a flat shiny surface slides across it or vanishes.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
//   pinned            glint stayed on the same point of its object
//   driftPx           how far the glint moved relative to its object
//   objectMatchScore  0..1, how well the surrounding patch was re-found;
//                     low means the test could not be judged
// -----------------------------------------------------------------------
data class StepAsideResult(
   val pinned: Boolean,
   val driftPx: Float,
   val objectMatchScore: Float,
)
// ===== end StepAside =====
