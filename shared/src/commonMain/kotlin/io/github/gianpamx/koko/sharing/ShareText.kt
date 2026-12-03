package io.github.gianpamx.koko.sharing

import androidx.compose.runtime.Composable

/** How [rememberShareText]'s function passed the text on. */
enum class ShareResult {
  /** The platform's share sheet opened with it. */
  Shared,

  /** It went to the clipboard, where there's no share sheet; the screen should say so. */
  Copied,
}

/**
 * A function that shares text: the share sheet on Android and iOS, and in browsers that have one;
 * the clipboard on desktop and other browsers.
 */
@Composable
expect fun rememberShareText(): (text: String) -> ShareResult
