// =======================================================================
// SweepLogFormat.kt
// Turns one planner decision into one line of JSON (JSON Lines). One
// object per line means a half-written last line after a crash loses
// only that line, and the log can be read with any JSON tool. Written
// by hand to avoid a JSON library for seven flat fields.
// =======================================================================
package com.blinkback.app.sweep

// -----------------------------------------------------------------------
// Pure formatter for sweep log lines.
// -----------------------------------------------------------------------
object SweepLogFormat {
   private const val FIRST_PRINTABLE = 0x20
   private const val HEX_WIDTH = 4

   // --------------------------------------------------------------------
   // One log line, no trailing newline, e.g.
   // {"time":1734,"seq":2,"step":1,"spot":"SHOWER",
   //  "event":"COVERAGE_REACHED","decision":"NEXT_SPOT","reason":"..."}
   // Missing spot or event are written as JSON null.
   // --------------------------------------------------------------------
   fun line(timeMs: Long, step: AgentStep): String =
      "{\"time\":$timeMs" +
         ",\"seq\":${step.seq}" +
         ",\"step\":${step.stepIndex}" +
         ",\"spot\":${quotedOrNull(step.spot?.name)}" +
         ",\"event\":${quotedOrNull(step.event?.name)}" +
         ",\"decision\":${quoted(step.decision.name)}" +
         ",\"reason\":${quoted(step.reason)}}"

   // --------------------------------------------------------------------
   // A JSON string literal, or null.
   // --------------------------------------------------------------------
   private fun quotedOrNull(text: String?): String =
      if (text == null) "null" else quoted(text)

   // --------------------------------------------------------------------
   // A JSON string literal with quotes, backslashes and control
   // characters escaped, so a reason can never break the line.
   // --------------------------------------------------------------------
   fun quoted(text: String): String {
      val out = StringBuilder(text.length + 2)
      out.append('"')
      for (c in text) out.append(escape(c))
      out.append('"')
      return out.toString()
   }

   // --------------------------------------------------------------------
   // The JSON form of one character inside a string.
   // --------------------------------------------------------------------
   private fun escape(c: Char): String = when {
      c == '"' -> "\\\""
      c == '\\' -> "\\\\"
      c == '\n' -> "\\n"
      c == '\r' -> "\\r"
      c == '\t' -> "\\t"
      c.code < FIRST_PRINTABLE -> "\\u" + c.code.toString(16)
         .padStart(HEX_WIDTH, '0')
      else -> c.toString()
   }
}
// ===== end SweepLogFormat =====
