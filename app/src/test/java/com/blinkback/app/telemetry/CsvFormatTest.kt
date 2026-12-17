// =======================================================================
// CsvFormatTest.kt
// CSV escaping and parsing: commas, quotes, line breaks, spaces, CRLF,
// blank lines, empty cells, an unclosed quote, and round trips.
// =======================================================================
package com.blinkback.app.telemetry

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvFormatTest {

   // --------------------------------------------------------------------
   // Only fields that need it are quoted; quotes are doubled.
   // --------------------------------------------------------------------
   @Test
   fun escape() {
      assertEquals("plain", CsvFormat.escape("plain"))
      assertEquals("", CsvFormat.escape(""))
      assertEquals("\"a,b\"", CsvFormat.escape("a,b"))
      assertEquals("\"say \"\"hi\"\"\"", CsvFormat.escape("say \"hi\""))
      assertEquals("\"two\nlines\"", CsvFormat.escape("two\nlines"))
      assertEquals("\" pad\"", CsvFormat.escape(" pad"))
   }

   // --------------------------------------------------------------------
   // A row joins escaped fields with commas.
   // --------------------------------------------------------------------
   @Test
   fun row() {
      assertEquals("a,\"b,c\",", CsvFormat.row(listOf("a", "b,c", "")))
   }

   // --------------------------------------------------------------------
   // Simple rows, empty cells, CRLF and blank lines.
   // --------------------------------------------------------------------
   @Test
   fun parseBasics() {
      val rows = CsvFormat.parse("a,b\r\n\r\nc,,d\n")
      assertEquals(listOf(listOf("a", "b"), listOf("c", "", "d")), rows)
      assertEquals(emptyList<List<String>>(), CsvFormat.parse(""))
   }

   // --------------------------------------------------------------------
   // Quoted fields keep commas, line breaks and doubled quotes.
   // --------------------------------------------------------------------
   @Test
   fun parseQuoted() {
      val rows = CsvFormat.parse("\"a,b\",\"x\ny\",\"q\"\"q\"\nz")
      assertEquals(
         listOf(listOf("a,b", "x\ny", "q\"q"), listOf("z")),
         rows,
      )
   }

   // --------------------------------------------------------------------
   // A quote left open swallows the rest but does not throw.
   // --------------------------------------------------------------------
   @Test
   fun unclosedQuote() {
      assertEquals(
         listOf(listOf("a", "b\nc")),
         CsvFormat.parse("a,\"b\nc"),
      )
   }

   // --------------------------------------------------------------------
   // Whatever goes in comes back out.
   // --------------------------------------------------------------------
   @Test
   fun roundTrip() {
      val fields = listOf("", " x ", "a,b", "\"", "line\r\nbreak", "हिन्दी")
      assertEquals(listOf(fields), CsvFormat.parse(CsvFormat.row(fields)))
   }
}
// ===== end CsvFormatTest =====
