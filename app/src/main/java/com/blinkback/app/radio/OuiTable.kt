// =======================================================================
// OuiTable.kt
// Looks up the vendor of a Wi-Fi address from its first three bytes
// (the OUI), using the bundled camera_ouis.txt cut from the IEEE list.
// Pure Kotlin: runs in plain JVM tests.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.radio.RadioConstants.HEX_RADIX
import com.blinkback.app.radio.RadioConstants.LOCAL_ADMIN_BIT
import com.blinkback.app.radio.RadioConstants.MAC_BYTES
import com.blinkback.app.radio.RadioConstants.OUI_BYTES
import com.blinkback.app.radio.RadioConstants.OUI_COMMENT
import com.blinkback.app.radio.RadioConstants.OUI_FIELD_COUNT
import com.blinkback.app.radio.RadioConstants.OUI_FIELD_SEPARATOR
import com.blinkback.app.radio.RadioConstants.OUI_RESOURCE

// -----------------------------------------------------------------------
// What kind of company owns a prefix. Camera makers weigh more than
// chip makers, whose Wi-Fi modules sit in every kind of gadget.
// -----------------------------------------------------------------------
enum class OuiClass { CAMERA_MAKER, WIFI_MODULE }

// -----------------------------------------------------------------------
// One table row: the prefix's class and the vendor name for the reason.
// -----------------------------------------------------------------------
data class OuiEntry(val ouiClass: OuiClass, val vendor: String)

// -----------------------------------------------------------------------
// Prefix -> vendor map, keyed by six upper-case hex digits ("240AC4").
// -----------------------------------------------------------------------
class OuiTable(private val entries: Map<String, OuiEntry>) {

   val size: Int get() = entries.size

   // --------------------------------------------------------------------
   // Vendor for an address such as "24:0a:c4:12:34:56", or null when the
   // address is malformed, randomised, or from a vendor not listed.
   // A randomised address carries no vendor, so looking it up would
   // only produce false matches.
   // --------------------------------------------------------------------
   fun lookup(address: String): OuiEntry? {
      val bytes = parseMac(address) ?: return null
      if (bytes[0] and LOCAL_ADMIN_BIT != 0) return null
      return entries[ouiKey(bytes)]
   }

   companion object {
      // -----------------------------------------------------------------
      // Builds a table from the text format "OUI|CLASS|vendor". Comment,
      // blank and malformed lines are skipped, so one bad row in the
      // file cannot break the whole radio check.
      // -----------------------------------------------------------------
      fun parse(lines: Sequence<String>): OuiTable {
         val map = HashMap<String, OuiEntry>()
         for (line in lines) {
            val row = parseRow(line) ?: continue
            map[row.first] = row.second
         }
         return OuiTable(map)
      }

      // -----------------------------------------------------------------
      // Reads the table bundled beside this class. Returns an empty
      // table (names still match) if the resource is missing or broken.
      // -----------------------------------------------------------------
      fun bundled(): OuiTable {
         return try {
            val stream = OuiTable::class.java.getResourceAsStream(
               OUI_RESOURCE,
            ) ?: return OuiTable(emptyMap())
            stream.bufferedReader().useLines { parse(it) }
         } catch (e: java.io.IOException) {
            OuiTable(emptyMap())
         }
      }

      // -----------------------------------------------------------------
      // One row to (key, entry), or null if it is not a valid row.
      // -----------------------------------------------------------------
      private fun parseRow(line: String): Pair<String, OuiEntry>? {
         val text = line.trim()
         if (text.isEmpty() || text[0] == OUI_COMMENT) return null
         val parts = text.split(OUI_FIELD_SEPARATOR)
         if (parts.size != OUI_FIELD_COUNT) return null
         val key = parts[0].trim().uppercase()
         if (!isHexOui(key)) return null
         val cls = OuiClass.entries.firstOrNull {
            it.name == parts[1].trim()
         } ?: return null
         return key to OuiEntry(cls, parts[2].trim())
      }

      // -----------------------------------------------------------------
      // True for exactly six hex digits.
      // -----------------------------------------------------------------
      private fun isHexOui(key: String): Boolean =
         key.length == OUI_BYTES * 2 &&
            key.all { it.digitToIntOrNull(HEX_RADIX) != null }

      // -----------------------------------------------------------------
      // "aa:bb:cc:dd:ee:ff" or "aa-bb-..." to six byte values, or null.
      // -----------------------------------------------------------------
      fun parseMac(address: String): IntArray? {
         val parts = address.trim().split(':', '-')
         if (parts.size != MAC_BYTES) return null
         val bytes = IntArray(MAC_BYTES)
         for (i in 0 until MAC_BYTES) {
            if (parts[i].length != 2) return null
            bytes[i] = parts[i].toIntOrNull(HEX_RADIX) ?: return null
         }
         return bytes
      }

      // -----------------------------------------------------------------
      // First three bytes as the table key, e.g. "240AC4".
      // -----------------------------------------------------------------
      private fun ouiKey(bytes: IntArray): String =
         (0 until OUI_BYTES).joinToString("") {
            "%02X".format(bytes[it])
         }
   }
}
// ===== end OuiTable =====
