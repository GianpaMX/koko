package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/** The app's current color-theme preference. */
class GetThemePreference(private val repository: AppSettingsRepository) {
  operator fun invoke(): ThemePreference = repository.getThemePreference()
}
