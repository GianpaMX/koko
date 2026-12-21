package io.github.gianpamx.koko.sharing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIImage
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberShareImage(): suspend (image: ImageBitmap, fileName: String) -> ShareResult = remember {
  { image, _ ->
    val uiImage = withContext(Dispatchers.Default) { image.toUIImage() }
    val sheet = UIActivityViewController(activityItems = listOf(uiImage), applicationActivities = null)
    val top = topViewController() ?: error("No view controller to share the image from")
    // iPad shows the sheet as a popover, which needs something to point at.
    sheet.popoverPresentationController?.sourceView = top.view
    top.presentViewController(sheet, animated = true, completion = null)
    ShareResult.Shared
  }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ImageBitmap.toUIImage(): UIImage {
  val skiaImage = Image.makeFromBitmap(asSkiaBitmap())
  val png: ByteArray = try {
    skiaImage.encodeToData(EncodedImageFormat.PNG)?.bytes
  } finally {
    skiaImage.close()
  } ?: error("Could not encode the image")
  val data = png.usePinned { NSData.create(bytes = it.addressOf(0), length = png.size.toULong()) }
  return UIImage.imageWithData(data) ?: error("Could not read the encoded image")
}
