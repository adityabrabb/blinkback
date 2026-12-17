// =======================================================================
// CsvFormat.kt
// Writes and reads CSV the way spreadsheets expect (RFC 4180): fields
// with commas, quotes or line breaks are quoted, quotes are doubled.
// Run notes are free text typed on a phone, so they will contain all
// of these sooner or later. Pure, no I/O.
// =======================================================================
package com.blinkback.app.telemetry

import com.blinkback.app.telemetry.TelemetryConstants.CSV_QUOTE
import com.blinkback.app.telemetry.TelemetryConstants.CSV_SEPARATOR

// -----------------------------------------------------------------------
// CSV escaping and parsing.
// -----------------------------------------------------------------------
object CsvFormat {

   // --------------------------------------------------------------------
   // One field, quoted only when it must be. Leading or trailing spaces
   // are quoted too, since some spreadsheets trim them otherwise.
   // --------------------------------------------------------------------
   fun escape(field: String): String {
      val needsQuotes = field.any { isSpecial(it) } ||
         field.trim().length != field.length
      if (!needsQuotes) return field
      val doubled = field.replace("$CSV_QUOTE", "$CSV_QUOTE$CSV_QUOTE")
      return "$CSV_QUOTE$doubled$CSV_QUOTE"
   }

   // --------------------------------------------------------------------
   // One row of escaped fields, without a line end.
   // --------------------------------------------------------------------
   fun row(fields: List<String>): String =
      fields.joinToString(separator = CSV_SEPARATOR.toString()) { escape(it) }

   // --------------------------------------------------------------------
   // Every row in a CSV text. Quoted fields may span lines; CRLF and LF
   // both end rows; blank lines are dropped. A quote left open at the
   // end is closed rather than failing, so one bad row cannot hide the
   // whole table.
   // --------------------------------------------------------------------
   fun parse(text: String): List<List<String>> {
      val reader = CsvReader()
      for (c in text) reader.take(c)
      return reader.finish()
   }

   // --------------------------------------------------------------------
   // Characters that force a field into quotes.
   // --------------------------------------------------------------------
   private fun isSpecial(c: Char): Boolean =
      c == CSV_SEPARATOR || c == CSV_QUOTE || c == '\n' || c == '\r'

   // --------------------------------------------------------------------
   // Character-at-a-time CSV state machine used by parse.
   // --------------------------------------------------------------------
   private class CsvReader {
      private val rows = mutableListOf<List<String>>()
      private var fields = mutableListOf<String>()
      private val field = StringBuilder()
      private var inQuotes = false
      private var quoteSeen = false   // a quote inside quotes, pending

      // -----------------------------------------------------------------
      // Side effect: feeds one character into the current row.
      // -----------------------------------------------------------------
      fun take(c: Char) {
         if (quoteSeen) {
            quoteSeen = false
            if (c == CSV_QUOTE) {
               field.append(c)
               return
            }
            inQuotes = false
         }
         if (inQuotes) {
            if (c == CSV_QUOTE) quoteSeen = true else field.append(c)
            return
         }
         when (c) {
            CSV_QUOTE -> inQuotes = true
            CSV_SEPARATOR -> endField()
            '\n' -> endRow()
            '\r' -> Unit   // the '\n' of CRLF ends the row
            else -> field.append(c)
         }
      }

      // -----------------------------------------------------------------
      // Side effect: closes the last row and returns all rows.
      // -----------------------------------------------------------------
      fun finish(): List<List<String>> {
         endRow()
         return rows
      }

      // -----------------------------------------------------------------
      // Side effect: moves the text gathered so far into the row.
      // -----------------------------------------------------------------
      private fun endField() {
         fields.add(field.toString())
         field.setLength(0)
      }

      // -----------------------------------------------------------------
      // Side effect: closes the row; a row with no text at all is a
      // blank line and is dropped.
      // -----------------------------------------------------------------
      private fun endRow() {
         endField()
         val blank = fields.size == 1 && fields[0].isEmpty()
         if (!blank) rows.add(fields)
         fields = mutableListOf()
         inQuotes = false
         quoteSeen = false
      }
   }
}
// ===== end CsvFormat =====
