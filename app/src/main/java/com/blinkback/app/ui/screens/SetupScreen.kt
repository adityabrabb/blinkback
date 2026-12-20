// =======================================================================
// SetupScreen.kt
// Before a sweep: find out what this phone can sense (camera, torch
// timing, infrared), and warn about the flashing torch.
// Stateless: draws SetupState and calls SetupActions.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blinkback.app.ui.components.AppButton
import com.blinkback.app.ui.components.ButtonKind
import com.blinkback.app.ui.components.Group
import com.blinkback.app.ui.components.GroupLine
import com.blinkback.app.ui.components.GroupRow
import com.blinkback.app.ui.components.Page
import com.blinkback.app.ui.components.SectionHeading
import com.blinkback.app.ui.components.ToggleRow
import com.blinkback.app.ui.components.Tone
import com.blinkback.app.ui.state.IrCheckResult
import com.blinkback.app.ui.state.PermissionStatus
import com.blinkback.app.ui.state.SetupActions
import com.blinkback.app.ui.state.SetupGate
import com.blinkback.app.ui.state.SetupState
import com.blinkback.app.ui.state.SetupWords
import com.blinkback.app.ui.state.StatusTag
import com.blinkback.app.ui.state.TorchTestResult
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The setup screen. Start stays in reach at the bottom, with the next
// thing it is waiting for written above it.
// -----------------------------------------------------------------------
@Composable
fun SetupScreen(state: SetupState, actions: SetupActions) {
   val blockers = SetupGate.blockers(state)
   Page(
      title = "BlinkBack",
      subtitle = "Your torch blinks. A hidden lens blinks back.",
      footer = {
         if (blockers.isNotEmpty()) {
            BasicText(
               "Next: ${blockers.first()}",
               Modifier.padding(horizontal = Space.S),
               TextStyles.BODY_SOFT,
            )
         }
         AppButton(
            "Start sweep", actions.onStart, Modifier.fillMaxWidth(),
            enabled = blockers.isEmpty(),
         )
      },
   ) {
      PhoneChecks(state, actions)
      SectionHeading("Flashing light")
      FlashWarning(state, actions)
      BasicText(
         "BlinkBack has no internet permission. What you scan stays on " +
            "this phone.",
         Modifier.padding(horizontal = Space.S),
         TextStyles.BODY_SOFT,
      )
      AppButton(
         "See test results", actions.onOpenTestTable,
         Modifier.fillMaxWidth(), ButtonKind.QUIET,
      )
   }
}

// -----------------------------------------------------------------------
// The three things to find out about this phone.
// -----------------------------------------------------------------------
@Composable
private fun PhoneChecks(state: SetupState, actions: SetupActions) {
   Group {
      CheckRow(
         "Camera", SetupWords.camera(state.cameraPermission),
         "Looks for the glint of a lens.",
         "Allow camera", actions.onAllowCamera,
         state.cameraPermission != PermissionStatus.GRANTED,
      )
      GroupLine()
      CheckRow(
         "Torch", SetupWords.torch(state.torchTest),
         state.torchNote.ifBlank {
            "Point the phone at something nearby. Takes 3 seconds."
         },
         "Test torch", actions.onRunTorchTest,
         state.torchTest == TorchTestResult.NOT_RUN ||
            state.torchTest == TorchTestResult.FAILED,
      )
      GroupLine()
      CheckRow(
         "Infrared (optional)", SetupWords.ir(state.irCheck),
         state.irNote.ifBlank {
            "Point a TV or AC remote at the phone and press a button."
         },
         "Test infrared", actions.onRunIrCheck,
         state.irCheck == IrCheckResult.NOT_RUN ||
            state.irCheck == IrCheckResult.NO_IR,
      )
   }
}

// -----------------------------------------------------------------------
// One check: its state, what it does, and while it still needs doing,
// a button to do it.
// -----------------------------------------------------------------------
@Composable
private fun CheckRow(
   title: String,
   tag: StatusTag,
   note: String,
   buttonText: String,
   onClick: () -> Unit,
   showButton: Boolean,
) {
   val tone = if (tag.good) Tone.GOOD else Tone.PLAIN
   val button: (@Composable () -> Unit)? = if (!showButton) null else {
      { AppButton(buttonText, onClick, kind = ButtonKind.QUIET) }
   }
   GroupRow(title, tag.text, tone, note, extra = button)
}

// -----------------------------------------------------------------------
// The flashing-light warning, read and acknowledged before any sweep,
// with the slow-flash option beside it.
// -----------------------------------------------------------------------
@Composable
private fun FlashWarning(state: SetupState, actions: SetupActions) {
   Group {
      BasicText(
         "The torch flashes several times a second while you sweep. " +
            "If flashing light affects you, turn on slow flash or ask " +
            "someone else to sweep.",
         Modifier.padding(Space.M),
         TextStyles.BODY,
      )
      GroupLine()
      ToggleRow("I have read this", state.flashWarningAcked,
         actions.onFlashWarningAck)
      GroupLine()
      ToggleRow("Slow flash", state.slowFlash, actions.onSlowFlashChange)
   }
}
// ===== end SetupScreen =====
