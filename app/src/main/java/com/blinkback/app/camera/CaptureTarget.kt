// =======================================================================
// CaptureTarget.kt
// The capture session as the capture loop sees it: what to repeat,
// what to capture once, and plain request descriptions. No Android
// types, so the settle -> lock -> idle sequence is unit-tested with a
// fake target; SessionCaptureTarget is the Camera2 side.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// One capture request in plain terms; the factory turns it into Camera2.
//   settings      exposure plan for the request
//   locked        auto controls held (after settling)
//   torch         FLASH_MODE_TORCH for this frame, else OFF
//   triggerFocus  one-shot autofocus lock trigger (single capture only)
// -----------------------------------------------------------------------
data class RequestSpec(
   val settings: ExposureSettings,
   val locked: Boolean,
   val torch: Boolean,
   val triggerFocus: Boolean = false,
)

// -----------------------------------------------------------------------
// Session calls the loop needs. Each returns false instead of throwing
// when the session or device was closed or refused the request.
// -----------------------------------------------------------------------
interface CaptureTarget {
   fun repeat(spec: RequestSpec): Boolean
   fun repeatBurst(specs: List<RequestSpec>): Boolean
   fun captureOnce(spec: RequestSpec): Boolean
   fun stopRepeating()
}

// -----------------------------------------------------------------------
// What each capture result says about the auto controls. A control
// that reports no state counts as settled (LEGACY devices may not
// report it; the settle timeout still bounds the wait).
// -----------------------------------------------------------------------
fun interface AutoStateListener {
   fun onAutoState(aeSettled: Boolean, awbSettled: Boolean)
}
// ===== end CaptureTarget =====
