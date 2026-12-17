// =======================================================================
// Synth.kt
// Made-up frames for the vision tests: flat rooms with sensor noise,
// painted spots, a smooth random texture for the step-aside object
// and the panning room, and a torch strobe whose light lags the
// request.
// =======================================================================
package com.blinkback.app.vision

import com.blinkback.app.core.Candidate
import com.blinkback.app.core.LumaFrame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

// -----------------------------------------------------------------------
// Builders for synthetic test frames. Deterministic for a given seed.
// -----------------------------------------------------------------------
object Synth {
   const val W = 160
   const val H = 120
   const val FRAME_NS = 33_333_333L
   const val ROOM_OFF = 20
   const val ROOM_ON = 50
   const val NOISE = 4.0

   // --------------------------------------------------------------------
   // Torch request for frame i: 3 on, 3 off, no rests.
   // --------------------------------------------------------------------
   fun requested(i: Int): Boolean = Strobe.EVEN3.requested(i)

   // --------------------------------------------------------------------
   // Whether the 3/3 torch actually lit frame i when it lags by `lag`.
   // --------------------------------------------------------------------
   fun lit(i: Int, lag: Int): Boolean = Strobe.EVEN3.lit(i, lag)

   // --------------------------------------------------------------------
   // Flat scene of one level.
   // --------------------------------------------------------------------
   fun flat(level: Int, w: Int = W, h: Int = H): IntArray =
      IntArray(w * h) { level }

   // --------------------------------------------------------------------
   // Paints [x0, x1) x [y0, y1) with a value.
   // --------------------------------------------------------------------
   fun rect(
      scene: IntArray, w: Int, x0: Int, y0: Int, x1: Int, y1: Int, v: Int,
   ) {
      for (y in y0 until y1) for (x in x0 until x1) scene[y * w + x] = v
   }

   // --------------------------------------------------------------------
   // Adds a dim room texture (+10..+50 levels) to a w-wide scene, seen
   // with the phone turned so the room sits `offset` px further left.
   // --------------------------------------------------------------------
   fun addTexture(scene: IntArray, w: Int, texture: Texture, offset: Int) {
      for (i in scene.indices) {
         scene[i] += texture.at(i % w + offset, i / w) / TEXTURE_DIM
      }
   }

   // ----- Divides the 40..200 texture down to a dim room's 10..50.
   private const val TEXTURE_DIM = 4

   // --------------------------------------------------------------------
   // Scene plus Gaussian noise, clamped to bytes, as a frame.
   // --------------------------------------------------------------------
   fun frame(
      scene: IntArray,
      w: Int,
      h: Int,
      index: Int,
      requested: Boolean,
      rng: Random,
      noise: Double = NOISE,
   ): LumaFrame {
      val bytes = ByteArray(w * h) { i ->
         val v = scene[i] + gauss(rng) * noise
         v.toInt().coerceIn(0, 255).toByte()
      }
      return LumaFrame(w, h, bytes, index * FRAME_NS, requested)
   }

   // --------------------------------------------------------------------
   // Standard normal sample (Box-Muller).
   // --------------------------------------------------------------------
   fun gauss(rng: Random): Double {
      val u = rng.nextDouble().coerceAtLeast(1e-12)
      val v = rng.nextDouble()
      return sqrt(-2.0 * ln(u)) * cos(2.0 * PI * v)
   }

   // --------------------------------------------------------------------
   // Runs `count` 3/3-strobed frames through a tracker. `paint` draws
   // the room given whether the torch actually lit the frame.
   // --------------------------------------------------------------------
   fun sweep(
      tracker: BlinkTracker,
      count: Int,
      lag: Int,
      seed: Int,
      paint: (scene: IntArray, lit: Boolean) -> Unit,
   ): List<Candidate> =
      run(tracker, Strobe.EVEN3, count, lag, seed) { s, lit, _ ->
         paint(s, lit)
      }

   // --------------------------------------------------------------------
   // Runs `count` frames of `strobe` through a tracker. Each frame
   // starts as a flat lit or unlit room of w x h; `paint` then draws
   // frame i given whether the torch actually lit it.
   // --------------------------------------------------------------------
   fun run(
      tracker: BlinkTracker,
      strobe: Strobe,
      count: Int,
      lag: Int,
      seed: Int,
      w: Int = W,
      paint: (scene: IntArray, lit: Boolean, i: Int) -> Unit,
   ): List<Candidate> {
      val rng = Random(seed)
      var out = emptyList<Candidate>()
      for (i in 0 until count) {
         val on = strobe.lit(i, lag)
         val scene = flat(if (on) ROOM_ON else ROOM_OFF, w, H)
         paint(scene, on, i)
         val req = strobe.requested(i)
         out = tracker.push(frame(scene, w, H, i, req, rng))
      }
      return out
   }
}

// -----------------------------------------------------------------------
// Smooth random texture over unbounded integer coordinates: random
// levels on a coarse grid, bilinearly blended. Stands in for the
// surface of a socket or charger in the step-aside tests.
// -----------------------------------------------------------------------
class Texture(private val seed: Int, private val cell: Int = 8) {
   // --------------------------------------------------------------------
   // Level at (x, y), 40..200.
   // --------------------------------------------------------------------
   fun at(x: Int, y: Int): Int {
      val gx = Math.floorDiv(x, cell)
      val gy = Math.floorDiv(y, cell)
      val fx = (x - gx * cell).toDouble() / cell
      val fy = (y - gy * cell).toDouble() / cell
      val top = node(gx, gy) * (1 - fx) + node(gx + 1, gy) * fx
      val bottom = node(gx, gy + 1) * (1 - fx) + node(gx + 1, gy + 1) * fx
      return (top * (1 - fy) + bottom * fy).toInt()
   }

   // --------------------------------------------------------------------
   // Repeatable pseudo-random level for one grid node.
   // --------------------------------------------------------------------
   private fun node(gx: Int, gy: Int): Double {
      var h = seed * 73856093 xor gx * 19349663 xor gy * 83492791
      h = h xor (h ushr 13)
      h *= 1274126177
      h = h xor (h ushr 16)
      return 40.0 + ((h and 0x7FFFFFFF) % 161)
   }
}
// ===== end Synth =====
