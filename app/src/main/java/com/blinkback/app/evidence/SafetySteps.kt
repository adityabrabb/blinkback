// =======================================================================
// SafetySteps.kt
// What to do right after a find, in order, in English and Hindi. Staff
// come last because in several reported Indian cases the owner or a
// staffer planted the camera, and some cameras stream live, so telling
// the desk first can get the card wiped before police arrive.
// Numbers and portals: see the sources in ComplaintDraft.kt.
// =======================================================================
package com.blinkback.app.evidence

// -----------------------------------------------------------------------
// One step.
//   order     1-based position; the steps only make sense in order
//   english   the step in English
//   hindi     the same step in Hindi
// -----------------------------------------------------------------------
data class SafetyStep(val order: Int, val english: String, val hindi: String)

// -----------------------------------------------------------------------
// The fixed after-find steps.
// -----------------------------------------------------------------------
object SafetySteps {

   // --------------------------------------------------------------------
   // English and Hindi text of each step, in the order to follow.
   // --------------------------------------------------------------------
   private val WORDS: List<Pair<String, String>> = listOf(
      Pair(
         "Don't touch it. Leave the device and its memory card as they " +
            "are, for the police.",
         "उसे छुएँ नहीं। उपकरण और मेमोरी कार्ड जैसे हैं वैसे ही पुलिस " +
            "के लिए छोड़ दें।",
      ),
      Pair(
         "Don't tell the staff yet. Staff are sometimes the ones who " +
            "planted it.",
         "अभी स्टाफ़ को न बताएँ। कभी-कभी स्टाफ़ ही कैमरा लगाने वाले " +
            "होते हैं।",
      ),
      Pair(
         "Step out of the camera's view. It may be streaming live.",
         "कैमरे की नज़र से बाहर हो जाएँ। हो सकता है वह लाइव दिखा रहा हो।",
      ),
      Pair(
         "Share the evidence with someone you trust.",
         "सबूत किसी भरोसेमंद व्यक्ति के साथ साझा करें।",
      ),
      Pair(
         "Call 112 for emergency, or 181 for the Women Helpline.",
         "आपातकाल के लिए 112 या महिला हेल्पलाइन के लिए 181 पर कॉल करें।",
      ),
      Pair(
         "Then file the complaint at any police station (a Zero FIR) " +
            "and ask for a woman officer to record it. If the footage " +
            "may be online, also report at cybercrime.gov.in or 1930.",
         "फिर किसी भी थाने में शिकायत (ज़ीरो FIR) दर्ज कराएँ और कहें " +
            "कि महिला अधिकारी इसे दर्ज करें। अगर वीडियो ऑनलाइन हो " +
            "सकता है, तो cybercrime.gov.in या 1930 पर भी शिकायत करें।",
      ),
   )

   // --------------------------------------------------------------------
   // The steps with their 1-based numbers.
   // --------------------------------------------------------------------
   val ALL: List<SafetyStep> = WORDS.mapIndexed { i, (english, hindi) ->
      SafetyStep(i + 1, english, hindi)
   }

   // --------------------------------------------------------------------
   // All steps as numbered lines in one language, for a screen or file.
   // --------------------------------------------------------------------
   fun text(language: Language): String =
      ALL.sortedBy { it.order }.joinToString("\n") {
         val words = if (language == Language.ENGLISH) it.english
         else it.hindi
         "${it.order}. $words"
      }
}
// ===== end SafetySteps =====
