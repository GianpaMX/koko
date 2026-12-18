package io.github.gianpamx.koko.data

import com.russhwolf.settings.Settings
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository

/**
 * Keeps app-wide preferences in [settings] (SharedPreferences, NSUserDefaults, java.util.prefs,
 * localStorage), so they survive restarts.
 */
class SettingsAppSettingsRepository(private val settings: Settings) : AppSettingsRepository {
  override fun getDefaultCurrency(): String =
    settings.getString(CurrencyKey, DefaultCurrency).ifBlank { DefaultCurrency }

  override suspend fun setDefaultCurrency(code: String) {
    settings.putString(CurrencyKey, code)
  }

  private companion object {
    const val CurrencyKey = "koko.defaultCurrency"
    const val DefaultCurrency = "MXN"
  }
}
