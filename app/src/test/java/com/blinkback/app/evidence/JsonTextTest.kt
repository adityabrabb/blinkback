// =======================================================================
// JsonTextTest.kt
// The JSON printer: escaping, non-finite numbers, empty containers and
// indentation.
// =======================================================================
package com.blinkback.app.evidence

import org.junit.Assert.assertEquals
import org.junit.Test

class JsonTextTest {

   // --------------------------------------------------------------------
   // Quotes, backslashes, newlines and control characters are escaped;
   // Hindi passes through untouched.
   // --------------------------------------------------------------------
   @Test
   fun escapesSpecialCharacters() {
      assertEquals("\"a\\\"b\\\\c\\nd\\te\"", JsonText.quote("a\"b\\c\nd\te"))
      assertEquals("\"\\u0001\"", JsonText.quote("\u0001"))
      assertEquals("\"धारा\"", JsonText.quote("धारा"))
   }

   // --------------------------------------------------------------------
   // NaN and infinity have no JSON form, so they print as null.
   // --------------------------------------------------------------------
   @Test
   fun nonFiniteFloatsBecomeNull() {
      val node = JsonArray(
         listOf(JsonFloat(Float.NaN), JsonFloat(Float.POSITIVE_INFINITY)),
      )
      assertEquals("[\n  null,\n  null\n]\n", JsonText.render(node))
   }

   // --------------------------------------------------------------------
   // Nested objects indent two spaces a level; empties stay inline.
   // --------------------------------------------------------------------
   @Test
   fun nestedLayout() {
      val node = JsonObject(
         listOf(
            "a" to JsonLong(1),
            "b" to JsonArray(emptyList()),
            "c" to JsonObject(listOf("d" to JsonBool(true))),
            "e" to JsonObject(emptyList()),
         ),
      )
      val expected = "{\n  \"a\": 1,\n  \"b\": [],\n" +
         "  \"c\": {\n    \"d\": true\n  },\n  \"e\": {}\n}\n"
      assertEquals(expected, JsonText.render(node))
   }
}
// ===== end JsonTextTest =====
