package io.github.gianpamx.koko.data

import com.russhwolf.settings.MapSettings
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
  fun unknownStoredThemeFallsBackToSystem() {
    settings.putString("koko.theme", "Sepia")

    assertEquals(ThemePreference.System, repository.getThemePreference())
  }

  @Test
  fun aBlankStoredValueFallsBackToMxn() {
    settings.putString("koko.defaultCurrency", "")

    assertEquals("MXN", repository.getDefaultCurrency())
  }
}
