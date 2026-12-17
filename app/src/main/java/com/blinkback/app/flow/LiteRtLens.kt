// =====================================================================
// LiteRtLens.kt
// Runs the lens model (assets/lens.tflite) on the phone with LiteRT:
// on the GPU when this phone supports it, otherwise on the CPU. It
// scores the same on/off patch LensCrop cuts. If the model file is
// missing or fails to load, `info` says why and score() returns null,
// so the verdict reports the check as skipped instead of guessing.
// =====================================================================
package com.blinkback.app.flow

import android.content.Context
import com.blinkback.app.core.Candidate
import com.blinkback.app.core.LensScorer
import com.blinkback.app.core.LumaFrame
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate

// ---------------------------------------------------------------------
//   loaded       the model is ready to score
//   onGpu        it runs on the GPU (false = CPU)
//   source       what it was trained on, from lens.json
//   realCrops    how many real phone crops were in its training data
//   failure      why it did not load; empty when loaded
// ---------------------------------------------------------------------
data class LensInfo(
   val loaded: Boolean,
   val onGpu: Boolean,
   val source: String,
   val realCrops: Int,
   val failure: String,
)

class LiteRtLens(context: Context) : LensScorer {
   private var interpreter: Interpreter? = null
   private var gpu: GpuDelegate? = null
   private val input = ByteBuffer.allocateDirect(LensCrop.BYTES * FLOAT)
      .order(ByteOrder.nativeOrder())
   private val output = Array(1) { FloatArray(1) }
   val info: LensInfo = load(context.applicationContext)

   // -----------------------------------------------------------------
   // 0..1 lens likelihood, or null with no model or no full patch.
   // Called on the main thread once per step-aside test.
   override fun score(
      on: LumaFrame, off: LumaFrame?, candidate: Candidate,
   ): Float? {
      val run = interpreter ?: return null
      val crop = LensCrop.cut(on, off, candidate.x, candidate.y)
         ?: return null
      input.rewind()
      for (v in LensCrop.toFloats(crop)) input.putFloat(v)
      input.rewind()
      run.run(input, output)
      return output[0][0]
   }

   // -----------------------------------------------------------------
   // Maps the model, tries the GPU first and falls back to the CPU,
   // and reads lens.json.
   private fun load(ctx: Context): LensInfo {
      val meta = runCatching {
         JSONObject(ctx.assets.open(META).bufferedReader().readText())
      }.getOrNull()
      val source = meta?.optString("source", UNKNOWN) ?: UNKNOWN
      val real = meta?.optInt("real_crops", 0) ?: 0
      return try {
         val fd = ctx.assets.openFd(MODEL)
         val map = fd.createInputStream().channel.map(
            FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength,
         )
         interpreter = onGpu(map) ?: Interpreter(
            map, Interpreter.Options().setNumThreads(CPU_THREADS),
         )
         LensInfo(true, gpu != null, source, real, "")
      } catch (e: Exception) {
         LensInfo(false, false, source, real, e.javaClass.simpleName)
      }
   }

   // -----------------------------------------------------------------
   // An interpreter on the GPU, or null when this phone's GPU is not
   // supported or the delegate fails to start.
   private fun onGpu(map: ByteBuffer): Interpreter? {
      val compat = CompatibilityList()
      if (!compat.isDelegateSupportedOnThisDevice) return null
      return try {
         val d = GpuDelegate(compat.bestOptionsForThisDevice)
         gpu = d
         Interpreter(map, Interpreter.Options().addDelegate(d))
      } catch (e: Exception) {
         gpu?.close()
         gpu = null
         null
      }
   }

   companion object {
      const val MODEL = "lens.tflite"
      const val META = "lens.json"
      const val UNKNOWN = "unknown"
      private const val FLOAT = 4
      private const val CPU_THREADS = 2
   }
}
// ===== end LiteRtLens =====
