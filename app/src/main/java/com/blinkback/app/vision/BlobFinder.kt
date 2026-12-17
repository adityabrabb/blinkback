// =======================================================================
// BlobFinder.kt
// Finds the spots in a diff map that brightened with the torch and
// sorts lens-sized points from streaks (hand motion between the on and
// off frame leaves bright edges) and big patches (glare on walls,
// mirrors, steel).
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// Threshold, label and classify. Side effects only on the caller's
// scratch buffers.
// -----------------------------------------------------------------------
object BlobFinder {
   // --------------------------------------------------------------------
   // Glints in a diff map: pixels that beat their local background by
   // max(DIFF_MIN_CONTRAST, DIFF_NOISE_SIGMAS * noise), grouped into
   // blobs. Blobs over BLOB_MAX_AREA are dropped outright; the rest are
   // returned with a point-like verdict, brightest first.
   // --------------------------------------------------------------------
   fun find(
      diff: GreyImage,
      scratch: VisionScratch = VisionScratch(),
   ): List<Glint> {
      val contrast = LocalContrast.of(
         diff, VisionConstants.DIFF_BOX_RADIUS, scratch,
      )
      val mask = contrast.mask(
         VisionConstants.DIFF_MIN_CONTRAST,
         VisionConstants.DIFF_NOISE_SIGMAS,
         scratch,
      )
      val blobs = Components.find(
         mask,
         contrast.residual,
         diff.width,
         diff.height,
         VisionConstants.BLOB_MAX_AREA,
         VisionConstants.BLOB_MAX_COUNT,
         scratch,
      )
      return blobs.map { Glint(it, isPointLike(it)) }
   }

   // --------------------------------------------------------------------
   // A lens at room distances is a small, compact, roughly round spot.
   // Streaks fail on elongation; ragged edge fragments fail on fill;
   // patches fail on area.
   // --------------------------------------------------------------------
   fun isPointLike(blob: Blob): Boolean =
      blob.area in
         VisionConstants.POINT_MIN_AREA..VisionConstants.POINT_MAX_AREA &&
         blob.elongation <= VisionConstants.POINT_MAX_ELONGATION &&
         blob.fill >= VisionConstants.POINT_MIN_FILL
}
// ===== end BlobFinder =====
