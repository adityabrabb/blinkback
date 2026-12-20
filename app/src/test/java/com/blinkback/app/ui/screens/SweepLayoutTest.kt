// =======================================================================
// SweepLayoutTest.kt
// The sweep screen's geometry on a real Compose tree: rings land on
// the right point of the drawn preview when the preview box and the
// camera frame differ in shape, and at double font size the panel
// stays capped so the preview survives and Finish is still on screen.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.blinkback.app.core.LockLevel
import com.blinkback.app.ui.FakeStates
import com.blinkback.app.ui.state.CandidateOverlay
import com.blinkback.app.ui.state.SweepActions
import com.blinkback.app.ui.state.SweepState
import com.blinkback.app.ui.theme.Dims
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PREVIEW = "preview"
private const val TOL_DP = 1f
private const val BIG_FONT = 2f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi", sdk = [34])
class SweepLayoutTest {

   @get:Rule
   val rule = createComposeRule()

   // --------------------------------------------------------------------
   // Draws the sweep with a tagged stand-in preview at a font scale.
   // --------------------------------------------------------------------
   private fun show(state: SweepState, fontScale: Float = 1f) {
      rule.setContent {
         val density = LocalDensity.current.density
         CompositionLocalProvider(
            LocalDensity provides Density(density, fontScale),
         ) {
            SweepScreen(state, SweepActions()) { Preview() }
         }
      }
   }

   // --------------------------------------------------------------------
   // A blank preview that fills its slot, tagged so its bounds can be
   // read back.
   // --------------------------------------------------------------------
   @Composable
   private fun Preview() = Box(Modifier.fillMaxSize().testTag(PREVIEW))

   // --------------------------------------------------------------------
   // One locked ring at (x, y) in a frame of the given shape.
   // --------------------------------------------------------------------
   private fun oneRing(x: Float, y: Float, aspect: Float): SweepState =
      FakeStates.sweepLocked().copy(
         overlays = listOf(CandidateOverlay(1, x, y, LockLevel.LOCKED)),
         previewAspect = aspect,
      )

   // --------------------------------------------------------------------
   // The preview takes the frame's shape, not the leftover box's, and
   // the ring centre sits at (0.5, 0.1) of that drawn preview.
   // --------------------------------------------------------------------
   private fun assertRingOnPoint(aspect: Float) {
      show(oneRing(0.5f, 0.1f, aspect))
      val frame = rule.onNodeWithTag(PREVIEW).getUnclippedBoundsInRoot()
      val ring = rule.onNodeWithContentDescription("Camera lens at", true)
         .getUnclippedBoundsInRoot()
      assertEquals(aspect, frame.width / frame.height, 0.01f)
      val cx = (ring.left + ring.right) / 2
      val cy = (ring.top + ring.bottom) / 2
      val wantX = frame.left + frame.width * 0.5f
      val wantY = frame.top + frame.height * 0.1f
      assertEquals(wantX.value, cx.value, TOL_DP)
      assertEquals(wantY.value, cy.value, TOL_DP)
   }

   @Test
   fun ringOnPointInUpright43Frame() = assertRingOnPoint(3f / 4f)

   @Test
   fun ringOnPointInUpright169Frame() = assertRingOnPoint(9f / 16f)

   @Test
   fun ringOnPointInLandscapeFrame() = assertRingOnPoint(4f / 3f)

   // --------------------------------------------------------------------
   // At 200% font size with the longest hint showing, Skip and Finish
   // are on screen and the preview keeps at least the screen share the
   // panel cap leaves it.
   // --------------------------------------------------------------------
   @Test
   fun finishOnScreenAtDoubleFont() {
      show(FakeStates.sweepLocked(), BIG_FONT)
      rule.onNodeWithText("Finish").assertIsDisplayed()
      rule.onNodeWithText("Skip spot").assertIsDisplayed()
      val screen = rule.onRoot().getUnclippedBoundsInRoot().height
      val preview = rule.onNodeWithTag(PREVIEW)
         .getUnclippedBoundsInRoot().height
      val floor = screen * (1f - Dims.SWEEP_PANEL_MAX)
      assertTrue(
         "preview $preview under $floor",
         preview.value >= floor.value - TOL_DP,
      )
   }
}
// ===== end SweepLayoutTest =====
