// =======================================================================
// Panels.kt
// The building blocks every scrolling screen shares: a chuna paper
// card with a coloured rule (the case-file sheet), and a section
// heading. Text inside a card uses the TextStyles.PAPER_* styles.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// A paper card with a coloured rule down its left edge, like a tabbed
// file sheet. The rule colour marks the kind of content; the text
// inside always says it too.
// -----------------------------------------------------------------------
@Composable
fun RuledPanel(
   rule: Color,
   modifier: Modifier = Modifier,
   content: @Composable ColumnScope.() -> Unit,
) {
   Row(
      modifier
         .fillMaxWidth()
         .height(IntrinsicSize.Min)
         .background(Palette.CHUNA),
   ) {
      Box(Modifier.width(Dims.RULE).fillMaxHeight().background(rule))
      Column(
         Modifier.padding(Space.M),
         verticalArrangement = Arrangement.spacedBy(Space.S),
         content = content,
      )
   }
}

// -----------------------------------------------------------------------
// A section heading: mono caps with a genda underline block, marked as
// a heading so TalkBack users can jump between sections.
// -----------------------------------------------------------------------
@Composable
fun SectionHeading(text: String) {
   Column(Modifier.padding(top = Space.S)) {
      BasicText(
         text.uppercase(),
         style = TextStyles.KICKER,
         modifier = Modifier.semantics { heading() },
      )
      Box(
         Modifier
            .padding(top = Space.XS)
            .width(Space.XL)
            .height(Dims.BORDER)
            .background(Palette.GENDA),
      )
   }
}
// ===== end Panels =====
