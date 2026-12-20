// =======================================================================
// ScreenA11yTest.kt
// Screens on a real Compose tree: every tap target is at least
// Space.TOUCH_MIN tall, rings are described in words, the verdict never
// says "safe", a lens-like glint never offers the danger button, and
// taps reach the controller's callbacks.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.blinkback.app.ui.FakeScreens
import com.blinkback.app.ui.FakeStates
import com.blinkback.app.ui.state.AfterFindActions
import com.blinkback.app.ui.state.SetupActions
import com.blinkback.app.ui.state.SweepActions
import com.blinkback.app.ui.state.TestTableActions
import com.blinkback.app.ui.state.VerdictActions
import com.blinkback.app.ui.theme.Space
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val WHAT_NEXT = "What to do now"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi", sdk = [34])
class ScreenA11yTest {

   @get:Rule
   val rule = createComposeRule()

   // --------------------------------------------------------------------
   // Sets the content and checks every clickable node's height.
   // --------------------------------------------------------------------
   private fun assertTargets(content: @Composable () -> Unit) {
      rule.setContent(content)
      val nodes = rule.onAllNodes(hasClickAction())
      val count = nodes.fetchSemanticsNodes().size
      assert(count > 0) { "screen has no tap targets" }
      for (i in 0 until count) {
         nodes[i].assertHeightIsAtLeast(Space.TOUCH_MIN)
      }
   }

   @Test
   fun setupTargets() = assertTargets {
      SetupScreen(FakeStates.setupFresh(), SetupActions())
   }

   @Test
   fun sweepTargets() = assertTargets {
      SweepScreen(FakeStates.sweepLocked(), SweepActions()) {}
   }

   @Test
   fun verdictTargets() = assertTargets {
      VerdictScreen(FakeScreens.verdictFound(), VerdictActions())
   }

   @Test
   fun afterFindTargets() = assertTargets {
      AfterFindScreen(FakeScreens.afterFind(), AfterFindActions())
   }

   @Test
   fun testTableTargets() = assertTargets {
      TestTableScreen(FakeScreens.testTable(), TestTableActions())
   }

   // --------------------------------------------------------------------
   // Each drawn ring has a description naming its level and place.
   // --------------------------------------------------------------------
   @Test
   fun ringsAreDescribed() {
      rule.setContent {
         SweepScreen(FakeStates.sweepLocked(), SweepActions()) {}
      }
      rule.onAllNodesWithContentDescription("Camera confirmed at", true)
         .assertCountEquals(1)
      rule.onAllNodesWithContentDescription("Camera lens at upper right", true)
         .assertCountEquals(1)
      rule.onAllNodesWithContentDescription("Check by hand at", true)
         .assertCountEquals(1)
   }

   // --------------------------------------------------------------------
   // The no-find verdict never shows the word "safe".
   // --------------------------------------------------------------------
   @Test
   fun verdictNeverSaysSafe() {
      rule.setContent {
         VerdictScreen(FakeScreens.verdictNone(), VerdictActions())
      }
      rule.onAllNodesWithText("safe", substring = true, ignoreCase = true)
         .assertCountEquals(0)
      rule.onNodeWithText("No camera found in the 5 spots you swept")
         .assertExists()
   }

   // --------------------------------------------------------------------
   // A camera find offers the danger "What to do now" button; a sweep
   // whose only find is lens-like does not, since a lens-like glint is
   // not a camera and must not send the user to police or helplines.
   // --------------------------------------------------------------------
   @Test
   fun dangerButtonOnlyForCamera() {
      var state by mutableStateOf(FakeScreens.verdictFound())
      rule.setContent { VerdictScreen(state, VerdictActions()) }
      rule.onAllNodesWithText(WHAT_NEXT).assertCountEquals(1)
      state = FakeScreens.verdictLensLike()
      rule.waitForIdle()
      rule.onAllNodesWithText(WHAT_NEXT).assertCountEquals(0)
      rule.onNodeWithText("slid when you stepped aside", substring = true)
         .assertExists()
   }

   // --------------------------------------------------------------------
   // The call buttons reach the controller, one tap each.
   // --------------------------------------------------------------------
   @Test
   fun callButtonsFireCallbacks() {
      val calls = mutableListOf<String>()
      val actions = AfterFindActions(
         onCall112 = { calls += "112" },
         onCall181 = { calls += "181" },
      )
      rule.setContent { AfterFindScreen(FakeScreens.afterFind(), actions) }
      rule.onNodeWithContentDescription("Call 112, emergency").performClick()
      rule.onNodeWithContentDescription("Call 181, women helpline")
         .performScrollTo().performClick()
      assertEquals(listOf("112", "181"), calls)
   }

   // --------------------------------------------------------------------
   // The one button asks for the camera first, and only starts the sweep
   // once every step is done.
   // --------------------------------------------------------------------
   @Test
   fun oneButtonDoesTheNextThing() {
      val taps = mutableListOf<String>()
      val actions = SetupActions(
         onAllowCamera = { taps += "camera" },
         onStart = { taps += "start" },
      )
      var state by mutableStateOf(FakeStates.setupFresh())
      rule.setContent { SetupScreen(state, actions) }
      rule.onAllNodesWithText("Start").assertCountEquals(0)
      rule.onNodeWithText("Allow camera").performClick()
      state = FakeStates.setupReady()
      rule.waitForIdle()
      rule.onNodeWithText("Start").performClick()
      assertEquals(listOf("camera", "start"), taps)
   }
}
// ===== end ScreenA11yTest =====
