// =======================================================================
// SetupWords.kt
// Status tags for the setup rows, as words, plus whether each status is
// good news. The screen picks a stamp colour from isGood, but the word
// always says the status on its own.
// =======================================================================
package com.blinkback.app.ui.state

// -----------------------------------------------------------------------
// One status: its tag word and whether it is good news.
// -----------------------------------------------------------------------
data class StatusTag(val text: String, val good: Boolean)

// -----------------------------------------------------------------------
// Pure status-to-words maps for the setup screen.
// -----------------------------------------------------------------------
object SetupWords {

   // --------------------------------------------------------------------
   // Camera permission tag.
   // --------------------------------------------------------------------
   fun camera(status: PermissionStatus): StatusTag = when (status) {
      PermissionStatus.GRANTED -> StatusTag("Allowed", good = true)
      PermissionStatus.NOT_ASKED -> StatusTag("Needed", good = false)
      PermissionStatus.DENIED -> StatusTag("Blocked", good = false)
   }

   // --------------------------------------------------------------------
   // Torch self-test tag. SLOW is good enough: the sweep blinks once a
   // second per spot instead.
   // --------------------------------------------------------------------
   fun torch(result: TorchTestResult): StatusTag = when (result) {
      TorchTestResult.NOT_RUN -> StatusTag("Not run", good = false)
      TorchTestResult.RUNNING -> StatusTag("Testing…", good = false)
      TorchTestResult.PASSED -> StatusTag("Passed", good = true)
      TorchTestResult.SLOW -> StatusTag("Passed, slow torch", good = true)
      TorchTestResult.FAILED -> StatusTag("No light seen", good = false)
   }

   // --------------------------------------------------------------------
   // IR check tag. NO_IR is not a failure: it means the IR check will be
   // listed as skipped, never counted as clear.
   // --------------------------------------------------------------------
   fun ir(result: IrCheckResult): StatusTag = when (result) {
      IrCheckResult.NOT_RUN -> StatusTag("Not run", good = false)
      IrCheckResult.RUNNING -> StatusTag("Looking…", good = false)
      IrCheckResult.SEES_IR -> StatusTag("Sees infrared", good = true)
      IrCheckResult.NO_IR -> StatusTag("Skipped", good = false)
   }
}
// ===== end SetupWords =====
