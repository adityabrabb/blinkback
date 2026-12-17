// =======================================================================
// FrameGrabber.kt
// Owns the YUV ImageReader. For each image it copies the Y plane into a
// LumaFrame, tags it with whether its request asked for the torch
// (matched by SENSOR_TIMESTAMP), and hands it to the vision sink on a
// background thread, dropping frames while the sink is busy. It also
// keeps the newest torch-on and torch-off frames as NV21 so a colour
// JPEG of either can be saved as evidence. Thin Android wrapper over
// the pure helpers.
// =======================================================================
package com.blinkback.app.camera

import android.graphics.ImageFormat
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.view.Surface
import com.blinkback.app.core.FrameSink
import com.blinkback.app.core.LumaFrame
import java.util.concurrent.Executor

// -----------------------------------------------------------------------
// Use create(); the constructor assumes a working ImageReader.
// -----------------------------------------------------------------------
class FrameGrabber private constructor(
   val size: FrameSize,
   private val reader: ImageReader,
   frameExecutor: Executor,
) {
   private val matcher = TorchTagMatcher<ByteArray>()
   private val dispatcher = FrameDispatcher(frameExecutor)
   private val meter = FrameRateMeter()
   private val snapshots = SnapshotSlots(nv21Size(size.width, size.height))

   // The surface capture requests must target.
   val surface: Surface get() = reader.surface

   // Where frames go; null drops them.
   var sink: FrameSink?
      get() = dispatcher.sink
      set(value) { dispatcher.sink = value }

   // --------------------------------------------------------------------
   // Side effect: starts reading images on handler's thread.
   // --------------------------------------------------------------------
   fun start(handler: Handler) {
      reader.setOnImageAvailableListener({ onImage() }, handler)
   }

   // --------------------------------------------------------------------
   // Side effect: records a capture result's timestamp and torch flag;
   // delivers the frame if its image already arrived.
   // --------------------------------------------------------------------
   fun onCaptureCompleted(timestampNs: Long, torchRequested: Boolean) {
      meter.record(timestampNs)
      matcher.onTag(timestampNs, torchRequested)?.let { deliver(it) }
   }

   // --------------------------------------------------------------------
   // A colour JPEG (the payload) of the newest torch-on (true), torch-off
   // (false) or any (null) frame, with its timestamp and torch tag. Null
   // when there is no such frame yet or encoding fails. Encodes a copy,
   // so the camera keeps writing meanwhile.
   // --------------------------------------------------------------------
   fun snapshotJpeg(torchOn: Boolean? = null): TaggedFrame<ByteArray>? {
      val shot = snapshots.latest(torchOn) ?: return null
      val jpeg = JpegSnapshot.encode(shot.payload, size.width, size.height)
         ?: return null
      return shot.copy(payload = jpeg)
   }

   // --------------------------------------------------------------------
   // Measured fps and delivery counters.
   // --------------------------------------------------------------------
   fun stats(): FrameStats {
      val d = dispatcher.stats()
      return FrameStats(meter.fps(), d.delivered, d.dropped)
   }

   // --------------------------------------------------------------------
   // Side effect: stops listening and frees the reader. Safe to repeat.
   // --------------------------------------------------------------------
   fun close() {
      reader.setOnImageAvailableListener(null, null)
      reader.close()
      matcher.clear()
      snapshots.clear()
   }

   // --------------------------------------------------------------------
   // Side effect: takes the newest image (older ones are skipped when we
   // fall behind), reads it, and always closes it.
   // --------------------------------------------------------------------
   private fun onImage() {
      val image = try {
         reader.acquireLatestImage()
      } catch (e: IllegalStateException) {
         null
      } ?: return
      image.use { read(it) }
   }

   // --------------------------------------------------------------------
   // Side effect: copies luma, stages the NV21 copy, and delivers the
   // frame once its torch tag is known. Odd images are skipped.
   // --------------------------------------------------------------------
   private fun read(image: Image) {
      val planes = image.planes
      if (planes.size < CameraConstants.YUV_PLANES) return
      if (image.width != size.width || image.height != size.height) return
      val p = planes.map {
         PlaneBytes(it.buffer, it.rowStride, it.pixelStride)
      }
      val luma = copyLuma(p[0], size.width, size.height) ?: return
      snapshots.stage(image.timestamp) {
         packNv21(p[0], p[1], p[2], size.width, size.height, it)
      }
      matcher.onFrame(image.timestamp, luma)?.let { deliver(it) }
   }

   // --------------------------------------------------------------------
   // Side effect: files the frame's snapshot under its torch tag, then
   // wraps the luma and offers it to the sink.
   // --------------------------------------------------------------------
   private fun deliver(t: TaggedFrame<ByteArray>) {
      snapshots.commit(t.timestampNs, t.torchRequested)
      val frame = LumaFrame(
         size.width, size.height, t.payload, t.timestampNs, t.torchRequested,
      )
      dispatcher.offer(frame)
   }

   companion object {
      // -----------------------------------------------------------------
      // A grabber for size, or null when the size is unusable or the
      // ImageReader cannot be made.
      // -----------------------------------------------------------------
      fun create(size: FrameSize, frameExecutor: Executor): FrameGrabber? {
         if (nv21Size(size.width, size.height) == 0) return null
         return try {
            val reader = ImageReader.newInstance(
               size.width, size.height, ImageFormat.YUV_420_888,
               CameraConstants.IMAGE_READER_MAX_IMAGES,
            )
            FrameGrabber(size, reader, frameExecutor)
         } catch (e: IllegalArgumentException) {
            null
         }
      }
   }
}
// ===== end FrameGrabber =====
