// =======================================================================
// TorchTagMatcher.kt
// Pairs each image with the capture result that made it. The image
// (from ImageReader) and the result (from onCaptureCompleted, which
// knows whether the request asked for the torch) arrive separately and
// in either order; both carry the same SENSOR_TIMESTAMP. Unmatched
// entries are kept in small bounded maps so a lost half never leaks.
// =======================================================================
package com.blinkback.app.camera

// -----------------------------------------------------------------------
// A matched image.
// -----------------------------------------------------------------------
data class TaggedFrame<T>(
   val payload: T,
   val timestampNs: Long,
   val torchRequested: Boolean,
)

// -----------------------------------------------------------------------
// Timestamp matcher; thread-safe.
//   capacity   most unmatched entries kept per side; the oldest goes
// -----------------------------------------------------------------------
class TorchTagMatcher<T : Any>(capacity: Int = CameraConstants.TAG_CAPACITY) {
   private val cap = capacity.coerceAtLeast(1)
   private val tags = boundedMap<Boolean>()
   private val frames = boundedMap<T>()

   // --------------------------------------------------------------------
   // Records a capture result. Returns the match if its image already
   // arrived, else null and keeps the tag.
   // --------------------------------------------------------------------
   @Synchronized
   fun onTag(timestampNs: Long, torchRequested: Boolean): TaggedFrame<T>? {
      val payload = frames.remove(timestampNs)
      if (payload != null) {
         return TaggedFrame(payload, timestampNs, torchRequested)
      }
      tags[timestampNs] = torchRequested
      return null
   }

   // --------------------------------------------------------------------
   // Records an image. Returns the match if its tag already arrived,
   // else null and keeps the image.
   // --------------------------------------------------------------------
   @Synchronized
   fun onFrame(timestampNs: Long, payload: T): TaggedFrame<T>? {
      val torch = tags.remove(timestampNs)
      if (torch != null) return TaggedFrame(payload, timestampNs, torch)
      frames[timestampNs] = payload
      return null
   }

   // --------------------------------------------------------------------
   // Unmatched entries held, tags plus images (for tests and stats).
   // --------------------------------------------------------------------
   @Synchronized
   fun pendingCount(): Int = tags.size + frames.size

   // --------------------------------------------------------------------
   // Side effect: forgets everything unmatched (new session).
   // --------------------------------------------------------------------
   @Synchronized
   fun clear() {
      tags.clear()
      frames.clear()
   }

   // --------------------------------------------------------------------
   // An insertion-ordered map that drops its oldest entry past cap.
   // --------------------------------------------------------------------
   private fun <V> boundedMap(): LinkedHashMap<Long, V> =
      object : LinkedHashMap<Long, V>() {
         override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<Long, V>?,
         ): Boolean = size > cap
      }
}
// ===== end TorchTagMatcher =====
