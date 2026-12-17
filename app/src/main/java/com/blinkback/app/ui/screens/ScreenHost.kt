// =======================================================================
// ScreenHost.kt
// The one entry point the controller calls: draws whichever screen the
// AppScreen value names, with that screen's callbacks.
// =======================================================================
package com.blinkback.app.ui.screens

import androidx.compose.runtime.Composable
import com.blinkback.app.ui.state.AppScreen
import com.blinkback.app.ui.state.UiActions

// -----------------------------------------------------------------------
// Draws the current screen.
//   preview   the live camera view, used only by the sweep screen
// -----------------------------------------------------------------------
@Composable
fun ScreenHost(
   screen: AppScreen,
   actions: UiActions,
   preview: @Composable () -> Unit,
) {
   when (screen) {
      is AppScreen.Setup -> SetupScreen(screen.state, actions.setup)
      is AppScreen.Sweep ->
         SweepScreen(screen.state, actions.sweep, preview)
      is AppScreen.Verdict -> VerdictScreen(screen.state, actions.verdict)
      is AppScreen.AfterFind ->
         AfterFindScreen(screen.state, actions.afterFind)
      is AppScreen.TestTable ->
         TestTableScreen(screen.state, actions.testTable)
   }
}
// ===== end ScreenHost =====
