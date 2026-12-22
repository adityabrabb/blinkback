// =======================================================================
// Contracts.kt
// The seams between modules. Each module implements its interface, and
// the sweep controller wires them together. Fakes of these interfaces
// let each module be tested alone.
// =======================================================================
package com.blinkback.app.core

// -----------------------------------------------------------------------
// camera/ -> anything: receives every frame the camera produces.
// Called on the camera thread; implementations must return quickly.
// -----------------------------------------------------------------------
fun interface FrameSink {
   fun onFrame(frame: LumaFrame)
}

// -----------------------------------------------------------------------
// vision/: turns a stream of strobed frames into candidate glints.
//   push    feed the next frame; returns the current candidates
//   reset   forget all tracks (new spot, or the phone moved a lot)
//   latestOnFrame   newest frame the torch measurably lit, or null
// -----------------------------------------------------------------------
interface GlintDetector {
   fun push(frame: LumaFrame): List<Candidate>
   fun reset()
   fun latestOnFrame(): LumaFrame? = null
}

// -----------------------------------------------------------------------
// vision/: the step-aside test for one candidate.
//   before   a torch-on frame where the candidate was seen
//   after    a torch-on frame taken after the user shifted aside
//   turned   how far the spot moved in the picture just because the
//            phone turned; null when unknown, and then nothing is judged
// -----------------------------------------------------------------------
interface StepAsideJudge {
   fun judge(
      before: LumaFrame,
      after: LumaFrame,
      candidate: Candidate,
      turned: PixelShift?,
   ): StepAsideResult
}

// -----------------------------------------------------------------------
// vision/: finds clusters of night-vision LED glow in a dark frame.
// -----------------------------------------------------------------------
fun interface IrGlowFinder {
   fun find(dark: LumaFrame): List<IrGlow>
}

// -----------------------------------------------------------------------
// flow/: optional lens model; returns 0..1 lens likelihood for the
// on/off crop around the candidate, or null when it cannot score.
// -----------------------------------------------------------------------
fun interface LensScorer {
   fun score(on: LumaFrame, off: LumaFrame?, candidate: Candidate): Float?
}

// -----------------------------------------------------------------------
// vision/: the lock rules. Pure function of the evidence gathered.
// -----------------------------------------------------------------------
fun interface LockJudge {
   fun decide(
      candidate: Candidate,
      stepAside: StepAsideResult?,
      irGlowNearby: Boolean?,
      radioNearby: Boolean?,
      modelScore: Float?,
   ): LockResult
}

// -----------------------------------------------------------------------
// radio/: one snapshot of nearby camera-like signals. Suspends while
// scanning. Returns the hits plus a report saying whether it ran.
// -----------------------------------------------------------------------
data class RadioSnapshot(val hits: List<RadioHit>, val report: CheckReport)

fun interface RadioScanner {
   suspend fun snapshot(): RadioSnapshot
}

// -----------------------------------------------------------------------
// evidence/: writes and signs an evidence pack for a find.
//   photos   JPEG bytes of the frames that show the lens
//   blink    JPEG bytes of the on/off burst that shows it blinking
// -----------------------------------------------------------------------
interface EvidenceWriter {
   fun write(
      find: LockResult,
      photos: List<ByteArray>,
      blink: List<ByteArray>,
      verdict: Verdict,
   ): EvidencePack
}
// ===== end Contracts =====
