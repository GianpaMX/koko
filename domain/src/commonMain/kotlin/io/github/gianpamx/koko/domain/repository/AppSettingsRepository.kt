package io.github.gianpamx.koko.domain.repository

/** App-wide preferences kept on this device. */
interface AppSettingsRepository {
  /** The ISO 4217 code new groups start with. */
  fun getDefaultCurrency(): String

  /** Stores the ISO 4217 code new groups start with. */
  suspend fun setDefaultCurrency(code: String)
}
