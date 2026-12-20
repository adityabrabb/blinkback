// =======================================================================
// Group.kt
// A rounded white group of rows, the way phone settings are laid out,
// with the row, the line between rows and the heading above a group.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// The white container. Its rows bring their own padding.
// -----------------------------------------------------------------------
@Composable
fun Group(
   modifier: Modifier = Modifier,
   content: @Composable ColumnScope.() -> Unit,
) {
   Column(
      modifier
         .fillMaxWidth()
         .clip(RoundedCornerShape(Dims.GROUP_RADIUS))
         .background(Palette.SURFACE),
      content = content,
   )
}

// -----------------------------------------------------------------------
// A group with one row per item and a line between them.
// -----------------------------------------------------------------------
@Composable
fun <T> GroupOf(items: List<T>, row: @Composable (T) -> Unit) {
   if (items.isEmpty()) return
   Group {
      items.forEachIndexed { i, item ->
         if (i > 0) GroupLine()
         row(item)
      }
   }
}

// -----------------------------------------------------------------------
// The hairline between two rows, inset to the row's text.
// -----------------------------------------------------------------------
@Composable
fun GroupLine() {
   Box(
      Modifier
         .padding(horizontal = Space.M)
         .fillMaxWidth()
         .height(Dims.HAIRLINE)
         .background(Palette.LINE),
   )
}

// -----------------------------------------------------------------------
// One row: a name, its state in words on the right, a soft note under
// them, then any extra content such as a button. titleInk colours the
// name when it is the state itself (a find). A row with no extra content
// is merged, so TalkBack reads it as one sentence.
// -----------------------------------------------------------------------
@Composable
fun GroupRow(
   title: String,
   status: String = "",
   tone: Tone = Tone.PLAIN,
   note: String = "",
   titleInk: Color = Palette.INK,
   extra: (@Composable () -> Unit)? = null,
) {
   Column(
      Modifier
         .fillMaxWidth()
         .semantics(mergeDescendants = extra == null) {}
         .padding(Space.M),
      verticalArrangement = Arrangement.spacedBy(Space.XS),
   ) {
      Row(
         verticalAlignment = Alignment.CenterVertically,
         horizontalArrangement = Arrangement.spacedBy(Space.M),
      ) {
         BasicText(
            title, Modifier.weight(1f), TextStyles.ROW.copy(color = titleInk),
         )
         if (status.isNotBlank()) StatusText(status, tone)
      }
      if (note.isNotBlank()) BasicText(note, style = TextStyles.BODY_SOFT)
      if (extra != null) {
         Box(Modifier.padding(top = Space.S)) { extra() }
      }
   }
}

// -----------------------------------------------------------------------
// The heading above a group, so TalkBack users can jump by section.
// -----------------------------------------------------------------------
@Composable
fun SectionHeading(text: String) {
   BasicText(
      text,
      style = TextStyles.HEADING,
      modifier = Modifier
         .padding(start = Space.S, top = Space.M)
         .semantics { heading() },
   )
}
// ===== end Group =====
