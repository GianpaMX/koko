package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.entity.ThemePreference
import kotlinx.coroutines.flow.Flow

/** App-wide preferences kept on this device. */
interface AppSettingsRepository {
  /** Emits the current color-theme preference now and whenever it changes. */
  fun observeThemePreference(): Flow<ThemePreference>

  /** The current color-theme preference. */
  fun getThemePreference(): ThemePreference

  /** Stores the color-theme preference. */
  suspend fun setThemePreference(preference: ThemePreference)

  /** Emits whose way of writing numbers amounts follow, now and whenever it changes. */
  fun observeNumberLocale(): Flow<NumberLocale>

  /** Whose way of writing numbers amounts follow. */
  fun getNumberLocale(): NumberLocale

  /** Stores whose way of writing numbers amounts follow. */
  suspend fun setNumberLocale(locale: NumberLocale)

  /** The ISO 4217 code new groups start with. */
  fun getDefaultCurrency(): String

  /** Stores the ISO 4217 code new groups start with. */
  suspend fun setDefaultCurrency(code: String)

  /** Whether this device may send crash reports (opt-in: false until someone turns it on). */
  fun getCrashReportsEnabled(): Boolean

  /** Stores whether this device may send crash reports. */
  suspend fun setCrashReportsEnabled(enabled: Boolean)
}
