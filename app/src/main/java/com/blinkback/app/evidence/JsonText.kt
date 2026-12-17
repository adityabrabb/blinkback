// =======================================================================
// JsonText.kt
// A tiny JSON tree and a deterministic printer. The manifest is signed,
// so the same input must give byte-identical text every time; building
// it here (not with org.json, whose key order is not promised) also
// keeps it testable on a plain JVM.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.JSON_INDENT
import com.blinkback.app.evidence.EvidenceConstants.JSON_UNICODE_ESCAPE_LIMIT
import com.blinkback.app.evidence.EvidenceConstants.JSON_UNICODE_HEX_WIDTH

// -----------------------------------------------------------------------
// One JSON value. Objects keep their fields in the order given.
// -----------------------------------------------------------------------
sealed interface JsonNode

data class JsonString(val value: String) : JsonNode
data class JsonLong(val value: Long) : JsonNode
data class JsonFloat(val value: Float) : JsonNode
data class JsonBool(val value: Boolean) : JsonNode
data class JsonArray(val items: List<JsonNode>) : JsonNode
data class JsonObject(val fields: List<Pair<String, JsonNode>>) : JsonNode

// -----------------------------------------------------------------------
// Prints a JsonNode as indented JSON with a trailing newline.
// -----------------------------------------------------------------------
object JsonText {

   // --------------------------------------------------------------------
   // The whole document, one value per line, fields in given order.
   // --------------------------------------------------------------------
   fun render(node: JsonNode): String {
      val out = StringBuilder()
      write(node, 0, out)
      return out.append('\n').toString()
   }

   // --------------------------------------------------------------------
   // Appends one value at the given nesting depth.
   // --------------------------------------------------------------------
   private fun write(node: JsonNode, depth: Int, out: StringBuilder) {
      when (node) {
         is JsonString -> out.append(quote(node.value))
         is JsonLong -> out.append(node.value)
         is JsonFloat -> out.append(number(node.value))
         is JsonBool -> out.append(node.value)
         is JsonArray -> writeArray(node, depth, out)
         is JsonObject -> writeObject(node, depth, out)
      }
   }

   // --------------------------------------------------------------------
   // Arrays: empty ones stay on one line so diffs stay short.
   // --------------------------------------------------------------------
   private fun writeArray(node: JsonArray, depth: Int, out: StringBuilder) {
      if (node.items.isEmpty()) {
         out.append("[]")
         return
      }
      out.append("[\n")
      node.items.forEachIndexed { i, item ->
         out.append(JSON_INDENT.repeat(depth + 1))
         write(item, depth + 1, out)
         out.append(if (i < node.items.size - 1) ",\n" else "\n")
      }
      out.append(JSON_INDENT.repeat(depth)).append(']')
   }

   // --------------------------------------------------------------------
   // Objects: "key": value pairs in the order the builder chose.
   // --------------------------------------------------------------------
   private fun writeObject(
      node: JsonObject,
      depth: Int,
      out: StringBuilder,
   ) {
      if (node.fields.isEmpty()) {
         out.append("{}")
         return
      }
      out.append("{\n")
      node.fields.forEachIndexed { i, (key, value) ->
         out.append(JSON_INDENT.repeat(depth + 1))
         out.append(quote(key)).append(": ")
         write(value, depth + 1, out)
         out.append(if (i < node.fields.size - 1) ",\n" else "\n")
      }
      out.append(JSON_INDENT.repeat(depth)).append('}')
   }

   // --------------------------------------------------------------------
   // JSON has no NaN or infinity; those become null rather than making
   // the whole manifest unreadable.
   // --------------------------------------------------------------------
   private fun number(value: Float): String =
      if (value.isFinite()) value.toString() else "null"

   // --------------------------------------------------------------------
   // A JSON string literal: quotes, backslashes and control characters
   // escaped; everything else (Hindi included) kept as UTF-8.
   // --------------------------------------------------------------------
   fun quote(text: String): String {
      val out = StringBuilder(text.length + 2).append('"')
      for (c in text) {
         when {
            c == '"' -> out.append("\\\"")
            c == '\\' -> out.append("\\\\")
            c == '\n' -> out.append("\\n")
            c == '\r' -> out.append("\\r")
            c == '\t' -> out.append("\\t")
            c.code < JSON_UNICODE_ESCAPE_LIMIT -> out.append(unicode(c))
            else -> out.append(c)
         }
      }
      return out.append('"').toString()
   }

   // --------------------------------------------------------------------
   // \\uXXXX form for a control character.
   // --------------------------------------------------------------------
   private fun unicode(c: Char): String =
      "\\u" + Integer.toHexString(c.code)
         .padStart(JSON_UNICODE_HEX_WIDTH, '0')
}
// ===== end JsonText =====
