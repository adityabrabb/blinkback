// =======================================================================
// PosterFrame.kt
// The page every scrolling screen sits on: raat ground, the case-file
// masthead (brand chip, screen name, "offline"), then the content.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// A full screen with masthead and scrolling content.
//   kicker     the masthead text after the brand, e.g. "SETUP"
// -----------------------------------------------------------------------
@Composable
fun PosterFrame(
   kicker: String,
   content: @Composable ColumnScope.() -> Unit,
) {
   Box(
      Modifier
         .fillMaxSize()
         .background(Palette.RAAT)
         .clipToBounds(),
   ) {
      Column(
         Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.L, vertical = Space.M),
         verticalArrangement = Arrangement.spacedBy(Space.M),
      ) {
         Masthead(kicker)
         content()
      }
   }
}

// -----------------------------------------------------------------------
// The brand strip: "BLINKBACK" on genda, then the screen's kicker.
// -----------------------------------------------------------------------
@Composable
fun Masthead(kicker: String) {
   Row(
      Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      BasicText(
         "BLINKBACK",
         style = TextStyles.KICKER.copy(color = Palette.RAAT),
         modifier = Modifier
            .background(Palette.GENDA)
            .padding(horizontal = Space.S, vertical = Space.XS),
      )
      BasicText(
         kicker.uppercase(),
         style = TextStyles.KICKER,
         maxLines = 1,
         overflow = TextOverflow.Ellipsis,
         modifier = Modifier.semantics { heading() },
      )
   }
}

// ===== end PosterFrame =====
