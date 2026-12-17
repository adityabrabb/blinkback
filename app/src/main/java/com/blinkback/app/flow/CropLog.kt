// =====================================================================
// CropLog.kt
// Training data for the lens model, saved only during labelled
// kill-test runs (never in a normal sweep). Every glint that has
// blinked with the torch a few times gets its on/off patch saved now
// and then, and every step-aside result is noted, so the training
// script can tell lens crops from glare crops later. Files go to
// filesDir/crops/<start ms>/ and are written off the main thread.
// =====================================================================
package com.blinkback.app.flow

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.LockResult
import com.blinkback.app.core.LumaFrame
import java.io.File
import java.util.concurrent.Executors

class CropLog(root: File, label: TestLabel, startedAtMs: Long) {
   private val dir = File(root, "$DIR/$startedAtMs")
   private val io = Executors.newSingleThreadExecutor()
   private val lastSaved = HashMap<String, Long>()
   private var saved = 0

   init {
      write(LABEL_FILE, "target,distance_m,lighting\n" +
         "${label.target},${label.distanceM ?: ""}," +
         "${label.lighting ?: ""}\n")
      write(INDEX_FILE, INDEX_HEADER)
      write(RESULT_FILE, "spot,id,level\n")
   }

   // -----------------------------------------------------------------
   // Saves the patch of each glint that has blinked MIN_PAIRS times,
   // at most once per CROP_EVERY_MS per glint, MAX_CROPS per run.
   fun offer(
      spot: Int, list: List<Candidate>,
      on: LumaFrame?, off: LumaFrame?, nowMs: Long,
   ) {
      for (c in list) {
         if (saved >= MAX_CROPS) return
         if (c.blinkPairs < MIN_PAIRS) continue
         val key = "s${spot}_c${c.id}"
         val last = lastSaved[key]
         if (last != null && nowMs - last < CROP_EVERY_MS) continue
         val crop = LensCrop.cut(on, off, c.x, c.y) ?: continue
         lastSaved[key] = nowMs
         saved++
         val name = "${key}_$nowMs.bin"
         val row = "$name,$spot,${c.id},$nowMs,${c.blinkPairs}," +
            "${c.blinkScore},${c.pointLike},${c.radiusPx}\n"
         io.execute {
            File(dir, name).writeBytes(crop)
            File(dir, INDEX_FILE).appendText(row)
         }
      }
   }

   // -----------------------------------------------------------------
   // Notes how a step-aside test on one glint ended.
   fun result(spot: Int, r: LockResult) {
      val row = "$spot,${r.candidate.id},${r.level}\n"
      io.execute { File(dir, RESULT_FILE).appendText(row) }
   }

   // -----------------------------------------------------------------
   // Lets queued writes finish, then frees the writer thread.
   fun close() = io.shutdown()

   // -----------------------------------------------------------------
   // Creates the folder and writes a whole file, off the main thread.
   private fun write(name: String, text: String) = io.execute {
      dir.mkdirs()
      File(dir, name).writeText(text)
   }

   companion object {
      const val DIR = "crops"
      const val LABEL_FILE = "label.csv"
      const val INDEX_FILE = "index.csv"
      const val RESULT_FILE = "results.csv"
      const val INDEX_HEADER = "file,spot,id,t_ms,blink_pairs," +
         "blink_score,point_like,radius_px\n"
      const val MIN_PAIRS = 2            // has blinked with the torch
      const val CROP_EVERY_MS = 500L     // per glint, avoids near-copies
      const val MAX_CROPS = 600          // per run, about 0.7 MB
   }
}
// ===== end CropLog =====
