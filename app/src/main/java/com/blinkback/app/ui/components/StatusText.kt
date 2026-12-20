// =======================================================================
// StatusText.kt
// A state in plain words ("Passed", "Skipped"). The word carries the
// meaning; the colour only backs it up.
// =======================================================================
package com.blinkback.app.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.blinkback.app.core.LockLevel
import com.blinkback.app.ui.theme.Palette
import com.blinkback.app.ui.theme.TextStyles

// -----------------------------------------------------------------------
// What a state means for the reader.
//   GOOD    done, passed, nothing seen
//   LENS    a camera, or a failed test run
//   CHECK   skipped, or look at it by hand
//   PLAIN   neutral, not reached
// -----------------------------------------------------------------------
enum class Tone(val ink: Color) {
   GOOD(Palette.PINE),
   LENS(Palette.RED),
   CHECK(Palette.AMBER),
   PLAIN(Palette.INK_SOFT),
}

// -----------------------------------------------------------------------
// The words themselves.
// -----------------------------------------------------------------------
@Composable
fun StatusText(text: String, tone: Tone, modifier: Modifier = Modifier) {
   BasicText(text, modifier, TextStyles.LABEL.copy(color = tone.ink))
}

// -----------------------------------------------------------------------
// The tone for a lock level, so a level looks the same on every screen.
// -----------------------------------------------------------------------
fun toneFor(level: LockLevel): Tone = when (level) {
   LockLevel.CONFIRMED, LockLevel.LOCKED -> Tone.LENS
   LockLevel.LENS_LIKE -> Tone.CHECK
   LockLevel.NONE -> Tone.PLAIN
}
// ===== end StatusText =====
