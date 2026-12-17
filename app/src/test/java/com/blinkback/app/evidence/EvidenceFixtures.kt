// =======================================================================
// EvidenceFixtures.kt
// Shared sample finds, sweeps and files for the evidence tests.
// =======================================================================
package com.blinkback.app.evidence

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.Check
import com.blinkback.app.core.CheckReport
import com.blinkback.app.core.CheckStatus
import com.blinkback.app.core.EvidenceItem
import com.blinkback.app.core.EvidenceKind
import com.blinkback.app.core.LockLevel
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.RadioHit
import com.blinkback.app.core.RadioSource
import com.blinkback.app.core.Spot
import com.blinkback.app.core.StepOutcome
import com.blinkback.app.core.SweepStep
import com.blinkback.app.core.Verdict
import java.io.File
import org.junit.Assert.assertTrue
import java.time.ZoneId

// -----------------------------------------------------------------------
// Fixed values, so every test sees the same find.
// -----------------------------------------------------------------------
object EvidenceFixtures {
   const val FOUND_AT_MS = 1_797_500_000_000L
   val IST: ZoneId = ZoneId.of("Asia/Kolkata")
   const val HASH_A =
      "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
   const val HASH_B =
      "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

   // --------------------------------------------------------------------
   // A locked find: blink, point size and step-aside passed, IR failed,
   // radio not run.
   // --------------------------------------------------------------------
   fun find(): LockResult = LockResult(
      candidate = Candidate(7, 320.5f, 240.25f, 3.0f, 0.92f, 12, true),
      level = LockLevel.LOCKED,
      passed = setOf(Check.STEP_ASIDE, Check.BLINK, Check.POINT_SIZE),
      failed = setOf(Check.IR_GLOW),
      notRun = setOf(Check.RADIO, Check.LENS_MODEL),
      summary = "Blinks with the torch and stays pinned.",
   )

   // --------------------------------------------------------------------
   // Sweep-wide check reports, deliberately out of enum order.
   // --------------------------------------------------------------------
   fun checks(): List<CheckReport> = listOf(
      CheckReport(Check.RADIO, CheckStatus.SKIPPED, "permission denied"),
      CheckReport(Check.BLINK, CheckStatus.RAN, ""),
      CheckReport(Check.IR_GLOW, CheckStatus.UNAVAILABLE, "no IR camera"),
   )

   // --------------------------------------------------------------------
   // A sweep whose third step found the lens at the sockets.
   // --------------------------------------------------------------------
   fun verdict(find: LockResult = find()): Verdict = Verdict(
      finds = listOf(find),
      checks = checks(),
      steps = listOf(
         SweepStep(0, Spot.BED, "Turn slowly", 1f, StepOutcome.CLEAR, ""),
         SweepStep(1, Spot.MIRROR, "Turn", 1f, StepOutcome.LENS_LIKE, ""),
         SweepStep(2, Spot.SOCKETS, "Close", 1f, StepOutcome.FOUND, "x"),
      ),
      radio = listOf(
         RadioHit(RadioSource.BLUETOOTH, "cam", "AA", -60, "name"),
      ),
      startedAtMs = FOUND_AT_MS - 60_000L,
      endedAtMs = FOUND_AT_MS,
   )

   // --------------------------------------------------------------------
   // Two media files and one complaint file, out of name order.
   // --------------------------------------------------------------------
   fun items(): List<EvidenceItem> = listOf(
      EvidenceItem("readings.json", EvidenceKind.READINGS, HASH_B, 2L),
      EvidenceItem("complaint-en.txt", EvidenceKind.COMPLAINT, HASH_B, 3L),
      EvidenceItem("photo-001.jpg", EvidenceKind.PHOTO, HASH_A, 1L),
   )

   val SIGNER = SoftwareSigner()
   val JPEG = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 2, 3)

   // --------------------------------------------------------------------
   // A store over the given root with a frozen phone clock.
   // --------------------------------------------------------------------
   fun store(root: File, sign: Signer = SIGNER) =
      EvidenceStore(root, sign, "0.1.0", { FOUND_AT_MS }, IST)

   // --------------------------------------------------------------------
   // Saves the fixture find and returns the Saved result.
   // --------------------------------------------------------------------
   fun saveOk(root: File): StoreResult.Saved {
      val result = store(root).save(
         find(), listOf(JPEG, JPEG), listOf(JPEG), verdict(), "Room 304",
      )
      assertTrue(result.toString(), result is StoreResult.Saved)
      return result as StoreResult.Saved
   }
}
// ===== end EvidenceFixtures =====