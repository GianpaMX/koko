package io.github.gianpamx.koko.designsystem

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Which of design/README.md's "Adaptive layouts" a screen uses, from the space it gets. The
 * thresholds are Material's window size classes: compact height (phone landscape) first, then
 * expanded and medium width.
 */
enum class WindowLayout {
  /** Phone portrait: compact width. */
  Phone,

  /** Phone landscape: compact height, whatever the width. */
  Landscape,

  /** Tablet portrait, or a small desktop window: medium width. */
  Tablet,

  /** Tablet landscape and desktop: expanded width. */
  Wide,
}

fun windowLayout(width: Dp, height: Dp): WindowLayout = when {
  height < 480.dp -> WindowLayout.Landscape
  width >= 840.dp -> WindowLayout.Wide
  width >= 600.dp -> WindowLayout.Tablet
  else -> WindowLayout.Phone
}
