// =======================================================================
// VisionConstants.kt
// Every threshold the lens-finding code uses, in one place, so the
// 16 Dec kill-test can tune them without hunting through the logic.
// Levels are 0..255 brightness steps; distances are frame pixels.
// =======================================================================
package com.blinkback.app.vision

// -----------------------------------------------------------------------
// Tuning constants for the vision package. Grouped by the file that
// reads them; each says why it has the value it has.
// -----------------------------------------------------------------------
object VisionConstants {
   // ----- Pixels -------------------------------------------------------
   const val MAX_LUMA = 255

   // ----- FrameMean: sample every 4th pixel; a mean needs no more.
   const val MEAN_SAMPLE_STRIDE = 4

   // ----- OnOffSorter / TwoClusterSplit --------------------------------
   // About 0.8 s at 30 fps: long enough to hold a few torch bursts,
   // short enough to follow a slow pan into a brighter part of the room.
   const val SORT_WINDOW_FRAMES = 24
   // Frames needed before any label is trusted.
   const val SORT_MIN_FRAMES = 6
   // Each brightness cluster must hold at least this many frames.
   const val SORT_MIN_CLUSTER_FRAMES = 2
   // Torch-on and torch-off levels must differ by at least this much,
   // otherwise the torch is not reaching the scene and nothing is sorted.
   const val SORT_MIN_GAP_LEVELS = 4f
   // A frame within this share of the gap from a cluster joins it;
   // anything in between was half lit by a rolling shutter: discarded.
   const val SORT_EDGE_BAND = 0.25f
   // Camera2 applies a torch request up to this many frames late.
   const val SORT_MAX_TORCH_LAG_FRAMES = 3
   // Share of each brightness cluster whose recent requests must agree
   // (bright frames after a torch-on request, dim after a torch-off).
   // Below it the split is scene drift, not the torch.
   const val SORT_MIN_AGREEMENT = 0.8f

   // ----- FramePairer: on and off frames further apart than this saw
   // ----- different scenes (hand motion), so they are never subtracted.
   const val PAIR_MAX_GAP_NS = 250_000_000L

   // ----- DiffMap ------------------------------------------------------
   const val DOWNSAMPLE_MIN = 1
   const val DOWNSAMPLE_MAX = 8
   const val DEFAULT_DOWNSAMPLE = 1

   // ----- LocalContrast ------------------------------------------------
   // Robust noise sigma from the median absolute residual (Gaussian).
   const val MAD_TO_SIGMA = 1.4826f

   // ----- BlobFinder ---------------------------------------------------
   // Box radius for the local background a glint must stand out from.
   const val DIFF_BOX_RADIUS = 6
   // A glint must beat its local background by this many levels ...
   const val DIFF_MIN_CONTRAST = 30
   // ... and by this many noise sigmas, whichever is larger.
   const val DIFF_NOISE_SIGMAS = 6f
   // Blobs larger than this are wall glare or a lit surface: dropped.
   const val BLOB_MAX_AREA = 400
   // Cap per frame pair so a frame full of motion edges stays cheap.
   const val BLOB_MAX_COUNT = 64
   // A lens at 0.5-3 m covers from 1 to about 6x6 pixels.
   const val POINT_MIN_AREA = 1
   const val POINT_MAX_AREA = 36
   // Longest/shortest axis ratio; a disc is 1, a hand-motion streak >3.
   const val POINT_MAX_ELONGATION = 2f
   // Share of the bounding box the blob fills; a disc fills about 0.5+.
   const val POINT_MIN_FILL = 0.45f
   // Variance of a single pixel's area, so one-pixel blobs read round.
   const val PIXEL_VARIANCE = 1f / 12f

   // ----- SceneMotion / ProfileShift ----------------------------------
   // A slow turn is about 6 px per frame; SLOW pairs can sit 7 frames
   // apart, so the scene may move about 42 px between them.
   const val MOTION_SEARCH_PX = 48
   // A shift must leave at least this share of the profile overlapping.
   const val MOTION_MIN_OVERLAP_SHARE = 0.5f
   // A profile flatter than this (levels, std) has nothing to follow.
   const val MOTION_MIN_PROFILE_STD = 1f
   // Correlation the best shift must reach to be trusted.
   const val MOTION_MIN_NCC = 0.7f
   // Off frames further apart than this (a pause between bursts) give
   // no motion estimate.
   const val MOTION_MAX_GAP_NS = 500_000_000L

