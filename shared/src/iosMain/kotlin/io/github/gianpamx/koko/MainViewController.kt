package io.github.gianpamx.koko

import androidx.compose.ui.window.ComposeUIViewController
import io.github.gianpamx.koko.firebase.initializeFirebase
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
  initializeFirebase()
  return ComposeUIViewController { App() }
}
