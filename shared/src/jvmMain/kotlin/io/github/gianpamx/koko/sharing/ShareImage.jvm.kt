package io.github.gianpamx.koko.sharing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException

@Composable
actual fun rememberShareImage(): suspend (image: ImageBitmap, fileName: String) -> ShareResult = remember {
  { image, _ ->
    Toolkit.getDefaultToolkit().systemClipboard.setContents(ImageSelection(image.toAwtImage()), null)
    ShareResult.Copied
  }
}

/** What `StringSelection` is for text. */
private class ImageSelection(private val image: Image) : Transferable {
  override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor)

  override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.imageFlavor

  override fun getTransferData(flavor: DataFlavor): Any =
    if (isDataFlavorSupported(flavor)) image else throw UnsupportedFlavorException(flavor)
}
