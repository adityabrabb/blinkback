// =======================================================================
// MainActivity.kt
// Single activity. Asks for permissions, hosts the camera preview, and
// routes every button to the SweepController or to Android (dialler,
// share sheet, text viewer). Every screen is Compose (ui/screens).
// =======================================================================
package com.blinkback.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.blinkback.app.camera.CameraConstants
import com.blinkback.app.flow.FlowConstants
import com.blinkback.app.flow.SweepController
import com.blinkback.app.flow.TestLabel
import com.blinkback.app.ui.screens.ScreenHost
import com.blinkback.app.ui.state.AfterFindActions
import com.blinkback.app.ui.state.AppScreen
import com.blinkback.app.ui.state.SetupActions
import com.blinkback.app.ui.state.SweepActions
import com.blinkback.app.ui.state.TestTableActions
import com.blinkback.app.ui.state.UiActions
import com.blinkback.app.ui.state.VerdictActions

class MainActivity : ComponentActivity() {
   private lateinit var flow: SweepController
   private val intents = AppIntents(this)

   private val askPermissions = registerForActivityResult(
      ActivityResultContracts.RequestMultiplePermissions(),
   ) { result ->
      flow.setupActions.onCameraPermission(
         result[Manifest.permission.CAMERA] == true,
      )
   }

   // --------------------------------------------------------------------
   // Builds the controller and shows whichever screen it is on.
   // --------------------------------------------------------------------
   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)
      flow = SweepController(this, lifecycleScope)
      flow.label = TestLabel.parse(
         intent.getStringExtra(TestLabel.EXTRA_TARGET),
         intent.getStringExtra(TestLabel.EXTRA_DISTANCE),
         intent.getStringExtra(TestLabel.EXTRA_LIGHT),
      )
      // ----- Permission granted earlier: setup shows it straight away.
      val granted = checkSelfPermission(Manifest.permission.CAMERA)
      if (granted == PackageManager.PERMISSION_GRANTED) {
         flow.setupActions.onCameraPermission(true)
      }
      val actions = actions()
      setContent {
         val screen by flow.screen.collectAsState()
         LaunchedEffect(screen is AppScreen.Sweep) {
            showBarsOver(dark = screen is AppScreen.Sweep)
         }
         ScreenHost(screen, actions) { CameraPreview() }
      }
   }

   // --------------------------------------------------------------------
   // Draws behind the system bars, with icons that read on the page: light
   // icons over the dark sweep, dark icons over every other screen.
   // --------------------------------------------------------------------
   private fun showBarsOver(dark: Boolean) {
      val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
      else SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY)
      enableEdgeToEdge(style, style)
   }

   // Leaving the screen stops the camera and the torch.
   override fun onStop() {
      super.onStop()
      flow.stop()
   }

   // --------------------------------------------------------------------
   // Every button on every screen.
   // --------------------------------------------------------------------
   private fun actions(): UiActions {
      val setup = flow.setupActions
      return UiActions(
         setup = SetupActions(
            onAllowCamera = { askPermissions.launch(permissions()) },
            onRunIrCheck = { setup.runIrCheck(lifecycleScope) },
            onRunTorchTest = { setup.runTorchTest(lifecycleScope) },
            onFlashWarningAck = setup::onFlashWarningAck,
            onSlowFlashChange = setup::onSlowFlashChange,
            onStart = flow::startSweep,
            onOpenTestTable = flow::showTestTable,
         ),
         sweep = SweepActions(
            onSkipSpot = flow::skipSpot,
            onFinish = flow::finishEarly,
         ),
         verdict = VerdictActions(
            onWhatNext = flow::showAfterFind,
            onSweepAgain = flow::showSetup,
         ),
         afterFind = AfterFindActions(
            onCall112 = { intents.dial(FlowConstants.EMERGENCY_NUMBER) },
            onCall181 = { intents.dial(FlowConstants.WOMEN_HELPLINE) },
            onShareEvidence = { intents.share(flow.evidenceFiles()) },
            onViewComplaint = { flow.complaintFile()?.let(intents::view) },
            onBack = flow::showVerdict,
         ),
         testTable = TestTableActions(onBack = flow::showSetup),
      )
   }

   // --------------------------------------------------------------------
   // Camera plus the radio permissions this Android version needs.
   // --------------------------------------------------------------------
   private fun permissions(): Array<String> = buildList {
      add(Manifest.permission.CAMERA)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
         add(Manifest.permission.NEARBY_WIFI_DEVICES)
      } else {
         add(Manifest.permission.ACCESS_FINE_LOCATION)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
         add(Manifest.permission.BLUETOOTH_SCAN)
      }
   }.toTypedArray()

   // --------------------------------------------------------------------
   // The live preview: a SurfaceView sized to the analysis frame, so the
   // lock rings drawn over it line up.
   // --------------------------------------------------------------------
   @androidx.compose.runtime.Composable
   private fun CameraPreview() {
      AndroidView(
         modifier = Modifier.fillMaxSize(),
         factory = { ctx ->
            SurfaceView(ctx).apply {
               holder.setFixedSize(
                  CameraConstants.TARGET_WIDTH, CameraConstants.TARGET_HEIGHT,
               )
               holder.addCallback(PreviewCallback())
            }
         },
      )
   }

   private inner class PreviewCallback : SurfaceHolder.Callback {
      override fun surfaceCreated(h: SurfaceHolder) =
         flow.setPreview(h.surface)
      override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, ht: Int) =
         Unit
      override fun surfaceDestroyed(h: SurfaceHolder) = flow.setPreview(null)
   }
}
// ===== end MainActivity =====
