// =======================================================================
// SetupScreen.kt
// Home: the drawn room with every place to check, and one button that
// always does the next thing until the sweep can start.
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
import com.blinkback.app.ui.components.RoomView
import com.blinkback.app.ui.components.SectionHeading
import com.blinkback.app.ui.components.ToggleRow
import com.blinkback.app.ui.components.Tone
import com.blinkback.app.ui.state.IrCheckResult
import com.blinkback.app.ui.state.RoomMarks
import com.blinkback.app.ui.state.SetupActions
import com.blinkback.app.ui.state.SetupState
import com.blinkback.app.ui.state.SetupStep
import com.blinkback.app.ui.state.SetupWords
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The home screen.
// -----------------------------------------------------------------------
@Composable
fun SetupScreen(state: SetupState, actions: SetupActions) {
   val places = "${state.places.size} places to check"
   Page(
      title = "Let's check\nyour room",
      subtitle = "$places. Your torch blinks, and a hidden lens blinks back.",
      footer = { NextStep(state, actions) },
   ) {
      RoomView(
         RoomMarks.planned(state.places), "Drawing of a room. $places.",
         Modifier.fillMaxWidth(),
      )
      SectionHeading("Options")
      Options(state, actions)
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
// What to do next and the button that does it. The flashing-light step
// also offers slow flash, so it can be chosen before agreeing.
// -----------------------------------------------------------------------
@Composable
private fun NextStep(state: SetupState, actions: SetupActions) {
   val step = SetupStep.next(state)
   BasicText(
      step.note, Modifier.padding(horizontal = Space.S), TextStyles.BODY,
   )
   if (step == SetupStep.FLASH) {
      Group {
         ToggleRow("Slow flash", state.slowFlash, actions.onSlowFlashChange)
      }
   }
   AppButton(
      step.button, { act(step, actions) }, Modifier.fillMaxWidth(),
      enabled = !step.busy,
   )
}

// -----------------------------------------------------------------------
// The callback for a step's button.
// -----------------------------------------------------------------------
private fun act(step: SetupStep, actions: SetupActions) = when (step) {
   SetupStep.CAMERA, SetupStep.CAMERA_BLOCKED -> actions.onAllowCamera()
   SetupStep.TORCH, SetupStep.TORCH_FAILED -> actions.onRunTorchTest()
   SetupStep.FLASH -> actions.onFlashWarningAck(true)
   SetupStep.READY -> actions.onStart()
   SetupStep.TORCH_RUNNING, SetupStep.IR_RUNNING -> Unit
}

// -----------------------------------------------------------------------
// Things that are never needed to start: the infrared test and the
// gentler flash.
// -----------------------------------------------------------------------
@Composable
private fun Options(state: SetupState, actions: SetupActions) {
   val tag = SetupWords.ir(state.irCheck)
   val canTest = state.irCheck == IrCheckResult.NOT_RUN ||
      state.irCheck == IrCheckResult.NO_IR
   Group {
      GroupRow(
         "Night-vision check", tag.text,
         if (tag.good) Tone.GOOD else Tone.PLAIN,
         state.irNote.ifBlank {
            "Finds which camera sees infrared. Point a TV or AC remote at " +
               "the phone and press a button."
         },
         extra = if (!canTest) null else {
            {
               AppButton(
                  "Test with a remote", actions.onRunIrCheck,
                  kind = ButtonKind.QUIET,
               )
            }
         },
      )
      GroupLine()
      ToggleRow("Slow flash", state.slowFlash, actions.onSlowFlashChange)
   }
}
// ===== end SetupScreen =====
