// =======================================================================
// CameraConstants.kt
// Every tunable number of the camera module in one place: frame size,
// exposure lock, torch strobe timing and buffer sizes. Logic files use
// these names, never raw values.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// Camera module constants. Values chosen for a phone torch lighting a
// pinhole lens 0.5 to 2 m away in a dimmed room.
// -----------------------------------------------------------------------
object CameraConstants {
   // ----- Frame size: small enough for 30 fps vision, big enough to
   // ----- see a 1 mm lens glint at 2 m as a few pixels.
   const val TARGET_WIDTH = 640
   const val TARGET_HEIGHT = 480
   const val ASPECT_TOLERANCE = 0.02f   // share of target aspect ratio
   const val IMAGE_READER_MAX_IMAGES = 4
   const val TARGET_FPS = 30
   const val FRAME_DURATION_NS = 33_333_333L   // 1 s / 30

   // ----- Manual exposure (MANUAL_SENSOR phones). 10 ms is exactly one
   // ----- period of the 100 Hz flicker of lights on 50 Hz mains, so
   // ----- every sensor row sees the same room light and the on-minus-off
   // ----- subtraction is not striped by rolling-shutter banding.
   const val MANUAL_EXPOSURE_NS = 10_000_000L
   const val MANUAL_ISO = 200

   // ----- Auto path (no MANUAL_SENSOR): converge, then lock. Biasing
   // ----- auto exposure down (clamped to what the camera offers) keeps
   // ----- the lock near the short-exposure intent, so torch-on frames
   // ----- at 0.5 m do not saturate and hide the glint contrast.
   const val AE_COMPENSATION_EV = -2.0f

   // ----- Focus: fixed near distance when the lens allows it, so the
   // ----- autofocus never hunts on a strobing scene.
   const val FOCUS_DISTANCE_M = 1.0f
   const val METRES_TO_DIOPTERS = 1.0f   // diopters = 1 / metres

   // ----- Converge-then-lock: frames in a row that must report settled,
   // ----- and the most frames to wait before locking anyway.
   const val SETTLE_FRAMES = 5
   const val SETTLE_TIMEOUT_FRAMES = 45

   // ----- Torch strobe. Bursts are short with a rest in between, for
   // ----- people sensitive to flashing light and to limit torch heat.
   const val BURST_MS = 2_000L
   const val COOLDOWN_MS = 1_000L
   const val FAST_RUN_FRAMES = 1         // [on, off]
   const val SAFE_FLASH_HZ = 2.5f        // slow mode stays under 3 Hz
   const val MAX_RUN_FRAMES = 30         // longest on or off run
   const val PREVIEW_ON_TORCH_FRAMES = false   // keep the preview steady

   // ----- Frame plumbing.
   const val TAG_CAPACITY = 16           // pending timestamp tags
   const val FPS_WINDOW = 30             // frames per fps estimate
   const val JPEG_QUALITY = 92
   const val JPEG_QUALITY_MIN = 1
   const val JPEG_QUALITY_MAX = 100
   const val YUV_PLANES = 3              // Y, U, V
   const val NS_PER_SECOND = 1_000_000_000.0
   const val RELEASE_TIMEOUT_MS = 3_000L // backstop for a lost onClosed
   const val CAMERA_THREAD_NAME = "BlinkBackCamera"
   const val FRAME_THREAD_NAME = "BlinkBackFrames"
}
// ===== end CameraConstants =====
