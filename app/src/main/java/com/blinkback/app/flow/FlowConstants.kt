// =====================================================================
// FlowConstants.kt
// Timings and limits for the screen flow and the sweep loop.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.RoomKind

object FlowConstants {
   const val TICK_MS = 100L                // sweep loop and UI refresh
   const val STEP_ASIDE_WAIT_MS = 2_500L   // time to shift a hand-width
   const val HIDING_SPOT_SECONDS = 20f     // close-up spots are timed
   const val IR_NEAR_PX = 24f              // IR glow this close = same spot
   const val IR_RECORD_MS = 3_000L         // TV-remote test length
   const val TORCH_TEST_MS = 3_000L        // torch self-test length
   const val CAMERA_READY_WAIT_MS = 4_000L // give up opening after this
   const val PREVIEW_WAIT_MS = 2_000L      // wait for the preview surface
   const val DEFAULT_SENSOR_DEG = 90       // back camera on most phones
   const val MS_PER_S = 1_000f
   const val EMERGENCY_NUMBER = "112"
   const val WOMEN_HELPLINE = "181"
   const val RUN_TARGET = "sweep"
   const val COMPLAINT_FILE = "complaint-en.txt"
   const val SHARE_TYPE = "*/*"
   const val TEXT_TYPE = "text/plain"
   const val EVIDENCE_DIR = "evidence"
   const val AUTHORITY_SUFFIX = ".files"
   val DEFAULT_ROOM = RoomKind.HOTEL_ROOM

   // ----- reasons shown on the verdict for checks this build skips
   const val NO_IR_CHECK = "Run the TV-remote check first"
   const val NO_LENS_MODEL = "Lens model is not in this build yet"
}
// ===== end FlowConstants =====
