// =======================================================================
// AppIntents.kt
// Hands work to other apps: the dialler (112 / 181, never auto-dials),
// the share sheet for the evidence folder, and a text viewer for the
// complaint draft. Files leave only when the user picks an app.
// =======================================================================
package com.blinkback.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.blinkback.app.flow.FlowConstants
import java.io.File

class AppIntents(private val activity: Activity) {
   // --------------------------------------------------------------------
   // Opens the dialler with the number typed in; the user presses call.
   // --------------------------------------------------------------------
   fun dial(number: String) {
      start(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
   }

   // --------------------------------------------------------------------
   // Shares every file of the evidence folder through the share sheet.
   // --------------------------------------------------------------------
   fun share(files: List<File>) {
      if (files.isEmpty()) return
      val uris = ArrayList(files.map(::uriOf))
      val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
         type = FlowConstants.SHARE_TYPE
         putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
         addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      start(Intent.createChooser(send, null))
   }

   // --------------------------------------------------------------------
   // Opens one text file (the complaint draft) in a viewer app.
   // --------------------------------------------------------------------
   fun view(file: File) {
      val open = Intent(Intent.ACTION_VIEW).apply {
         setDataAndType(uriOf(file), FlowConstants.TEXT_TYPE)
         addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      start(Intent.createChooser(open, null))
   }

   // A content:// link other apps may read, via the FileProvider.
   private fun uriOf(file: File): Uri = FileProvider.getUriForFile(
      activity, activity.packageName + FlowConstants.AUTHORITY_SUFFIX, file,
   )

   // --------------------------------------------------------------------
   // Starts an intent; a phone with no matching app just does nothing.
   // --------------------------------------------------------------------
   private fun start(intent: Intent) {
      runCatching { activity.startActivity(intent) }
   }
}
// ===== end AppIntents =====
