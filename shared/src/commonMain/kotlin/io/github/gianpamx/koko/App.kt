package io.github.gianpamx.koko

import androidx.compose.runtime.Composable
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.di.appModule
import io.github.gianpamx.koko.navigation.KokoNavDisplay
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
fun App() {
  KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
    KokoTheme {
      KokoNavDisplay()
    }
  }
}
