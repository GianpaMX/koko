package io.github.gianpamx.koko

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import java.util.prefs.Preferences

/**
 * The first window's content size: the smallest 16:9 size that gets the wide layout (list-detail),
 * which `windowLayout()` gives from 840dp wide and 480dp high. At 16:9 the height decides: 840 wide
 * would only be 472.5 high, so it's 480 high and 853.3, rounded up, wide.
 */
internal val InitialContentSize = DpSize(1116.dp, 768.dp)

/**
 * The window's size as it was last left (floating, not maximized), in dp, so the app reopens at it.
 * Kept with java.util.prefs, like the rest of the desktop app's settings, in a node of its own.
 */
internal object WindowSizeStore {
  private val node = Preferences.userRoot().node("io/github/gianpamx/koko/window")

  fun load(): DpSize? {
    val width = node.getFloat(WIDTH, 0f)
    val height = node.getFloat(HEIGHT, 0f)
    return if (width > 0f && height > 0f) DpSize(width.dp, height.dp) else null
  }

  fun save(size: DpSize) {
    node.putFloat(WIDTH, size.width.value)
    node.putFloat(HEIGHT, size.height.value)
    node.flush()
  }

  private const val WIDTH = "width"
  private const val HEIGHT = "height"
}
