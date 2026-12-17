// =======================================================================
// NamePatterns.kt
// Wi-Fi setup-hotspot names and Bluetooth names that cheap cameras sold
// in India broadcast while waiting to be set up. Each pattern cites the
// manual or support page it came from. Unverified guesses are left out.
// =======================================================================
package com.blinkback.app.radio

import com.blinkback.app.radio.RadioConstants.MEDIUM_NAME_POINTS
import com.blinkback.app.radio.RadioConstants.STRONG_NAME_POINTS
import com.blinkback.app.radio.RadioConstants.WEAK_NAME_POINTS

// -----------------------------------------------------------------------
// One name rule.
//   regex       matched against the name
//   points      how strongly a match suggests a camera
//   label       plain words for the reason string
//   upperCase   true: match the upper-cased name, for keyword rules
// -----------------------------------------------------------------------
data class NamePattern(
   val regex: Regex,
   val points: Int,
   val label: String,
   val upperCase: Boolean = false,
)

// -----------------------------------------------------------------------
// The rule list. Hotspot rules are anchored to the whole name. Keyword
// rules allow a space, "_" or "-" inside a word ("Mini_Cam") and refuse
// a following letter, so "WiFiCampus" is not "WiFi Cam".
// -----------------------------------------------------------------------
object NamePatterns {
   private val IC = setOf(RegexOption.IGNORE_CASE)

   // ----- One optional word separator inside a keyword
   private const val SEP = "[ _-]"

