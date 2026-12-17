// =======================================================================
// Blob.kt
// A connected patch of bright pixels and the shape numbers that tell a
// lens-sized point from a streak or a sheet of glare.
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// One connected component, in the coordinates of the image it came from.
//   x, y         centroid weighted by how far each pixel stood out
//   area         pixel count
//   peak         largest weight inside it
//   elongation   long axis / short axis from second moments, >= 1
//   fill         area / bounding-box area, 0..1
// -----------------------------------------------------------------------
data class Blob(
   val x: Float,
   val y: Float,
   val area: Int,
   val peak: Int,
   val elongation: Float,
   val fill: Float,
)

// -----------------------------------------------------------------------
// A blob in a diff map plus the lens-shape verdict for it.
// -----------------------------------------------------------------------
data class Glint(val blob: Blob, val pointLike: Boolean)
// ===== end Blob =====
