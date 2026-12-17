// =======================================================================
// ComplaintEnglish.kt
// The English complaint draft. Legal facts and their sources are listed
// in ComplaintDraft.kt; the Hindi draft follows the same sections.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.CLOCK_LABEL

// -----------------------------------------------------------------------
// Pure text builder: facts in, editable complaint out.
// -----------------------------------------------------------------------
object ComplaintEnglish {
   const val BANNER = "DRAFT FOR YOU TO REVIEW. NOT LEGAL ADVICE."
   const val PLACE_PROMPT =
      "[write the place: hotel, PG or shop name, room, full address]"
   const val SPOT_PROMPT = "[write exactly where: object and position]"

   // --------------------------------------------------------------------
   // The whole draft, sections in the order a station officer reads.
   // --------------------------------------------------------------------
   fun draft(facts: ComplaintFacts): String = listOf(
      header(),
      addressee(),
      facts(facts),
      checks(facts),
      evidence(facts),
      law(),
      requests(),
      signOff(),
      helplines(),
   ).joinToString("\n\n") + "\n"

   // --------------------------------------------------------------------
   // Warning banner: the user must read and correct every line.
   // --------------------------------------------------------------------
   private fun header(): String =
      "$BANNER\n" +
         "Check every line, change anything that is wrong, then sign " +
         "it. The app does not send this anywhere."

   // --------------------------------------------------------------------
   // To whom, and the subject line naming both laws and the Zero FIR.
   // --------------------------------------------------------------------
   private fun addressee(): String =
      "To,\nThe Station House Officer,\n[police station name]\n\n" +
         "Subject: Complaint of a suspected hidden camera " +
         "(voyeurism) under Section 77 of the Bharatiya Nyaya " +
         "Sanhita, 2023 and Section 66E of the Information " +
         "Technology Act, 2000, and request to " +
         "register an FIR (a Zero FIR if the place is outside this " +
         "station's area)."

   // --------------------------------------------------------------------
   // Place, time and what was found where.
   // --------------------------------------------------------------------
   private fun facts(f: ComplaintFacts): String {
      val place = f.place.ifBlank { PLACE_PROMPT }
      val spot = f.spot?.let { PlainWords.spot(it, Language.ENGLISH) }
         ?: SPOT_PROMPT
      return "1. Place: $place\n" +
         "2. Date and time: ${PhoneTime.human(f.foundAtMs, f.zone)}, " +
         "by the $CLOCK_LABEL (the time my phone showed; a phone's " +
         "clock can be changed by its user).\n" +
         "3. What I found: " +
         "${PlainWords.level(f.level, Language.ENGLISH)}, at: $spot."
   }

   // --------------------------------------------------------------------
   // Which checks agreed, which did not, which could not run.
   // --------------------------------------------------------------------
   private fun checks(f: ComplaintFacts): String {
      val lang = Language.ENGLISH
      return "4. How it was checked: the BlinkBack app blinked my " +
         "phone's torch and watched for a lens shining the light back.\n" +
         "   Checks that agreed:\n" +
         ComplaintDraft.bullets(ComplaintDraft.checkLines(f.agreed, lang),
            "none") + "\n" +
         "   Checks that did not agree:\n" +
         ComplaintDraft.bullets(
            ComplaintDraft.checkLines(f.disagreed, lang), "none",
         ) + "\n" +
         "   Checks that could not be run:\n" +
         ComplaintDraft.bullets(ComplaintDraft.checkLines(f.notRun, lang),
            "none")
   }

   // --------------------------------------------------------------------
   // File names and hashes, and what the hashes prove. The draft is
   // written before signing (its hash is inside the signed manifest),
   // so the signature and attestation are described by the files that
   // show them, never claimed outright.
   // --------------------------------------------------------------------
   private fun evidence(f: ComplaintFacts): String =
      "5. Evidence saved on my phone (file name and SHA-256 hash):\n" +
         ComplaintDraft.bullets(ComplaintDraft.fileLines(f.files),
            "no files were saved") + "\n" +
         "   Any change to a file changes its SHA-256 value. If " +
         "manifest.sig is in the folder, the file list (manifest.json) " +
         "is signed with a key made on this phone; attestation.pem, " +
         "when present, is the phone's own record of where that key " +
         "was kept. I can give these files and a certificate under " +
         "Section 63 of the Bharatiya Sakshya Adhiniyam, 2023."

   // --------------------------------------------------------------------
   // The two offences, in plain words, with their punishments.
   // --------------------------------------------------------------------
   private fun law(): String =
      "6. The law:\n" +
         "   - Section 77, Bharatiya Nyaya Sanhita, 2023 (voyeurism): " +
         "watching or capturing the image of a woman in a private act " +
         "where she would expect not to be observed, or spreading such " +
         "images. Punishment: 1 to 3 years and fine; 3 to 7 years and " +
         "fine on a second conviction.\n" +
         "   - Section 66E, Information Technology Act, 2000 (violation " +
         "of privacy): capturing, publishing or transmitting the image " +
         "of a person's private area without consent. Punishment: up " +
         "to 3 years, or fine up to Rs 2 lakh, or both."

   // --------------------------------------------------------------------
   // What the complainant asks the police to do.
   // --------------------------------------------------------------------
   private fun requests(): String =
      "7. I request that you:\n" +
         "   - register an FIR under Section 173 of the Bharatiya " +
         "Nagarik Suraksha Sanhita, 2023; if the place is outside this " +
         "station's area, register a Zero FIR and transfer it;\n" +
         "   - have my statement recorded by a woman police officer, " +
         "as the proviso to Section 173(1) provides;\n" +
         "   - seize the device and its memory card before it is " +
         "removed, and check whether any footage was shared;\n" +
         "   - give me a free copy of the FIR (Section 173(2))."

   // --------------------------------------------------------------------
   // Blanks the complainant fills in by hand.
   // --------------------------------------------------------------------
   private fun signOff(): String =
      "Name: [your name]\nPhone: [your number]\n" +
         "Address: [your address]\nSignature: ____________\n" +
         "Date: [date of filing]"

   // --------------------------------------------------------------------
   // Numbers to call, and where to report footage that may be online.
   // --------------------------------------------------------------------
   private fun helplines(): String =
      "Help: Emergency 112. Women Helpline 181. If the footage may be " +
         "online, report at cybercrime.gov.in or call 1930."
}
// ===== end ComplaintEnglish =====
