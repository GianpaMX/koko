package io.github.gianpamx.koko.sharing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberShareText(): (text: String) -> ShareResult = remember {
  { text -> if (shareOrCopy(text)) ShareResult.Shared else ShareResult.Copied }
}

/** Opens the browser's share sheet if it has one (true), or else copies [text] (false). */
private fun shareOrCopy(text: String): Boolean = js(
  "navigator.share ? (navigator.share({ text: text }).catch(function () {}), true) : (navigator.clipboard.writeText(text), false)",
)

/**
 * Opens the link the web app was loaded from (Firebase Hosting serves the app at every path, see
 * firebase.json), then puts the address back to the app's root so reloading doesn't open it again.
 */
fun openLaunchLink() {
  val url = currentUrl()
  if (url.contains("/join/")) {
    openLink(url)
    replaceUrlWithRoot()
  }
}

private fun currentUrl(): String = js("window.location.href")

private fun replaceUrlWithRoot(): Unit = js("window.history.replaceState(null, '', '/')")
