// =======================================================================
// IrCameraIds.kt
// Which cameras the remote test should try: the main back camera (the
// one the sweep uses) and the first front camera, which on many phones
// filters infrared less.
// =======================================================================
package com.blinkback.app.capability

import com.blinkback.app.camera.CameraChoice
import com.blinkback.app.camera.CameraInfo
import com.blinkback.app.camera.Facing

object IrCameraIds {

   // --------------------------------------------------------------------
   // Back camera first, so it wins a tie and the IR pass can reuse the
   // sweep camera; then the front camera. Empty when there are none.
   // --------------------------------------------------------------------
   fun candidates(cameras: List<CameraInfo>): List<String> {
      val back = CameraChoice.defaultBack(cameras)?.id
      val front = cameras.firstOrNull { it.facing == Facing.FRONT }?.id
      return listOfNotNull(back, front).distinct()
   }
}
// ===== end IrCameraIds =====
