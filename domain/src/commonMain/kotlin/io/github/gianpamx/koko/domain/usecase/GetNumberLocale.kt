package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/** Whose way of writing numbers amounts follow. */
class GetNumberLocale(private val repository: AppSettingsRepository) {
  operator fun invoke(): NumberLocale = repository.getNumberLocale()
}
