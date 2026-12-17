// =======================================================================
// PhoneTime.kt
// Formats phone-clock times. The app has no internet, so there is no
// trusted time: every time is the phone's own clock and is labelled so.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.evidence.EvidenceConstants.COMPLAINT_TIME_PATTERN
import com.blinkback.app.evidence.EvidenceConstants.FOLDER_TIME_PATTERN
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// -----------------------------------------------------------------------
// Pure time formatting. The zone is always passed in, so tests and the
// signed manifest do not depend on where the build machine sits.
// -----------------------------------------------------------------------
object PhoneTime {
   private val folderFormat =
      DateTimeFormatter.ofPattern(FOLDER_TIME_PATTERN, Locale.ROOT)
   private val humanFormat =
      DateTimeFormatter.ofPattern(COMPLAINT_TIME_PATTERN, Locale.ENGLISH)

   // --------------------------------------------------------------------
   // ISO-8601 UTC, e.g. 2026-12-17T10:15:30.250Z, for the manifest.
   // --------------------------------------------------------------------
   fun utcIso(ms: Long): String =
      DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(ms))

   // --------------------------------------------------------------------
   // Local time with its UTC offset, e.g. "17 Dec 2026, 15:45:30
   // (+05:30)", for the complaint a person reads.
   // --------------------------------------------------------------------
   fun human(ms: Long, zone: ZoneId): String =
      humanFormat.format(Instant.ofEpochMilli(ms).atZone(zone))

   // --------------------------------------------------------------------
   // Compact local stamp for folder names: digits and one dash only,
   // safe on every file system.
   // --------------------------------------------------------------------
   fun folderStamp(ms: Long, zone: ZoneId): String =
      folderFormat.format(Instant.ofEpochMilli(ms).atZone(zone))
}
// ===== end PhoneTime =====
