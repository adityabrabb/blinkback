// =======================================================================
// ComplaintDraft.kt
// Entry point for the editable police complaint, in English and Hindi.
// The draft is plain text the user reviews, corrects and signs; it is
// never sent anywhere by the app.
//
// Legal facts used in both drafts, checked 17 Dec 2026:
//  - BNS 2023 s77 (voyeurism): watching or capturing the image of a
//    woman in a private act where she would expect not to be observed,
//    or spreading it. First conviction 1 to 3 years and fine; second
//    or later 3 to 7 years and fine. Cognizable.
//    https://devgan.in/bns/section/77/
//    https://studyhub.net.in/bns-section-77/
//  - IT Act 2000 s66E (violation of privacy): capturing, publishing or
//    transmitting the image of a private area without consent. Up to
//    3 years, or fine up to Rs 2 lakh, or both.
//    https://en.wikipedia.org/wiki/Information_Technology_Act,_2000
//    https://privacy.sflc.in/legislative-provisions
//  - BNSS 2023 s173(1): a police station must record information on a
//    cognizable offence whatever the area where it happened (Zero FIR);
//    when a woman reports an offence under BNS s64-71 or s74-79 (s77
//    included) it is recorded by a woman police officer or woman
//    officer. s173(2): a free copy goes to the informant.
//    https://www.drishtijudiciary.com/to-the-point/bharatiya-nagarik-
//    suraksha-sanhita-&-code-of-criminal-procedure/zero-fir-under-
//    bharatiya-nagarik-suraksha-sanhita-2023-bnss
//    https://megpolice.gov.in/sites/default/files/circular-no.3-2024-
//    first-information-report.pdf
//  - 112: national emergency number (ERSS); 181: Women Helpline, wired
//    into ERSS-112 (https://www.myscheme.gov.in/schemes/whl-181).
//  - cybercrime.gov.in and 1930: national cybercrime portal and
//    helpline; the portal began with sexually explicit content reports
//    (https://en.vikaspedia.in/viewcontent/e-governance/online-
//    citizen-services/government-to-citizen-services-g2c/
//    cybercrime-reporting-portal).
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.Check

// -----------------------------------------------------------------------
// Picks the language template and shares list formatting between them.
// -----------------------------------------------------------------------
object ComplaintDraft {

   // --------------------------------------------------------------------
   // The draft in one language.
   // --------------------------------------------------------------------
   fun draft(facts: ComplaintFacts, language: Language): String =
      when (language) {
         Language.ENGLISH -> ComplaintEnglish.draft(facts)
         Language.HINDI -> ComplaintHindi.draft(facts)
      }

   // --------------------------------------------------------------------
   // Bulleted lines, or the given words when the list is empty, so a
   // section never prints as a bare heading.
   // --------------------------------------------------------------------
   fun bullets(lines: List<String>, whenEmpty: String): String =
      if (lines.isEmpty()) "   - $whenEmpty"
      else lines.joinToString("\n") { "   - $it" }

   // --------------------------------------------------------------------
   // "name  sha256" lines for the evidence list.
   // --------------------------------------------------------------------
   fun fileLines(files: List<EvidenceLine>): List<String> =
      files.map { "${it.fileName}  SHA-256 ${it.sha256Hex}" }

   // --------------------------------------------------------------------
   // Check phrases in enum order, so both drafts list them alike.
   // --------------------------------------------------------------------
   fun checkLines(checks: Set<Check>, language: Language): List<String> =
      checks.sortedBy { it.ordinal }.map { PlainWords.check(it, language) }
}
// ===== end ComplaintDraft =====
