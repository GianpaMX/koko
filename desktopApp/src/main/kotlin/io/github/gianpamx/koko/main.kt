package io.github.gianpamx.koko

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Koko",
    ) {
        App()
    }
}