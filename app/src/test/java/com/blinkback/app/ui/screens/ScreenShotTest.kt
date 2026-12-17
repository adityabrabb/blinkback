// =======================================================================
// ScreenShotTest.kt
// Draws every screen with realistic fake states on a 360 x 800 dp
// phone and saves PNGs to the folder in system property shots.dir.
// The *_full shots use a tall screen so the whole scroll can be
// reviewed in one picture.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.blinkback.app.ui.FakeScreens
import com.blinkback.app.ui.FakeStates
import com.blinkback.app.ui.state.AfterFindActions
import com.blinkback.app.ui.state.SetupActions
import com.blinkback.app.ui.state.SweepActions
import com.blinkback.app.ui.state.TestTableActions
import com.blinkback.app.ui.state.VerdictActions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private const val PHONE = "w360dp-h800dp-xxhdpi"
private const val TALL = "w360dp-h2000dp-xxhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE, sdk = [34])
class ScreenShotTest {

   @get:Rule
   val rule = createComposeRule()

   // --------------------------------------------------------------------
   // Sets the content and saves it as <name>.png in shots.dir.
   // --------------------------------------------------------------------
   private fun shoot(name: String, content: @Composable () -> Unit) {
      val dir = System.getProperty("shots.dir") ?: "build/shots"
      File(dir).mkdirs()
      rule.setContent(content)
      rule.onRoot().captureRoboImage(File(dir, "$name.png").path)
   }

   @Test
   fun setupFresh() = shoot("setup_fresh") {
      SetupScreen(FakeStates.setupFresh(), SetupActions())
   }

   @Test
   @Config(qualifiers = TALL)
   fun setupReadyFull() = shoot("setup_ready_full") {
      SetupScreen(FakeStates.setupReady(), SetupActions())
   }

   @Test
   fun sweep() = shoot("sweep") {
      SweepScreen(FakeStates.sweepLocked(), SweepActions()) {
         FakeCameraFeed()
      }
   }

   @Test
   fun verdictFound() = shoot("verdict_found") {
      VerdictScreen(FakeScreens.verdictFound(), VerdictActions())
   }

   @Test
   @Config(qualifiers = TALL)
   fun verdictFoundFull() = shoot("verdict_found_full") {
      VerdictScreen(FakeScreens.verdictFound(), VerdictActions())
   }

   @Test
   fun verdictNone() = shoot("verdict_none") {
      VerdictScreen(FakeScreens.verdictNone(), VerdictActions())
   }

   @Test
   fun afterFind() = shoot("after_find") {
      AfterFindScreen(FakeScreens.afterFind(), AfterFindActions())
   }

   @Test
   @Config(qualifiers = TALL)
   fun afterFindFull() = shoot("after_find_full") {
      AfterFindScreen(FakeScreens.afterFind(), AfterFindActions())
   }

   @Test
   fun testTable() = shoot("test_table") {
      TestTableScreen(FakeScreens.testTable(), TestTableActions())
   }

   @Test
   @Config(qualifiers = TALL)
   fun testTableFull() = shoot("test_table_full") {
      TestTableScreen(FakeScreens.testTable(), TestTableActions())
   }
}
// ===== end ScreenShotTest =====
