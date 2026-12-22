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
//   moved             how far the object moved because the phone itself
//                     moved; the part caused by turning is taken out
//   landedX, landedY  where the glint sits in the "after" frame
// -----------------------------------------------------------------------
data class StepAsideResult(
   val pinned: Boolean,
   val driftPx: Float,
   val objectMatchScore: Float,
   val moved: PixelShift = PixelShift.NONE,
   val landedX: Float = Float.NaN,
   val landedY: Float = Float.NaN,
)
// ===== end StepAside =====
