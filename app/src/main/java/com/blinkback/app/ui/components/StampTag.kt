// =======================================================================
// StampTag.kt
// A small rubber-stamp label ("LOCKED", "SKIPPED", "PASS"). The word
// carries the meaning; the colour only backs it up.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import com.blinkback.app.core.LockLevel
import com.blinkback.app.ui.theme.Dims
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.Space
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// Stamp looks, each a fill and ink that clear 4.5:1.
//   HALDI     good news or a lock: kajal on haldi
//   SINDOOR   a find or a miss: paper on deep sindoor
//   OUTLINE   neutral (skipped, not run): paper on kajal, dim edge
// -----------------------------------------------------------------------
enum class StampKind(val fill: Color, val ink: Color, val edge: Color) {
   HALDI(Palette.HALDI, Palette.KAJAL, Palette.KAJAL),
   SINDOOR(Palette.SINDOOR_DEEP, Palette.PAPER, Palette.SINDOOR_DEEP),
   OUTLINE(Palette.KAJAL, Palette.PAPER, Palette.DIM),
}

// -----------------------------------------------------------------------
// The stamp itself, tilted a little like a hand-pressed stamp.
// -----------------------------------------------------------------------
@Composable
fun StampTag(
   text: String,
   kind: StampKind,
   modifier: Modifier = Modifier,
   tilted: Boolean = true,
) {
   val tilt = if (tilted) Dims.STAMP_TILT_DEG else 0f
   Box(
      modifier = modifier
         .rotate(tilt)
         .background(kind.fill)
         .border(Dims.BORDER / 2, kind.edge)
         .padding(horizontal = Space.S, vertical = Space.XS),
   ) {
      BasicText(text, style = TextStyles.LABEL.copy(color = kind.ink))
   }
}

// -----------------------------------------------------------------------
// The stamp kind for a lock level, matching the ring colours so a level
// looks the same on every screen: confirmed sindoor, locked haldi,
// lens-like and nothing plain.
// -----------------------------------------------------------------------
fun stampFor(level: LockLevel): StampKind = when (level) {
   LockLevel.CONFIRMED -> StampKind.SINDOOR
   LockLevel.LOCKED -> StampKind.HALDI
   LockLevel.LENS_LIKE, LockLevel.NONE -> StampKind.OUTLINE
}
// ===== end StampTag =====
