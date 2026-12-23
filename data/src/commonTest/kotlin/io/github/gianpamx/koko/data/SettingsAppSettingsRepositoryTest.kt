package io.github.gianpamx.koko.data

import com.russhwolf.settings.MapSettings
import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.entity.ThemePreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsAppSettingsRepositoryTest {
  private val settings = MapSettings()
  private val repository = SettingsAppSettingsRepository(settings)

  @Test
  fun defaultsToMxn() {
    assertEquals("MXN", repository.getDefaultCurrency())
  }

  @Test
  fun storesTheDefaultCurrencyAcrossRestarts() = runTest {
    repository.setDefaultCurrency("EUR")

    assertEquals("EUR", SettingsAppSettingsRepository(settings).getDefaultCurrency())
  }

  @Test
  fun defaultsToSystemThemeAndPersistsChanges() = runTest {
    assertEquals(ThemePreference.System, repository.getThemePreference())

    repository.setThemePreference(ThemePreference.Dark)

    assertEquals(ThemePreference.Dark, repository.getThemePreference())
    assertEquals(ThemePreference.Dark, repository.observeThemePreference().first())
    assertEquals(ThemePreference.Dark, SettingsAppSettingsRepository(settings).getThemePreference())
  }

  @Test
  fun crashReportsAreOffUntilTurnedOnAndPersist() = runTest {
    assertEquals(false, repository.getCrashReportsEnabled())

    repository.setCrashReportsEnabled(true)

    assertEquals(true, repository.getCrashReportsEnabled())
    assertEquals(true, SettingsAppSettingsRepository(settings).getCrashReportsEnabled())
  }

  @Test
  fun unknownStoredThemeFallsBackToSystem() {
    settings.putString("koko.theme", "Sepia")

    assertEquals(ThemePreference.System, repository.getThemePreference())
  }

  @Test
  fun defaultsToTheDevicesNumberFormatAndPersistsChanges() = runTest {
    assertEquals(NumberLocale.System, repository.getNumberLocale())

    repository.setNumberLocale(NumberLocale.German)

    assertEquals(NumberLocale.German, repository.getNumberLocale())
    assertEquals(NumberLocale.German, repository.observeNumberLocale().first())
    assertEquals(NumberLocale.German, SettingsAppSettingsRepository(settings).getNumberLocale())
  }

  @Test
  fun unknownStoredNumberFormatFallsBackToTheDevices() {
    settings.putString("koko.numberLocale", "Klingon")

    assertEquals(NumberLocale.System, SettingsAppSettingsRepository(settings).getNumberLocale())
  }

  @Test
  fun aBlankStoredValueFallsBackToMxn() {
    settings.putString("koko.defaultCurrency", "")

    assertEquals("MXN", repository.getDefaultCurrency())
  }
}
