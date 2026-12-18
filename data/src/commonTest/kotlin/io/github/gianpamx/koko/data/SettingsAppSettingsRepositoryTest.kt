package io.github.gianpamx.koko.data

import com.russhwolf.settings.MapSettings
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
  fun aBlankStoredValueFallsBackToMxn() {
    settings.putString("koko.defaultCurrency", "")

    assertEquals("MXN", repository.getDefaultCurrency())
  }
}
