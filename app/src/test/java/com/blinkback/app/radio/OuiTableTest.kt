// =======================================================================
// OuiTableTest.kt
// Vendor prefix table: parsing, bad rows, address forms, randomised
// addresses, and the bundled table cut from the IEEE registry.
// =======================================================================
package com.blinkback.app.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OuiTableTest {

   // --------------------------------------------------------------------
   // Good rows load; comments, blanks and broken rows are skipped.
   // --------------------------------------------------------------------
   @Test
   fun parseSkipsCommentsAndBrokenRows() {
      val table = OuiTable.parse(
         sequenceOf(
            "# header",
            "",
            "240ac4|WIFI_MODULE|Espressif",
            "C056E3|CAMERA_MAKER|Hikvision",
            "ZZZZZZ|WIFI_MODULE|not hex",
            "12345|WIFI_MODULE|too short",
            "AABBCC|ROUTER|unknown class",
            "AABBCD|WIFI_MODULE",
         ),
      )
      assertEquals(2, table.size)
      assertEquals("Espressif", table.lookup("24:0A:C4:00:00:01")!!.vendor)
   }

   // --------------------------------------------------------------------
   // Colon and dash forms, any case, find the same vendor.
   // --------------------------------------------------------------------
   @Test
   fun lookupAcceptsColonDashAndCase() {
      val table = OuiTable.parse(sequenceOf("C056E3|CAMERA_MAKER|Hik"))
      assertNotNull(table.lookup("c0:56:e3:01:02:03"))
      assertNotNull(table.lookup("C0-56-E3-01-02-03"))
      assertNull(table.lookup("C0:56:E4:01:02:03"))
   }

   // --------------------------------------------------------------------
   // Malformed addresses return null instead of throwing.
   // --------------------------------------------------------------------
   @Test
   fun malformedAddressesReturnNull() {
      val table = OuiTable.parse(sequenceOf("C056E3|CAMERA_MAKER|Hik"))
      for (bad in listOf("", "C0:56:E3", "C0:56:E3:01:02:03:04",
            "C0:56:E3:01:02:0G", "C0:56:E3:001:02:03")) {
         assertNull("expected null for '$bad'", table.lookup(bad))
      }
      assertNull(OuiTable.parseMac("nonsense"))
   }

   // --------------------------------------------------------------------
   // A locally administered (randomised) address has no vendor.
   // --------------------------------------------------------------------
   @Test
   fun randomisedAddressHasNoVendor() {
      val table = OuiTable.parse(sequenceOf("C256E3|CAMERA_MAKER|Hik"))
      assertNull(table.lookup("C2:56:E3:01:02:03"))
   }

   // --------------------------------------------------------------------
   // The bundled table loads and knows chip and camera makers.
   // --------------------------------------------------------------------
   @Test
   fun bundledTableLoads() {
      val table = OuiTable.bundled()
      assertTrue("table too small: ${table.size}", table.size > 600)
      val chip = table.lookup("24:0A:C4:00:00:01")!!
      assertEquals(OuiClass.WIFI_MODULE, chip.ouiClass)
      val cam = table.lookup("C0:56:E3:00:00:01")!!
      assertEquals(OuiClass.CAMERA_MAKER, cam.ouiClass)
   }
}
// ===== end OuiTableTest =====
