// =======================================================================
// RingOverlay.kt
// Places a lock ring and its word label on each overlay over the
// camera preview. The ring sits exactly on the glint; only the label
// is nudged to stay on screen, so the ring never lies about where.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import com.blinkback.app.core.LockLevel
import com.blinkback.app.ui.state.CandidateOverlay
import com.blinkback.app.ui.state.LevelWords
import com.blinkback.app.ui.state.SweepWords
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles
import kotlin.math.roundToInt

// -----------------------------------------------------------------------
// Draws every overlay above NONE. Children come in pairs (ring, label)
// so the layout can place each label relative to its own ring.
// -----------------------------------------------------------------------
@Composable
fun RingOverlay(overlays: List<CandidateOverlay>, modifier: Modifier) {
   val shown = overlays.filter { it.level != LockLevel.NONE }
   Layout(
      modifier = modifier,
      content = {
         for (o in shown) {
            LockRing(
               o.level,
               Modifier
                  .size(Dims.RING_SIZE)
                  .semantics {
                     contentDescription = SweepWords.ringDescription(o)
                  },
            )
            RingLabel(o.level)
         }
      },
   ) { measurables, constraints ->
      // ----- An unbounded parent has no preview area to map onto.
      val w = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
      val h = if (constraints.hasBoundedHeight) constraints.maxHeight
      else 0
      val loose = Constraints(maxWidth = w, maxHeight = h)
      val placeables = measurables.map { it.measure(loose) }
      val gap = Space.XS.roundToPx()
      layout(w, h) {
         shown.forEachIndexed { i, o ->
            val ring = placeables.getOrNull(2 * i) ?: return@forEachIndexed
            val tag = placeables.getOrNull(2 * i + 1)
            val cx = (o.x * w).roundToInt()
            val cy = (o.y * h).roundToInt()
            val rx = cx - ring.width / 2
            val ry = cy - ring.height / 2
            ring.place(rx, ry)
            if (tag != null) {
               val below = ry + ring.height + gap
               val ty = if (below + tag.height <= h) below
               else ry - gap - tag.height
               val tx = (cx - tag.width / 2)
                  .coerceIn(0, (w - tag.width).coerceAtLeast(0))
               tag.place(tx, ty.coerceAtLeast(0))
            }
         }
      }
   }
}
// -----------------------------------------------------------------------
// The words under a ring, on a dark label so they read on any preview.
// The ring already speaks for both, so TalkBack skips this.
// -----------------------------------------------------------------------
@Composable
private fun RingLabel(level: LockLevel) {
   BasicText(
      LevelWords.tag(level),
      style = TextStyles.LABEL.copy(color = RingStyle.of(level).color),
      modifier = Modifier
         .background(Palette.NIGHT, RoundedCornerShape(Dims.LABEL_RADIUS))
         .padding(horizontal = Space.S, vertical = Space.XS)
         .clearAndSetSemantics {},
   )
}
// ===== end RingOverlay =====
