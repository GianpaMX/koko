package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/** Stores the currency new groups start with. */
class SetDefaultCurrency(private val repository: AppSettingsRepository) {
  suspend operator fun invoke(code: String) {
    require(code.matches(CurrencyCode)) { "A currency code has three letters" }
    repository.setDefaultCurrency(code)
  }

  private companion object {
    val CurrencyCode = Regex("[A-Z]{3}")
  }
}
