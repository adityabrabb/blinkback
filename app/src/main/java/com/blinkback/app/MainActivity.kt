// =======================================================================
// MainActivity.kt
// Single activity; every screen is Compose. The navigation host is
// added once the screens land (ui/).
// =======================================================================
package com.blinkback.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.TypeSize

class MainActivity : ComponentActivity() {

   // --------------------------------------------------------------------
   // Shows the app; the real start screen replaces this placeholder.
   // --------------------------------------------------------------------
   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)
      setContent {
         Box(
            Modifier.fillMaxSize().background(Palette.KAJAL),
            contentAlignment = Alignment.Center,
         ) {
            BasicText(
               "BlinkBack",
               style = TextStyle(color = Palette.HALDI, fontSize = TypeSize.HERO),
            )
         }
      }
   }
}
// ===== end MainActivity =====