   // ----- TrackTable / BlinkTracker ------------------------------------
   // Tracks are moved by the measured scene motion first, so only the
   // error of that estimate plus hand shake is left: a few pixels.
   const val TRACK_ASSOC_RADIUS_PX = 8f
   // Pairs a track may go unseen in a row before it is forgotten.
   const val TRACK_MAX_MISSES = 6
   const val TRACK_MAX_COUNT = 32
   // Weight of the newest position when a track is seen again.
   const val TRACK_POS_SMOOTHING = 0.5f
   // A track is reported once seen in this many pairs ...
   const val CANDIDATE_MIN_PAIRS = 3
   // ... and seen in at least this share of the pairs since it began.
   const val CANDIDATE_MIN_SCORE = 0.6f

   // ----- StepAsideTest ------------------------------------------------
   // The ring around the glint that describes its object.
   const val STEP_RING_INNER_MIN_PX = 5f
   const val STEP_RING_INNER_SCALE = 3f
   // Wide enough that a chance match on a smooth surface stays rare.
   const val STEP_RING_OUTER_PX = 32f
   const val STEP_RING_MIN_WIDTH_PX = 8f
   // Sample every 2nd ring pixel while searching, every pixel to score.
   const val STEP_SEARCH_STRIDE = 2
   // A hand's width (~10 cm) at 0.5-1.5 m moves the object by up to
   // about 100 px in a 640 px wide frame.
   const val STEP_SEARCH_PX = 96
   // Too few ring pixels in view, or a texture-less ring: cannot judge.
   const val STEP_MIN_RING_PIXELS = 40
   const val STEP_MIN_TEMPLATE_VARIANCE = 9.0
   // Searching back from the match must land within this of the start.
   const val STEP_CONSISTENCY_PX = 2
   // The object must move at least this far after the phone's turn is
   // taken out, or the phone stayed in place and the test proved
   // nothing (10 cm at 3 m is about 17 px).
   const val STEP_MIN_SHIFT_PX = 15f
   // The two moves must differ in direction by at least 45 degrees
   // (sine 0.7). Glare on a rounded edge only slides along the edge; with
   // two such moves of 15 px one of them slides it more than 5 px, past
   // STEP_MAX_DRIFT_PX, whichever way the edge runs.
   const val STEP_MIN_CROSSING = 0.7f
   // A live blinking glint must sit this close to where the glint landed.
   const val STEP_LIVE_RADIUS_PX = 8f
   // NCC below this means the object was not re-found.
   const val STEP_MIN_MATCH = 0.6f
   // How far the glint may sit from its expected spot and still count
   // as pinned to the same point of its object.
   const val STEP_MAX_DRIFT_PX = 4f
   // Where to look for the glint around its expected spot.
   const val STEP_BEFORE_SEARCH_PX = 4
   const val STEP_GLINT_SEARCH_PX = 16
   // A glint must beat the mean of its own close surround by this many
   // levels, so a bright button or screw head is not read as a glint.
   const val STEP_GLINT_MIN_CONTRAST = 40
   // That close surround: an annulus from this multiple of the glint
   // radius (never under the minimum) and at least this wide.
   const val STEP_PEAK_ANNULUS_SCALE = 2f
   const val STEP_PEAK_ANNULUS_MIN_PX = 3f
   const val STEP_PEAK_ANNULUS_MIN_WIDTH_PX = 2f
   // Too few surround pixels in view: the peak cannot be judged.
   const val STEP_PEAK_MIN_SURROUND_PIXELS = 8
   // Pixels this close to the peak form the glint's centroid.
   const val STEP_PEAK_TOLERANCE = 12

   // ----- IrGlowFinderImpl / PointClusters -----------------------------
   const val IR_BOX_RADIUS = 6
   const val IR_MIN_CONTRAST = 25
   const val IR_NOISE_SIGMAS = 6f
   // One LED is a few pixels; a lone hot pixel (area 1) is noise.
   const val IR_LED_MIN_AREA = 2
   const val IR_LED_MAX_AREA = 30
   // LEDs on one camera sit close together around the lens.
   const val IR_CLUSTER_LINK_PX = 20f
   // Night-vision boards carry several LEDs; one dot is not a camera.
   const val IR_MIN_LED_COUNT = 2

   // ----- LockRules ----------------------------------------------------
   const val LOCK_MIN_BLINK_SCORE = 0.7f
   const val LOCK_MIN_BLINK_PAIRS = 4
   // The optional lens model must reach this to add its voice.
   const val MODEL_LENS_SCORE = 0.7f
   // Optical checks a spot must pass to read "lens-like".
   const val LENS_LIKE_MIN_OPTICAL = 2
}
// ===== end VisionConstants =====
