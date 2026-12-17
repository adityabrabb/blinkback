// =======================================================================
// EvidenceConstants.kt
// Every fixed name, size and limit the evidence pack uses, with why.
// =======================================================================
package com.blinkback.app.evidence

// -----------------------------------------------------------------------
// Names and limits for hashing, signing and the files of a pack. Kept in
// one place so the manifest, the store and the tests agree on them.
// -----------------------------------------------------------------------
object EvidenceConstants {
   // ----- Hashing: SHA-256 gives 32 bytes, 64 lowercase hex digits
   const val DIGEST_ALGORITHM = "SHA-256"
   const val SHA256_HEX_LENGTH = 64
   const val HASH_BUFFER_BYTES = 8_192
   const val HEX_DIGITS = "0123456789abcdef"
   const val NIBBLE_BITS = 4
   const val NIBBLE_MASK = 0x0F

   // ----- Signing: EC P-256 with SHA-256, the pair every Android
   // ----- keystore (TEE and StrongBox) supports from API 23 on
   const val KEYSTORE_PROVIDER = "AndroidKeyStore"
   const val KEY_ALIAS = "blinkback_evidence_key"
   const val EC_CURVE = "secp256r1"
   const val SIGNATURE_ALGORITHM = "SHA256withECDSA"

   // ----- Where the keystore says the key lives (KeyInfo), written
   // ----- into the result notes; never guessed from the request
   const val KEY_HOME_STRONGBOX = "StrongBox secure chip"
   const val KEY_HOME_TEE = "TEE secure area"
   const val KEY_HOME_SECURE = "phone's secure hardware"
   const val KEY_HOME_SOFTWARE_STORE = "phone's software keystore"
   const val KEY_HOME_UNKNOWN = "phone keystore (location not reported)"
   const val KEY_HOME_SOFTWARE = "software key (tests only)"

   // ----- PEM: base64 of the DER bytes, 64 characters a line (RFC 7468)
   const val PEM_LINE_CHARS = 64
   const val PEM_BEGIN_CERT = "-----BEGIN CERTIFICATE-----"
   const val PEM_END_CERT = "-----END CERTIFICATE-----"

   // ----- Folder under filesDir; must match res/xml/file_paths.xml
   const val EVIDENCE_DIR = "evidence"
   const val FOLDER_PREFIX = "find-"
   const val FOLDER_TIME_PATTERN = "yyyyMMdd-HHmmss"
   const val FOLDER_CLASH_TRIES = 50

   // ----- File names inside one pack
   const val PHOTO_PREFIX = "photo-"
   const val BLINK_PREFIX = "blink-"
   const val JPEG_EXTENSION = ".jpg"
   const val INDEX_DIGITS = 3
   const val READINGS_FILE = "readings.json"
   const val COMPLAINT_EN_FILE = "complaint-en.txt"
   const val COMPLAINT_HI_FILE = "complaint-hi.txt"
   const val MANIFEST_FILE = "manifest.json"
   const val SIGNATURE_FILE = "manifest.sig"
   const val ATTESTATION_FILE = "attestation.pem"
   const val KEY_CERT_FILE = "key.pem"

   // ----- Input limits: a find needs a few photos and one short burst.
   // ----- Anything past these is dropped so one bad caller cannot fill
   // ----- the phone's storage.
   const val MAX_PHOTOS = 12
   const val MAX_BLINK_FRAMES = 90
   const val MAX_FILE_BYTES = 16 * 1024 * 1024

   // ----- Manifest and readings
   const val MANIFEST_FORMAT = "blinkback-evidence-1"
   const val CLOCK_LABEL = "phone clock"
   const val UNKNOWN_VERSION = "unknown"
   const val NO_PACKAGE_FLAGS = 0
   const val JSON_INDENT = "  "
   const val JSON_UNICODE_ESCAPE_LIMIT = 0x20
   const val JSON_UNICODE_HEX_WIDTH = 4

   // ----- Human-readable phone-clock time in the complaint
   const val COMPLAINT_TIME_PATTERN = "d MMM yyyy, HH:mm:ss (xxx)"
}
// ===== end EvidenceConstants =====
