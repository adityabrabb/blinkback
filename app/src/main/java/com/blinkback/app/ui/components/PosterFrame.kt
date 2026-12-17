// =======================================================================
// PosterFrame.kt
// The page every scrolling screen sits on: kajal ground, one giant
// hand-painted Hindi word bleeding off the right edge like a wall
// poster, a mono masthead, then the screen's own content.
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// A full screen with backdrop word, masthead and scrolling content.
//   backdrop   the Hindi word painted behind (decoration, not read out)
//   kicker     the masthead text after the brand, e.g. "SETUP"
// -----------------------------------------------------------------------
@Composable
fun PosterFrame(
   backdrop: String,
   kicker: String,
   content: @Composable ColumnScope.() -> Unit,
) {
   Box(
      Modifier
         .fillMaxSize()
         .background(Palette.KAJAL)
         .clipToBounds(),
   ) {
      BackdropWord(backdrop)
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
// The brand strip: "BLINKBACK" on haldi, then the screen's kicker.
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
         style = TextStyles.KICKER.copy(color = Palette.KAJAL),
         modifier = Modifier
            .background(Palette.HALDI)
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

// -----------------------------------------------------------------------
// The giant tilted word behind everything. Hidden from TalkBack: it is
// texture, and every screen says the same thing in words.
// -----------------------------------------------------------------------
@Composable
private fun BackdropWord(word: String) {
   BasicText(
      word,
      style = TextStyles.DEVANAGARI_BACKDROP,
      softWrap = false,
      maxLines = 1,
      modifier = Modifier
         .offset(x = Dims.BACKDROP_SHIFT, y = Space.XL)
         .rotate(Dims.BACKDROP_TILT_DEG)
         .clearAndSetSemantics {},
   )
}
// ===== end PosterFrame =====
