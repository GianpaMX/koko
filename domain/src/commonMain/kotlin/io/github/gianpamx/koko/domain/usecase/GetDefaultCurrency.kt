package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/** The currency new groups start with. */
class GetDefaultCurrency(private val repository: AppSettingsRepository) {
  operator fun invoke(): String = repository.getDefaultCurrency()
}
