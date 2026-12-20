// =======================================================================
// SetupState.kt
// What the first-run setup screen shows: what this phone can sense and
// whether the user has read the flashing-light warning.
// =======================================================================
package com.blinkback.app.ui.state

import com.blinkback.app.core.RoomKind
import com.blinkback.app.core.Spot
import com.blinkback.app.sweep.RoomPlans

// -----------------------------------------------------------------------
// Camera permission as the controller last saw it. DENIED is kept apart
// from NOT_ASKED so the screen can explain instead of asking again.
// -----------------------------------------------------------------------
enum class PermissionStatus { NOT_ASKED, GRANTED, DENIED }

// -----------------------------------------------------------------------
// The TV-remote test: does any camera on this phone see infrared? Many
// main cameras have IR-cut filters, so NO_IR is common and honest.
// -----------------------------------------------------------------------
enum class IrCheckResult { NOT_RUN, RUNNING, SEES_IR, NO_IR }

// -----------------------------------------------------------------------
// The 3-second torch self-test. SLOW means the torch cannot strobe
// smoothly, so the sweep falls back to a hold-still blink per spot.
// -----------------------------------------------------------------------
enum class TorchTestResult { NOT_RUN, RUNNING, PASSED, SLOW, FAILED }

// -----------------------------------------------------------------------
//   cameraPermission     current camera permission
//   irCheck              result of the TV-remote IR test
//   irNote               plain words, e.g. "Selfie camera sees IR"
//   torchTest            result of the torch self-test
//   torchNote            plain words, e.g. "Torch blinks 8 times a second"
//   flashWarningAcked    user has read the flashing-light warning
//   slowFlash            gentler, slower torch blinking is on
//   places               the places the sweep will visit
// -----------------------------------------------------------------------
data class SetupState(
   val cameraPermission: PermissionStatus = PermissionStatus.NOT_ASKED,
   val irCheck: IrCheckResult = IrCheckResult.NOT_RUN,
   val irNote: String = "",
   val torchTest: TorchTestResult = TorchTestResult.NOT_RUN,
   val torchNote: String = "",
   val flashWarningAcked: Boolean = false,
   val slowFlash: Boolean = false,
   val places: List<Spot> = RoomPlans.forRoom(RoomKind.HOTEL_ROOM)
      .map { it.spot },
)
// ===== end SetupState =====
