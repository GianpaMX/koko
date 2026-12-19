package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.settings.ThemeOption

fun ThemePreference.toOption(): ThemeOption = when (this) {
  ThemePreference.System -> ThemeOption.System
  ThemePreference.Light -> ThemeOption.Light
  ThemePreference.Dark -> ThemeOption.Dark
}

fun ThemeOption.toPreference(): ThemePreference = when (this) {
  ThemeOption.System -> ThemePreference.System
  ThemeOption.Light -> ThemePreference.Light
  ThemeOption.Dark -> ThemePreference.Dark
}
