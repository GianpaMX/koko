package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/** Stores whether this device may send crash reports. */
class SetCrashReportsEnabled(private val repository: AppSettingsRepository) {
  suspend operator fun invoke(enabled: Boolean) = repository.setCrashReportsEnabled(enabled)
}
