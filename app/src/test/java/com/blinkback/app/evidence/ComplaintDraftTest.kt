// =======================================================================
// ComplaintDraftTest.kt
// Both drafts carry the banner, the laws, the Zero FIR and woman-officer
// requests, the helplines, and the filled-in values.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.LockLevel
import com.blinkback.app.evidence.EvidenceConstants.CLOCK_LABEL
import com.blinkback.app.evidence.EvidenceFixtures.FOUND_AT_MS
import com.blinkback.app.evidence.EvidenceFixtures.HASH_A
import com.blinkback.app.evidence.EvidenceFixtures.HASH_B
import com.blinkback.app.evidence.EvidenceFixtures.IST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComplaintDraftTest {

   private val place = "Hotel Sunrise, Room 304, MG Road, Pune"

   // --------------------------------------------------------------------
   // Facts from the shared fixture find and sweep.
   // --------------------------------------------------------------------
   private fun facts(place: String = this.place) = ComplaintFacts.from(
      EvidenceFixtures.find(), EvidenceFixtures.verdict(),
      EvidenceFixtures.items(), place, FOUND_AT_MS, IST,
   )

   // --------------------------------------------------------------------
   // Asserts every needle is in the text, naming the first one missing.
   // --------------------------------------------------------------------
   private fun assertHasAll(text: String, needles: List<String>) {
      for (needle in needles) {
         assertTrue("missing: $needle", text.contains(needle))
      }
   }

   // --------------------------------------------------------------------
   // Legal sections and helplines that both languages must name.
   // --------------------------------------------------------------------
   private val shared = listOf(
      "66E", "173", "173(1)", "173(2)", "FIR", "112", "181", "1930",
      "cybercrime.gov.in", "SHA-256", "manifest.json",
   )

   // --------------------------------------------------------------------
   // English: banner, laws, requests, and the filled values.
   // --------------------------------------------------------------------
   @Test
   fun englishHasSectionsAndValues() {
      val text = ComplaintDraft.draft(facts(), Language.ENGLISH)
      assertTrue(text.startsWith(ComplaintEnglish.BANNER))
      assertHasAll(text, shared)
      assertHasAll(
         text,
         listOf(
            "Section 77", "Bharatiya Nyaya Sanhita, 2023",
            "Information Technology Act, 2000",
            "Bharatiya Nagarik Suraksha Sanhita, 2023", "Zero FIR",
            "woman police officer", "1 to 3 years", "Rs 2 lakh",
            place, CLOCK_LABEL, "(+05:30)", "sockets and switch boards",
            "photo-001.jpg  SHA-256 $HASH_A",
            "readings.json  SHA-256 $HASH_B",
            "what appears to be a hidden camera lens",
         ),
      )
   }

   // --------------------------------------------------------------------
   // Hindi: banner, laws, requests, and the same filled values.
   // --------------------------------------------------------------------
   @Test
   fun hindiHasSectionsAndValues() {
      val text = ComplaintDraft.draft(facts(), Language.HINDI)
      assertTrue(text.startsWith(ComplaintHindi.BANNER))
      assertHasAll(text, shared)
      assertHasAll(
         text,
         listOf(
            "कानूनी सलाह नहीं", "धारा 77", "भारतीय न्याय संहिता, 2023",
            "सूचना प्रौद्योगिकी अधिनियम, 2000",
            "भारतीय नागरिक सुरक्षा संहिता, 2023", "ज़ीरो FIR",
            "महिला पुलिस अधिकारी", "1 से 3 साल", "2 लाख",
            place, ComplaintHindi.CLOCK_WORDS, "सॉकेट और स्विच बोर्ड",
            "photo-001.jpg  SHA-256 $HASH_A",
         ),
      )
   }

   // --------------------------------------------------------------------
   // Agreed, disagreed and not-run checks each land under their heading.
   // --------------------------------------------------------------------
   @Test
   fun checksListedUnderTheirHeadings() {
      val text = ComplaintDraft.draft(facts(), Language.ENGLISH)
      val agreed = text.substringAfter("Checks that agreed:")
         .substringBefore("Checks that did not agree:")
      assertTrue(agreed.contains("lit up with the phone torch"))
      assertTrue(agreed.contains("stayed on the same spot"))
      val disagreed = text.substringAfter("Checks that did not agree:")
         .substringBefore("Checks that could not be run:")
      assertTrue(disagreed.contains("night-vision"))
      assertFalse(disagreed.contains("lit up"))
   }

   // --------------------------------------------------------------------
   // Complaint files are not listed (a draft cannot hold its own hash).
   // --------------------------------------------------------------------
   @Test
   fun complaintFilesLeftOut() {
      val names = facts().files.map { it.fileName }
      assertEquals(listOf("photo-001.jpg", "readings.json"), names)
   }

   // --------------------------------------------------------------------
   // Blank place and unknown spot show fill-in prompts, never blanks.
   // --------------------------------------------------------------------
   @Test
   fun blanksBecomePrompts() {
      val f = facts(place = "   ").copy(spot = null)
      val en = ComplaintDraft.draft(f, Language.ENGLISH)
      val hi = ComplaintDraft.draft(f, Language.HINDI)
      assertTrue(en.contains(ComplaintEnglish.PLACE_PROMPT))
      assertTrue(en.contains(ComplaintEnglish.SPOT_PROMPT))
      assertTrue(hi.contains(ComplaintHindi.PLACE_PROMPT))
      assertTrue(hi.contains(ComplaintHindi.SPOT_PROMPT))
   }

   // --------------------------------------------------------------------
   // The app cannot prove a camera: the subject says "suspected" and
   // even CONFIRMED is worded as "appears", in both languages.
   // --------------------------------------------------------------------
   @Test
   fun wordingNeverOverstates() {
      val f = facts().copy(level = LockLevel.CONFIRMED)
      val en = ComplaintDraft.draft(f, Language.ENGLISH)
      val hi = ComplaintDraft.draft(f, Language.HINDI)
      assertTrue(en.contains("Complaint of a suspected hidden camera"))
      assertTrue(en.contains("what appears to be a hidden camera lens, " +
         "with a second sign"))
      assertFalse(en.contains("confirmed"))
      assertTrue(hi.contains("संदिग्ध छिपे कैमरे"))
      assertFalse(hi.contains("पुष्टि"))
   }

   // --------------------------------------------------------------------
   // The draft is written before signing, so it names the signature and
   // attestation files as conditions, never as facts.
   // --------------------------------------------------------------------
   @Test
   fun signingDescribedByFilesNotClaimed() {
      val en = ComplaintDraft.draft(facts(), Language.ENGLISH)
      val hi = ComplaintDraft.draft(facts(), Language.HINDI)
      assertTrue(en.contains("If manifest.sig is in the folder"))
      assertTrue(en.contains("attestation.pem, when present"))
      assertFalse(en.contains("secure hardware"))
      assertTrue(hi.contains("अगर फ़ोल्डर में manifest.sig है"))
      assertFalse(hi.contains("सुरक्षित हार्डवेयर"))
   }

   // --------------------------------------------------------------------
   // No files and no checks still print a full sentence per section.
   // --------------------------------------------------------------------
   @Test
   fun emptyListsSayNone() {
      val f = facts().copy(
         files = emptyList(), agreed = emptySet(), notRun = emptySet(),
      )
      val en = ComplaintDraft.draft(f, Language.ENGLISH)
      assertTrue(en.contains("no files were saved"))
      assertTrue(en.contains("   - none"))
   }
}
// ===== end ComplaintDraftTest =====