   val ALL: List<NamePattern> = listOf(
      // V380 / V380 Pro: hotspot "MV" + device ID, e.g. MV28604495.
      // Sources: Agptek V380 manual (manualslib.com/manual/1609712),
      // V380 Pro manuals on manuals.plus.
      NamePattern(
         Regex("^MV\\d{6,12}$"), STRONG_NAME_POINTS,
         "V380 camera setup hotspot (MV + device ID)",
      ),
      // Yoosee: "GW_AP_2661480" or "GW_IPC..." (default pass 12345678).
      // Sources: help.zetronix.com article 9254306223885; unifore.net
      // "how to use the AP mode function for Yoosee cameras".
      NamePattern(
         Regex("^GW_(AP|IPC)[_-]?[0-9A-Za-z]*$", IC), STRONG_NAME_POINTS,
         "Yoosee camera setup hotspot (GW_AP / GW_IPC)",
      ),
      // iCSee / XMEye: "IPC_XXXX". Source: Green Feathers GFIP220BWF
      // AP-mode guide (gethelp.green-feathers.co.uk, article 270123).
      NamePattern(
         Regex("^IPC[_-][0-9A-Za-z]{4,}$", IC), STRONG_NAME_POINTS,
         "iCSee/XMEye camera setup hotspot (IPC_...)",
      ),
      // EZVIZ: "EZVIZ_" + serial, e.g. EZVIZ_D12345678. Source: EZVIZ
      // FAQ "Unable to join network" (support.ezviz.com).
      NamePattern(
         Regex("^EZVIZ_[0-9A-Z]{6,12}$", IC), STRONG_NAME_POINTS,
         "EZVIZ camera setup hotspot (EZVIZ_ + serial)",
      ),
      // TP-Link Tapo: "Tapo_Cam_" + last 4 of MAC. Source: TP-Link FAQ
      // 2747 "What should I do if I fail to configure Tapo Camera?".
      NamePattern(
         Regex("^Tapo_Cam_[0-9A-F]{4}$", IC), STRONG_NAME_POINTS,
         "TP-Link Tapo camera setup hotspot",
      ),
      // Xiaomi Mi Home: "<maker>-<type>-<model>_miapXXXX"; only camera
      // types count (an air purifier uses the same form). Source:
      // python-miio docs, example "zhimi-airpurifier-m1_miapddd8".
      NamePattern(
         Regex("^[a-z0-9]+-camera-[a-z0-9.]+_miap[0-9a-f]{4}$", IC),
         STRONG_NAME_POINTS, "Xiaomi Mi Home camera setup hotspot",
      ),
      // CamHi / HDWiFiCam: "HDWiFiCamPro_xxxx". Source: user forum
      // forums.justuseapp.com post FPTE5C52BS (no vendor manual found).
      NamePattern(
         Regex("^HDWiFiCam(Pro)?[_-][0-9A-Za-z]+$", IC), STRONG_NAME_POINTS,
         "CamHi/HDWiFiCam camera setup hotspot",
      ),
      // P2P camera UID as hotspot name: 3-6 letters, 6 digits, 5 letters,
      // e.g. BATC-503023-XLUXU, DGOF-123456-LSWJN (A9 mini cams). Lookcam
      // style cams name the hotspot after this UID. Sources: Home
      // Assistant forum "Popular A9 mini Wi-Fi camera & the HA
      // challenge"; H.264-1080P Remote Wireless Camera manual
      // (manuals.plus, "AP hotspot account (device UID number)").
      NamePattern(
         Regex("^[A-Z]{3,6}-?\\d{6}-?[A-Z]{5}$"), STRONG_NAME_POINTS,
         "mini-camera hotspot named by its P2P camera ID",
      ),
      // App names inside a name: V380, Yoosee, iCSee, XMEye, CamHi,
      // Lookcam, LittleElf, HDLiveCam: the apps these cameras ship with.
      // Sources: the manuals above, and Play Store app listings.
      NamePattern(
         Regex(
            "(V380($SEP?PRO)?|YOOSEE|ICSEE|XMEYE|CAMHI|LOOK$SEP?CAM|" +
               "LITTLE$SEP?ELF|HD$SEP?LIVE$SEP?CAM)(?![A-Z])",
         ),
         STRONG_NAME_POINTS, "camera app name in the broadcast name",
         upperCase = true,
      ),
      // CP Plus ezyKam+: "CPxxxxxx" (default pass CP123456). The X
      // characters are not specified, so this is only medium. Source:
      // CP PLUS ezyKam+ Quick Operation Guide (manuals.plus).
      NamePattern(
         Regex("^CP[0-9A-Z]{6,12}$"), MEDIUM_NAME_POINTS,
         "possible CP Plus camera setup hotspot (CP + ID)",
      ),
      // Imou (Dahua): e.g. "Imou_Cruiser_2". Third-party guide only
      // (scos.co.uk Imou setup), so medium. Amcrest, a Dahua sister
      // brand, uses "DAP-AMC501..." (support.amcrest.com 4411729831565).
      NamePattern(
         Regex("^(Imou[_-][0-9A-Za-z_-]+|DAP-[0-9A-Z]{6,})$", IC),
         MEDIUM_NAME_POINTS, "possible Imou/Amcrest camera setup hotspot",
      ),
      // Plain camera words. Source: common naming advice, e.g.
      // hiddeneye-ai.pages.dev "WiFi and Bluetooth hidden device
      // detection" ("IP Cam", "HD"). Medium: a person may name a phone
      // hotspot "Camera".
      NamePattern(
         Regex(
            "(IP$SEP?CAM(ERA)?|WI$SEP?FI$SEP?CAM|HD$SEP?CAM|" +
               "MINI$SEP?CAM|SPY$SEP?CAM|HIDDEN$SEP?CAM|CAMERA)(?![A-Z])",
         ),
         MEDIUM_NAME_POINTS, "camera word in the broadcast name",
         upperCase = true,
      ),
      // Qubo (Hero Electronix) sells Wi-Fi cameras in India, but also
      // smart plugs and locks under the same name, so medium. No setup
      // hotspot format is published; this matches the brand word only.
      // Source: quboworld.com product range (cameras, plugs, locks).
      NamePattern(
         Regex("QUBO(?![A-Z])"), MEDIUM_NAME_POINTS,
         "Qubo brand name (cameras, also plugs and locks)",
         upperCase = true,
      ),
      // Tuya / Smart Life:"SmartLife-xxxx", "Smart Life_xxx", "SL-xxxx".
      // Every Tuya gadget (plugs, bulbs) uses it, so weak. Sources: Tuya
      // support FAQ (support.tuya.com K9hrwh6lnycrm); Tuya Wi-Fi Camera
      // Quick Operation Manual (manuals.plus).
      NamePattern(
         Regex("^(SmartLife|Smart Life|SL)[-_ ][0-9A-Za-z]{3,}$", IC),
         WEAK_NAME_POINTS, "Tuya/Smart Life setup hotspot (any gadget)",
      ),
   )
}
// ===== end NamePatterns =====
