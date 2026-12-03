package io.github.gianpamx.koko

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import io.github.gianpamx.koko.firebase.initializeFirebase
import io.github.gianpamx.koko.sharing.openLaunchLink

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
  initializeFirebase()
  openLaunchLink()
  ComposeViewport {
    App()
  }
}
