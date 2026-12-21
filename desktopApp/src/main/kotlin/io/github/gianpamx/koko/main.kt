package io.github.gianpamx.koko

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.gianpamx.koko.designsystem.KokoAppIconPainter
import io.github.gianpamx.koko.firebase.initializeFirebase
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

@OptIn(FlowPreview::class)
fun main() {
  initializeFirebase()
  val savedSize = WindowSizeStore.load()
  application {
    val state = rememberWindowState(
      size = savedSize ?: InitialContentSize,
      position = WindowPosition(Alignment.Center),
    )
    Window(
      onCloseRequest = ::exitApplication,
      state = state,
      title = "Koko",
      icon = KokoAppIconPainter,
    ) {
      // The window's size includes its title bar, so the first one grows by it to give the app
      // all of InitialContentSize.
      if (savedSize == null) {
        LaunchedEffect(Unit) {
          // The insets are only known once the window is on screen.
          while (!window.isShowing) delay(10)
          val insets = window.insets
          state.size = DpSize(
            InitialContentSize.width + (insets.left + insets.right).dp,
            InitialContentSize.height + (insets.top + insets.bottom).dp,
          )
        }
      }
      // Saved once it settles rather than on close, since ⌘Q can quit without a close request.
      // Maximized and fullscreen sizes aren't kept: the next launch reopens at the floating one.
      LaunchedEffect(state) {
        snapshotFlow { state.placement to state.size }
          .filter { (placement, _) -> placement == WindowPlacement.Floating }
          .map { (_, size) -> size }
          .distinctUntilChanged()
          .debounce(500)
          .collect(WindowSizeStore::save)
      }
      App()
    }
  }
}
