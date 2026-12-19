package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/** Stores whose way of writing numbers amounts follow. */
class SetNumberLocale(private val repository: AppSettingsRepository) {
  suspend operator fun invoke(locale: NumberLocale) = repository.setNumberLocale(locale)
}
