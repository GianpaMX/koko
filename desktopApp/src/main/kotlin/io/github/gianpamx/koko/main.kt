package io.github.gianpamx.koko

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.gianpamx.koko.designsystem.KokoAppIconPainter
import io.github.gianpamx.koko.firebase.initializeFirebase

fun main() {
  initializeFirebase()
  application {
    Window(
      onCloseRequest = ::exitApplication,
      title = "Koko",
      icon = KokoAppIconPainter,
    ) {
      App()
    }
  }
}
