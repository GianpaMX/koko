package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/** Stores the app's color-theme preference. */
class SetThemePreference(private val repository: AppSettingsRepository) {
  suspend operator fun invoke(preference: ThemePreference) = repository.setThemePreference(preference)
}
