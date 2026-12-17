// =======================================================================
// ComplaintHindi.kt
// The Hindi complaint draft, section for section with ComplaintEnglish.
// Legal facts and their sources are listed in ComplaintDraft.kt.
// Section numbers, file names and hashes stay in Latin script so the
// police can match them against the files.
// =======================================================================
package com.blinkback.app.evidence

// -----------------------------------------------------------------------
// Pure text builder: facts in, editable Hindi complaint out.
// -----------------------------------------------------------------------
object ComplaintHindi {
   const val BANNER =
      "यह आपकी जाँच के लिए मसौदा है। यह कानूनी सलाह नहीं है।"
   const val CLOCK_WORDS = "फ़ोन की घड़ी"
   const val PLACE_PROMPT =
      "[जगह लिखें: होटल, पीजी या दुकान का नाम, कमरा, पूरा पता]"
   const val SPOT_PROMPT = "[ठीक कहाँ: कौन-सी चीज़ और किस जगह]"
   private const val NONE = "कोई नहीं"

   // --------------------------------------------------------------------
   // The whole draft, same section order as the English one.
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
         "हर पंक्ति पढ़ें, जो गलत हो उसे बदलें, फिर हस्ताक्षर करें। " +
         "ऐप इसे कहीं नहीं भेजता।"

   // --------------------------------------------------------------------
   // To whom, and the subject line naming both laws and the Zero FIR.
   // --------------------------------------------------------------------
   private fun addressee(): String =
      "सेवा में,\nथाना प्रभारी (SHO),\n[थाने का नाम]\n\n" +
         "विषय: भारतीय न्याय संहिता, 2023 की धारा 77 और सूचना " +
         "प्रौद्योगिकी अधिनियम, 2000 की धारा 66E के तहत संदिग्ध " +
         "छिपे कैमरे (दृश्यरतिकता) की शिकायत, और FIR दर्ज करने का " +
         "अनुरोध (जगह " +
         "इस थाने के क्षेत्र से बाहर हो तो ज़ीरो FIR)।"

   // --------------------------------------------------------------------
   // Place, time and what was found where.
   // --------------------------------------------------------------------
   private fun facts(f: ComplaintFacts): String {
      val place = f.place.ifBlank { PLACE_PROMPT }
      val spot = f.spot?.let { PlainWords.spot(it, Language.HINDI) }
         ?: SPOT_PROMPT
      return "1. जगह: $place\n" +
         "2. तारीख और समय: ${PhoneTime.human(f.foundAtMs, f.zone)}, " +
         "$CLOCK_WORDS के अनुसार (मेरे फ़ोन में दिखा समय; फ़ोन की " +
         "घड़ी उसका उपयोगकर्ता बदल सकता है)।\n" +
         "3. मुझे क्या मिला: " +
         "${PlainWords.level(f.level, Language.HINDI)}, यहाँ: $spot।"
   }

   // --------------------------------------------------------------------
   // Which checks agreed, which did not, which could not run.
   // --------------------------------------------------------------------
   private fun checks(f: ComplaintFacts): String {
      val lang = Language.HINDI
      return "4. जाँच कैसे हुई: BlinkBack ऐप ने मेरे फ़ोन की टॉर्च " +
         "जलाई-बुझाई और देखा कि कोई लेंस रोशनी वापस तो नहीं फेंक " +
         "रहा।\n" +
         "   जो जाँचें सहमत रहीं:\n" +
         ComplaintDraft.bullets(ComplaintDraft.checkLines(f.agreed, lang),
            NONE) + "\n" +
         "   जो जाँचें सहमत नहीं रहीं:\n" +
         ComplaintDraft.bullets(
            ComplaintDraft.checkLines(f.disagreed, lang), NONE,
         ) + "\n" +
         "   जो जाँचें नहीं हो सकीं:\n" +
         ComplaintDraft.bullets(ComplaintDraft.checkLines(f.notRun, lang),
            NONE)
   }

