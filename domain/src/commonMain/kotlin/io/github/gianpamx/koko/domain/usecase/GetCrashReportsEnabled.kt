package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/** Whether this device may send crash reports. */
class GetCrashReportsEnabled(private val repository: AppSettingsRepository) {
  operator fun invoke(): Boolean = repository.getCrashReportsEnabled()
}
