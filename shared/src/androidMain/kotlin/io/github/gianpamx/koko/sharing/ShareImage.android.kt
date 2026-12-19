package io.github.gianpamx.koko.sharing

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.time.Duration.Companion.days

@Composable
actual fun rememberShareImage(): suspend (image: ImageBitmap, fileName: String) -> ShareResult {
  val context = LocalContext.current
  return remember(context) {
    { image, fileName ->
      val file = withContext(Dispatchers.IO) { context.writeSharedPng(image.asAndroidBitmap(), fileName) }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      // The share sheet's own preview reads the image through the clip data.
      send.clipData = ClipData.newUri(context.contentResolver, fileName, uri)
      context.startActivity(Intent.createChooser(send, null))
      ShareResult.Shared
    }
  }
}

/** Writes to the directory `share_paths.xml` exposes, dropping images shared over a day ago. */
private fun Context.writeSharedPng(bitmap: Bitmap, fileName: String): File {
  val directory = File(cacheDir, "shared").apply { mkdirs() }
  val oldest = System.currentTimeMillis() - 1.days.inWholeMilliseconds
  directory.listFiles()?.filter { it.lastModified() < oldest }?.forEach { it.delete() }

  // A recorded layer can be a hardware bitmap; compress a software copy.
  val software = if (bitmap.config == Bitmap.Config.HARDWARE) {
    bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: error("Could not copy the image")
  } else {
    bitmap
  }
  val file = File(directory, fileName)
  file.outputStream().use { out ->
    check(software.compress(Bitmap.CompressFormat.PNG, 100, out)) { "Could not encode the image" }
  }
  return file
}
