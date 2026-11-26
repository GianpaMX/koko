package io.github.gianpamx.koko

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import io.github.gianpamx.koko.firebase.initializeFirebase

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
  initializeFirebase()
  ComposeViewport {
    App()
  }
}
