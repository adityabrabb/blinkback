// =======================================================================
// AppScreen.kt
// Which screen is showing, carrying that screen's state. The sweep
// controller owns one AppScreen value and the UI only draws it.
// =======================================================================
package com.blinkback.app.ui.state

// -----------------------------------------------------------------------
// One case per screen. Holding the state inside the case means the UI
// can never show a screen with another screen's leftover data.
// -----------------------------------------------------------------------
sealed interface AppScreen {

   // --------------------------------------------------------------------
   // First run: permission, IR check, torch self-test, flash warning.
   // --------------------------------------------------------------------
   data class Setup(val state: SetupState) : AppScreen

   // --------------------------------------------------------------------
   // The guided sweep with the live camera and lock rings.
   // --------------------------------------------------------------------
   data class Sweep(val state: SweepState) : AppScreen

   // --------------------------------------------------------------------
   // The end-of-sweep result. Refer to it as AppScreen.Verdict where
   // core.Verdict is also imported.
   // --------------------------------------------------------------------
   data class Verdict(val state: VerdictState) : AppScreen

   // --------------------------------------------------------------------
   // What to do right after a find.
   // --------------------------------------------------------------------
   data class AfterFind(val state: AfterFindState) : AppScreen

   // --------------------------------------------------------------------
   // The public test table of kill-test runs.
   // --------------------------------------------------------------------
   data class TestTable(val state: TestTableState) : AppScreen
}
// ===== end AppScreen =====
