// =======================================================================
// Page.kt
// The page every reading screen sits on: a plain title, scrolling
// content, and an optional footer that keeps the main button in reach.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// A full screen.
//   title, subtitle   what this screen is; read out when it opens
//   titleColor        red only when the title reports a camera
//   footer            stays on screen while the content scrolls
// -----------------------------------------------------------------------
@Composable
fun Page(
   title: String,
   subtitle: String,
   titleColor: Color = Palette.INK,
   footer: (@Composable ColumnScope.() -> Unit)? = null,
   content: @Composable ColumnScope.() -> Unit,
) {
   Column(
      Modifier
         .fillMaxSize()
         .background(Palette.GROUND)
         .systemBarsPadding(),
   ) {
      Column(
         Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(start = Space.M, end = Space.M, bottom = Space.L),
         verticalArrangement = Arrangement.spacedBy(Space.M),
      ) {
         PageTitle(title, subtitle, titleColor)
         content()
      }
      if (footer != null) {
         Box(
            Modifier
               .fillMaxWidth()
               .height(Dims.HAIRLINE)
               .background(Palette.LINE),
         )
         Column(
            Modifier
               .fillMaxWidth()
               .padding(horizontal = Space.M, vertical = Space.S),
            verticalArrangement = Arrangement.spacedBy(Space.S),
            content = footer,
         )
      }
   }
}

// -----------------------------------------------------------------------
// The title and the sentence under it, indented to line up with the
// text inside the groups below.
// -----------------------------------------------------------------------
@Composable
private fun PageTitle(title: String, subtitle: String, color: Color) {
   Column(
      Modifier.padding(start = Space.S, end = Space.S, top = Space.L),
      verticalArrangement = Arrangement.spacedBy(Space.S),
   ) {
      BasicText(
         title,
         style = TextStyles.TITLE.copy(color = color),
         modifier = Modifier.semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
         },
      )
      if (subtitle.isNotBlank()) {
         BasicText(subtitle, style = TextStyles.BODY_SOFT)
      }
   }
}
// ===== end Page =====
