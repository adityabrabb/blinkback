// =======================================================================
// PlainWords.kt
// English and Hindi words for checks, lock levels and sweep spots, as
// they appear in the complaint. Enum names never reach the user.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.Check
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.Spot

// -----------------------------------------------------------------------
// The two languages a complaint is drafted in.
// -----------------------------------------------------------------------
enum class Language { ENGLISH, HINDI }

// -----------------------------------------------------------------------
// Pure label lookups. Every `when` is exhaustive, so a new enum value
// fails the build here instead of printing a blank in a complaint.
// -----------------------------------------------------------------------
object PlainWords {

   // --------------------------------------------------------------------
   // What a check showed, as a phrase a police officer can follow.
   // --------------------------------------------------------------------
   fun check(check: Check, language: Language): String =
      if (language == Language.ENGLISH) checkEnglish(check)
      else checkHindi(check)

   // --------------------------------------------------------------------
   // English check phrases.
   // --------------------------------------------------------------------
   private fun checkEnglish(check: Check): String = when (check) {
      Check.BLINK -> "it lit up with the phone torch and went dark " +
         "when the torch was off"
      Check.POINT_SIZE -> "it is a small round point, the size of a lens"
      Check.STEP_ASIDE -> "it stayed on the same spot of the object " +
         "when I moved a hand's width aside"
      Check.IR_GLOW -> "night-vision (infrared) light glowed there " +
         "with the room lights off"
      Check.RADIO -> "a camera-like Wi-Fi hotspot or Bluetooth name " +
         "was nearby"
      Check.LENS_MODEL -> "the phone's lens model scored it as a lens"
   }

   // --------------------------------------------------------------------
   // Hindi check phrases.
   // --------------------------------------------------------------------
   private fun checkHindi(check: Check): String = when (check) {
      Check.BLINK -> "फ़ोन की टॉर्च जलने पर वह चमका और टॉर्च बंद " +
         "होने पर बुझ गया"
      Check.POINT_SIZE -> "वह लेंस के आकार का छोटा गोल बिंदु है"
      Check.STEP_ASIDE -> "मेरे एक हाथ भर हटने पर भी वह चीज़ पर उसी " +
         "जगह टिका रहा"
      Check.IR_GLOW -> "कमरे की बत्ती बंद होने पर वहाँ नाइट-विज़न " +
         "(इन्फ्रारेड) रोशनी दिखी"
      Check.RADIO -> "पास में कैमरे जैसा वाई-फ़ाई हॉटस्पॉट या " +
         "ब्लूटूथ नाम मिला"
      Check.LENS_MODEL -> "फ़ोन के लेंस मॉडल ने इसे लेंस माना"
   }

   // --------------------------------------------------------------------
   // What was found, by lock level.
   // --------------------------------------------------------------------
   fun level(level: LockLevel, language: Language): String =
      if (language == Language.ENGLISH) levelEnglish(level)
      else levelHindi(level)

   // --------------------------------------------------------------------
   // English lock-level phrases; never stronger than the checks allow.
   // The app sees retroreflection plus optional IR or radio, and radio
   // cannot be placed at a spot, so even CONFIRMED stays "appears".
   // --------------------------------------------------------------------
   private fun levelEnglish(level: LockLevel): String = when (level) {
      LockLevel.CONFIRMED -> "what appears to be a hidden camera " +
         "lens, with a second sign (infrared light there, or a " +
         "camera-like radio signal nearby)"
      LockLevel.LOCKED -> "what appears to be a hidden camera lens"
      LockLevel.LENS_LIKE -> "an object that looks like a camera " +
         "lens and needs to be checked by hand"
      LockLevel.NONE -> "a shiny spot that did not pass the lens checks"
   }

   // --------------------------------------------------------------------
   // Hindi lock-level phrases.
   // --------------------------------------------------------------------
   private fun levelHindi(level: LockLevel): String = when (level) {
      LockLevel.CONFIRMED -> "छिपे कैमरे जैसा दिखने वाला लेंस, साथ " +
         "में एक दूसरा संकेत (वहाँ इन्फ्रारेड रोशनी, या पास में " +
         "कैमरे जैसा रेडियो सिग्नल)"
      LockLevel.LOCKED -> "छिपे कैमरे जैसा दिखने वाला लेंस"
      LockLevel.LENS_LIKE -> "कैमरे के लेंस जैसी चीज़, जिसकी हाथ से " +
         "जाँच ज़रूरी है"
      LockLevel.NONE -> "एक चमकदार बिंदु, जो लेंस की जाँच में पास " +
         "नहीं हुआ"
   }

   // --------------------------------------------------------------------
   // Where in the room, by sweep spot.
   // --------------------------------------------------------------------
   fun spot(spot: Spot, language: Language): String =
      if (language == Language.ENGLISH) spot.label.lowercase()
      else spotHindi(spot)

   // --------------------------------------------------------------------
   // Hindi spot names.
   // --------------------------------------------------------------------
   private fun spotHindi(spot: Spot): String = when (spot) {
      Spot.BED -> "बिस्तर"
      Spot.SHOWER -> "शावर"
      Spot.TOILET -> "शौचालय"
      Spot.MIRROR -> "आईना"
      Spot.CHANGING_SPOT -> "कपड़े बदलने की जगह"
      Spot.SOCKETS -> "सॉकेट और स्विच बोर्ड"
      Spot.CHARGERS -> "चार्जर और अडैप्टर"
      Spot.SMOKE_DETECTOR -> "स्मोक डिटेक्टर"
      Spot.CLOCK_OR_DECOR -> "घड़ी, फ़्रेम, सजावट"
      Spot.GEYSER_OR_VENT -> "गीज़र, वेंट, कूड़ेदान"
   }
}
// ===== end PlainWords =====
