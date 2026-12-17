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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.NumberedStep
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
   PosterFrame(backdrop = "नज़र", kicker = "Setup · offline") {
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
// The headline: what the app does, in seven words.
// -----------------------------------------------------------------------
@Composable
private fun Hero() {
   BasicText(
      buildAnnotatedString {
         append("Your torch.\nTheir lens.\n")
         withStyle(SpanStyle(color = Palette.HALDI)) {
            append("It blinks back.")
         }
      },
      style = TextStyles.HERO,
   )
   BasicText(
      "No internet permission: nothing you scan can leave this phone.",
      style = TextStyles.BODY_DIM,
   )
}

// -----------------------------------------------------------------------
// One numbered capability check with its status stamp and, while it
// still needs doing, a button to do it.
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
   NumberedStep(number) {
      BasicText(title, style = TextStyles.TITLE)
      StampTag(
         tag.text,
         if (tag.good) StampKind.HALDI else StampKind.OUTLINE,
      )
      BasicText(body, style = TextStyles.BODY_DIM)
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
   RuledPanel(rule = Palette.SINDOOR) {
      StampTag("FLASHING LIGHT", StampKind.SINDOOR)
      BasicText(
         "The torch flashes several times a second while you sweep. " +
            "If flashing light affects you, turn on slow flash or ask " +
            "someone else to sweep.",
         style = TextStyles.BODY,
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
