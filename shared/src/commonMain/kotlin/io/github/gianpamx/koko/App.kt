package io.github.gianpamx.koko

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.SystemBarsAppearance
import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.usecase.GetThemePreference
import io.github.gianpamx.koko.domain.usecase.ObserveThemePreference
import io.github.gianpamx.koko.di.appModule
import io.github.gianpamx.koko.navigation.KokoNavDisplay
import io.github.gianpamx.koko.signin.SignInGate
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.dsl.koinConfiguration

@Composable
fun App() {
  KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
    AppContent()
  }
}

@Composable
private fun AppContent() {
  val getThemePreference = koinInject<GetThemePreference>()
  val observeThemePreference = koinInject<ObserveThemePreference>()
  val initial = remember { getThemePreference() }
  val preference by observeThemePreference().collectAsState(initial = initial)
  val darkTheme = when (preference) {
    ThemePreference.System -> isSystemInDarkTheme()
    ThemePreference.Light -> false
    ThemePreference.Dark -> true
  }
  SystemBarsAppearance(darkTheme)
  KokoTheme(darkTheme = darkTheme) {
    // Every group read and write needs this install's account, so nothing starts without it.
    SignInGate { KokoNavDisplay() }
  }
}
