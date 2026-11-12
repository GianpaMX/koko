package io.github.gianpamx.koko.designsystem

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun ColorScheme(
  dynamicColor: Boolean,
  darkTheme: Boolean
): ColorScheme? {
  val context = LocalContext.current

  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
      androidx.compose.material3.dynamicDarkColorScheme(context)

    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
      androidx.compose.material3.dynamicLightColorScheme(context)

    darkTheme -> KokoDarkColorScheme
    else -> KokoLightColorScheme
  }
  return colorScheme
}
