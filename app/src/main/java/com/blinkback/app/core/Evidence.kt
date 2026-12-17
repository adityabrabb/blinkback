// =======================================================================
// Evidence.kt
// Files saved when something is found. Each file is SHA-256 hashed and
// the list is signed with a hardware-backed key, so any later edit shows.
// Nothing leaves the phone unless the user shares it.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
// What a saved file holds.
// -----------------------------------------------------------------------
enum class EvidenceKind { PHOTO, BLINK_FRAMES, READINGS, COMPLAINT, MANIFEST }

// -----------------------------------------------------------------------
//   fileName      name inside the evidence folder
//   kind          what it holds
//   sha256Hex     lowercase hex digest of the file bytes
//   createdAtMs   phone clock time (labelled as such in reports)
// -----------------------------------------------------------------------
data class EvidenceItem(
   val fileName: String,
   val kind: EvidenceKind,
   val sha256Hex: String,
   val createdAtMs: Long,
)

// -----------------------------------------------------------------------
// A finished evidence pack.
//   folderName       one folder per find
//   items            every file with its hash
//   signatureB64     signature over the manifest, base64
//   attestationPem   Android key attestation chain, PEM, may be empty
//                    on phones without hardware attestation
// -----------------------------------------------------------------------
data class EvidencePack(
   val folderName: String,
   val items: List<EvidenceItem>,
   val signatureB64: String,
   val attestationPem: String,
)
// ===== end Evidence =====
