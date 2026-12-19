package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow

/** Whose way of writing numbers amounts follow, emitted again whenever it changes. */
class ObserveNumberLocale(private val repository: AppSettingsRepository) {
  operator fun invoke(): Flow<NumberLocale> = repository.observeNumberLocale()
}
