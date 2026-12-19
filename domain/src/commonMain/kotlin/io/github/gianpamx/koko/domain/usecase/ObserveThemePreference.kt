package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow

/** The app's color-theme preference, emitted again whenever it changes. */
class ObserveThemePreference(private val repository: AppSettingsRepository) {
  operator fun invoke(): Flow<ThemePreference> = repository.observeThemePreference()
}
