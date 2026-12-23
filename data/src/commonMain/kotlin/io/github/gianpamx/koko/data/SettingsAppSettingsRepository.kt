package io.github.gianpamx.koko.data

import com.russhwolf.settings.Settings
import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Keeps app-wide preferences in [settings] (SharedPreferences, NSUserDefaults, java.util.prefs,
 * localStorage), so they survive restarts.
 */
class SettingsAppSettingsRepository(private val settings: Settings) : AppSettingsRepository {
  private val theme = MutableStateFlow(readTheme())
  private val numberLocale = MutableStateFlow(readNumberLocale())

  override fun getDefaultCurrency(): String =
    settings.getString(CurrencyKey, DefaultCurrency).ifBlank { DefaultCurrency }

  override suspend fun setDefaultCurrency(code: String) {
    settings.putString(CurrencyKey, code)
  }

  override fun observeThemePreference(): Flow<ThemePreference> = theme

  override fun getThemePreference(): ThemePreference = theme.value

  override suspend fun setThemePreference(preference: ThemePreference) {
    settings.putString(ThemeKey, preference.name)
    theme.value = preference
  }

  override fun observeNumberLocale(): Flow<NumberLocale> = numberLocale

  override fun getNumberLocale(): NumberLocale = numberLocale.value

  override suspend fun setNumberLocale(locale: NumberLocale) {
    settings.putString(NumberLocaleKey, locale.name)
    numberLocale.value = locale
  }

  override fun getCrashReportsEnabled(): Boolean = settings.getBoolean(CrashReportsKey, false)

  override suspend fun setCrashReportsEnabled(enabled: Boolean) {
    settings.putBoolean(CrashReportsKey, enabled)
  }

  private fun readNumberLocale(): NumberLocale =
    settings.getString(NumberLocaleKey, "").let { name ->
      NumberLocale.entries.firstOrNull { it.name == name } ?: NumberLocale.System
    }

  private fun readTheme(): ThemePreference =
    settings.getString(ThemeKey, "").let { name ->
      ThemePreference.entries.firstOrNull { it.name == name } ?: ThemePreference.System
    }

  private companion object {
    const val CurrencyKey = "koko.defaultCurrency"
    const val DefaultCurrency = "MXN"
    const val ThemeKey = "koko.theme"
    const val NumberLocaleKey = "koko.numberLocale"
    const val CrashReportsKey = "koko.crashReports"
  }
}
