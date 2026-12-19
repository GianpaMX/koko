package io.github.gianpamx.koko.sharing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberShareText(): (text: String) -> ShareResult = remember {
  { text ->
    val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
    val top = topViewController()
    // iPad shows the sheet as a popover, which needs something to point at.
    sheet.popoverPresentationController?.sourceView = top?.view
    top?.presentViewController(sheet, animated = true, completion = null)
    ShareResult.Shared
  }
}

/** The view controller on top, which a new sheet has to be presented from. */
@Suppress("DEPRECATION") // keyWindow: Koko has a single window.
internal fun topViewController(): UIViewController? {
  var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
  while (controller?.presentedViewController != null) controller = controller.presentedViewController
  return controller
}
