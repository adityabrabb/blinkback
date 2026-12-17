// =======================================================================
// CameraChoice.kt
// Pure choices made before opening a camera: which camera to use and
// which YUV frame size is closest to the vision module's 640 x 480.
// =======================================================================
package com.blinkback.app.camera

import kotlin.math.abs

object CameraChoice {

   // --------------------------------------------------------------------
   // The default camera for the torch glint check: the first back camera
   // with a torch, since the glint needs light right beside the lens.
   // Falls back to any back camera, then null when there is none.
   // --------------------------------------------------------------------
   fun defaultBack(cameras: List<CameraInfo>): CameraInfo? {
      val back = cameras.filter { it.facing == Facing.BACK }
      return back.firstOrNull { it.hasFlash } ?: back.firstOrNull()
   }

   // --------------------------------------------------------------------
   // The camera with this id, or the default back camera when id is
   // null. Null when the id is unknown, so a stale id is not opened.
   // --------------------------------------------------------------------
   fun pick(cameras: List<CameraInfo>, id: String?): CameraInfo? =
      if (id == null) defaultBack(cameras)
      else cameras.firstOrNull { it.id == id }

   // --------------------------------------------------------------------
   // The supported size nearest the target. Only even sizes qualify,
   // because the NV21 evidence copy halves both sides for colour.
   // Sizes with the target's shape win over closer-area odd shapes, so
   // the frame is not cropped; ties go to the smaller (faster) size.
   // --------------------------------------------------------------------
   fun frameSize(
      sizes: List<FrameSize>,
      target: FrameSize = FrameSize(
         CameraConstants.TARGET_WIDTH,
         CameraConstants.TARGET_HEIGHT,
      ),
   ): FrameSize? {
      if (target.width <= 0 || target.height <= 0) return null
      val usable = sizes.filter { isUsable(it) }
      val sameShape = usable.filter { sameAspect(it, target) }
      val pool = sameShape.ifEmpty { usable }
      return pool.minWithOrNull(
         compareBy<FrameSize> { abs(it.area - target.area) }
            .thenBy { it.area },
      )
   }

   // --------------------------------------------------------------------
   // True for positive, even sizes.
   // --------------------------------------------------------------------
   private fun isUsable(size: FrameSize): Boolean =
      size.width > 0 && size.height > 0 &&
         size.width % 2 == 0 && size.height % 2 == 0

   // --------------------------------------------------------------------
   // True when both sizes have nearly the same width / height ratio.
   // --------------------------------------------------------------------
   private fun sameAspect(a: FrameSize, b: FrameSize): Boolean {
      val ra = a.width.toFloat() / a.height
      val rb = b.width.toFloat() / b.height
      return abs(ra - rb) <= rb * CameraConstants.ASPECT_TOLERANCE
   }
}
// ===== end CameraChoice =====
