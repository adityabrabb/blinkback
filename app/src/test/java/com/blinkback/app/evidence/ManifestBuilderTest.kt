// =======================================================================
// ManifestBuilderTest.kt
// The signed manifest must be byte-identical for the same facts, in any
// input order, and must carry every file, the lock and the clock label.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.CLOCK_LABEL
import com.blinkback.app.evidence.EvidenceFixtures.HASH_A
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestBuilderTest {

   // --------------------------------------------------------------------
   // A manifest input built from the shared fixtures.
   // --------------------------------------------------------------------
   private fun input() = ManifestInput(
      folderName = "find-20261217-101500-c7",
      items = EvidenceFixtures.items(),
      find = EvidenceFixtures.find(),
      checks = EvidenceFixtures.checks(),
      appVersion = "0.1.0",
      createdAtMs = EvidenceFixtures.FOUND_AT_MS,
   )

   // --------------------------------------------------------------------
   // Same input twice, same text.
   // --------------------------------------------------------------------
   @Test
   fun sameInputSameText() {
      assertEquals(
         ManifestBuilder.build(input()),
         ManifestBuilder.build(input()),
      )
   }

   // --------------------------------------------------------------------
   // Shuffled files, checks and check sets do not change the text.
   // --------------------------------------------------------------------
   @Test
   fun inputOrderDoesNotMatter() {
      val base = input()
      val find = base.find
      val shuffled = base.copy(
         items = base.items.reversed(),
         checks = base.checks.reversed(),
         find = find.copy(passed = find.passed.reversed().toSet()),
      )
      assertEquals(
         ManifestBuilder.build(base),
         ManifestBuilder.build(shuffled),
      )
   }

   // --------------------------------------------------------------------
   // A different hash changes the text (so the signature would break).
   // --------------------------------------------------------------------
   @Test
   fun changedHashChangesText() {
      val base = input()
      val zeros = EvidenceFixtures.HASH_B.replace(Regex("[0-9a-f]"), "0")
      val edited = base.items.map {
         if (it.fileName == "photo-001.jpg") it.copy(sha256Hex = zeros)
         else it
      }
      assertNotEquals(
         ManifestBuilder.build(base),
         ManifestBuilder.build(base.copy(items = edited)),
      )
   }

   // --------------------------------------------------------------------
   // Files sorted by name, with kinds, hashes and the clock label.
   // --------------------------------------------------------------------
   @Test
   fun listsFilesAndFacts() {
      val text = ManifestBuilder.build(input())
      val order = listOf("complaint-en.txt", "photo-001.jpg", "readings.json")
         .map { text.indexOf("\"name\": \"$it\"") }
      assertTrue(order.all { it > 0 })
      assertEquals(order.sorted(), order)
      assertTrue(text.contains("\"sha256\": \"$HASH_A\""))
      assertTrue(text.contains("\"kind\": \"PHOTO\""))
      assertTrue(text.contains("\"time_source\": \"$CLOCK_LABEL\""))
      assertTrue(text.contains("\"app_version\": \"0.1.0\""))
      assertTrue(text.contains("\"level\": \"LOCKED\""))
   }

   // --------------------------------------------------------------------
   // Passed checks print in enum order, failed and skipped listed too.
   // --------------------------------------------------------------------
   @Test
   fun checksPassedAndFailed() {
      val text = ManifestBuilder.build(input())
      val passed = text.substringAfter("\"checks_passed\": [")
         .substringBefore("]")
      val names = Regex("\"([A-Z_]+)\"").findAll(passed)
         .map { it.groupValues[1] }.toList()
      assertEquals(listOf("BLINK", "POINT_SIZE", "STEP_ASIDE"), names)
      val failed = "\"checks_failed\": [\n      \"IR_GLOW\"\n    ]"
      assertTrue(text.contains(failed))
      assertTrue(text.contains("\"status\": \"SKIPPED\""))
   }

   // --------------------------------------------------------------------
   // No files still gives a valid, explicit empty list.
   // --------------------------------------------------------------------
   @Test
   fun emptyFileList() {
      val text = ManifestBuilder.build(input().copy(items = emptyList()))
      assertTrue(text.contains("\"files\": []"))
   }
}
// ===== end ManifestBuilderTest =====
