package io.github.gianpamx.koko

import androidx.compose.runtime.Composable
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.di.appModule
import io.github.gianpamx.koko.navigation.KokoNavDisplay
import io.github.gianpamx.koko.signin.SignInGate
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
fun App() {
  KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
    KokoTheme {
      // Every group read and write needs this install's account, so nothing starts without it.
      SignInGate { KokoNavDisplay() }
    }
  }
}
