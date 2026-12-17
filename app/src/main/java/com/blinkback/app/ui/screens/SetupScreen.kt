// =======================================================================
// SetupScreen.kt
// First run: find out what this phone can sense before the first sweep
// (camera, torch timing, infrared), and warn about the flashing torch.
// Stateless: draws SetupState and calls SetupActions.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.PosterButton
import com.blinkback.app.ui.components.PosterFrame
import com.blinkback.app.ui.components.RuledPanel
import com.blinkback.app.ui.components.StampKind
import com.blinkback.app.ui.components.StampTag
import com.blinkback.app.ui.components.ToggleRow
import com.blinkback.app.ui.state.IrCheckResult
import com.blinkback.app.ui.state.PermissionStatus
import com.blinkback.app.ui.state.SetupActions
import com.blinkback.app.ui.state.SetupGate
import com.blinkback.app.ui.state.SetupState
import com.blinkback.app.ui.state.SetupWords
import com.blinkback.app.ui.state.StatusTag
import com.blinkback.app.ui.state.TorchTestResult
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The setup screen.
// -----------------------------------------------------------------------
@Composable
fun SetupScreen(state: SetupState, actions: SetupActions) {
   val blockers = SetupGate.blockers(state)
   PosterFrame(kicker = "Setup · offline") {
      Hero()
      CheckStep(
         1, "Camera", SetupWords.camera(state.cameraPermission),
         "Sees the torch glint. Frames never leave this phone.",
         "Allow camera", actions.onAllowCamera,
         state.cameraPermission != PermissionStatus.GRANTED,
      )
      CheckStep(
         2, "Torch test", SetupWords.torch(state.torchTest),
         state.torchNote.ifBlank { "3 seconds: how fast can it blink?" },
         "Run torch test", actions.onRunTorchTest,
         state.torchTest == TorchTestResult.NOT_RUN ||
            state.torchTest == TorchTestResult.FAILED,
      )
      CheckStep(
         3, "Infrared", SetupWords.ir(state.irCheck),
         state.irNote.ifBlank {
            "Point a TV or AC remote at the phone and press a button."
         },
         "Run IR check", actions.onRunIrCheck,
         state.irCheck == IrCheckResult.NOT_RUN ||
            state.irCheck == IrCheckResult.NO_IR,
      )
      FlashWarning(state, actions)
      Blockers(blockers)
      PosterButton(
         "Start sweep", actions.onStart, Modifier.fillMaxWidth(),
         enabled = blockers.isEmpty(),
      )
      PosterButton(
         "Test table", actions.onOpenTestTable, Modifier.fillMaxWidth(),
         kind = ButtonKind.GHOST,
      )
   }
}

// -----------------------------------------------------------------------
// The headline: a new case file, and what the app does in one line.
// -----------------------------------------------------------------------
@Composable
private fun Hero() {
   BasicText(
      "NEW CASE", style = TextStyles.HERO,
      modifier = Modifier.semantics { heading() },
   )
   BasicText(
      "Your torch blinks. A hidden lens blinks back.",
      style = TextStyles.TITLE.copy(color = Palette.RANI),
   )
   BasicText(
      "No internet permission: nothing you scan can leave this phone.",
      style = TextStyles.BODY_DIM,
   )
}

// -----------------------------------------------------------------------
// One numbered capability check on its own paper sheet: status stamp,
// what it does, and while it still needs doing, a button to do it.
// -----------------------------------------------------------------------
@Composable
private fun CheckStep(
   number: Int,
   title: String,
   tag: StatusTag,
   body: String,
   buttonText: String,
   onClick: () -> Unit,
   showButton: Boolean,
) {
   val rule = if (tag.good) Palette.FIROZI else Palette.GENDA
   RuledPanel(rule) {
      BasicText(
         "$number. ${title.uppercase()}", style = TextStyles.PAPER_TITLE,
      )
      StampTag(tag.text, if (tag.good) StampKind.GOOD else StampKind.NOTE)
      BasicText(body, style = TextStyles.PAPER_DIM)
      if (showButton) {
         PosterButton(buttonText, onClick, kind = ButtonKind.GHOST)
      }
   }
}

// -----------------------------------------------------------------------
// The flashing-light warning, read and acknowledged before any sweep,
// with the slow-flash option beside it.
// -----------------------------------------------------------------------
@Composable
private fun FlashWarning(state: SetupState, actions: SetupActions) {
   RuledPanel(rule = Palette.RANI) {
      StampTag("FLASHING LIGHT", StampKind.LENS)
      BasicText(
         "The torch flashes several times a second while you sweep. " +
            "If flashing light affects you, turn on slow flash or ask " +
            "someone else to sweep.",
         style = TextStyles.PAPER_BODY,
      )
      ToggleRow("I have read this", state.flashWarningAcked,
         actions.onFlashWarningAck)
      ToggleRow("Slow flash", state.slowFlash, actions.onSlowFlashChange)
   }
}

// -----------------------------------------------------------------------
// What still blocks the start button, so it is never greyed out
// without a reason.
// -----------------------------------------------------------------------
@Composable
private fun Blockers(blockers: List<String>) {
   if (blockers.isEmpty()) return
   BasicText("STILL NEEDED", style = TextStyles.KICKER)
   for (b in blockers) {
      BasicText("→ $b", style = TextStyles.BODY)
   }
}
// ===== end SetupScreen =====