   // --------------------------------------------------------------------
   // File names and hashes, and what the hashes prove. Signature and
   // attestation are described by the files that show them, exactly as
   // in the English draft.
   // --------------------------------------------------------------------
   private fun evidence(f: ComplaintFacts): String =
      "5. मेरे फ़ोन में सहेजे गए सबूत (फ़ाइल का नाम और SHA-256 " +
         "हैश):\n" +
         ComplaintDraft.bullets(ComplaintDraft.fileLines(f.files),
            "कोई फ़ाइल सहेजी नहीं गई") + "\n" +
         "   फ़ाइल में कोई भी बदलाव उसका SHA-256 मान बदल देता है। " +
         "अगर फ़ोल्डर में manifest.sig है, तो फ़ाइलों की सूची " +
         "(manifest.json) इसी फ़ोन पर बनी कुंजी से हस्ताक्षरित है; " +
         "attestation.pem हो, तो वह फ़ोन का अपना रिकॉर्ड है कि वह " +
         "कुंजी कहाँ रखी गई थी। मैं ये फ़ाइलें " +
         "भारतीय साक्ष्य अधिनियम, 2023 की धारा 63 के प्रमाणपत्र के " +
         "साथ दे सकती हूँ।"

   // --------------------------------------------------------------------
   // The two offences, in plain words, with their punishments.
   // --------------------------------------------------------------------
   private fun law(): String =
      "6. कानून:\n" +
         "   - भारतीय न्याय संहिता, 2023 की धारा 77 (दृश्यरतिकता): " +
         "किसी महिला को निजी कार्य करते हुए, जहाँ वह देखे जाने की " +
         "अपेक्षा नहीं करती, देखना या उसकी तस्वीर लेना, या ऐसी " +
         "तस्वीरें फैलाना। सज़ा: 1 से 3 साल और जुर्माना; दोबारा " +
         "दोषी होने पर 3 से 7 साल और जुर्माना।\n" +
         "   - सूचना प्रौद्योगिकी अधिनियम, 2000 की धारा 66E (निजता " +
         "का उल्लंघन): बिना सहमति किसी व्यक्ति के निजी अंग की " +
         "तस्वीर लेना, छापना या भेजना। सज़ा: 3 साल तक, या 2 लाख " +
         "रुपये तक जुर्माना, या दोनों।"

   // --------------------------------------------------------------------
   // What the complainant asks the police to do.
   // --------------------------------------------------------------------
   private fun requests(): String =
      "7. मेरा अनुरोध है कि आप:\n" +
         "   - भारतीय नागरिक सुरक्षा संहिता, 2023 की धारा 173 के तहत " +
         "FIR दर्ज करें; जगह इस थाने के क्षेत्र से बाहर हो तो ज़ीरो " +
         "FIR दर्ज करके उसे भेज दें;\n" +
         "   - धारा 173(1) के परंतुक के अनुसार मेरा बयान महिला पुलिस " +
         "अधिकारी से दर्ज कराएँ;\n" +
         "   - उपकरण और उसका मेमोरी कार्ड हटाए जाने से पहले ज़ब्त " +
         "करें, और जाँचें कि कोई वीडियो आगे भेजा गया या नहीं;\n" +
         "   - मुझे FIR की मुफ़्त प्रति दें (धारा 173(2))।"

   // --------------------------------------------------------------------
   // Blanks the complainant fills in by hand.
   // --------------------------------------------------------------------
   private fun signOff(): String =
      "नाम: [आपका नाम]\nफ़ोन: [आपका नंबर]\n" +
         "पता: [आपका पता]\nहस्ताक्षर: ____________\n" +
         "तारीख: [शिकायत की तारीख]"

   // --------------------------------------------------------------------
   // Numbers to call, and where to report footage that may be online.
   // --------------------------------------------------------------------
   private fun helplines(): String =
      "मदद: आपातकालीन 112। महिला हेल्पलाइन 181। अगर वीडियो ऑनलाइन " +
         "हो सकता है, तो cybercrime.gov.in पर शिकायत करें या 1930 पर " +
         "कॉल करें।"
}
// ===== end ComplaintHindi =====
